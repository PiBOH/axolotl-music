# Listen Together relay

The room server behind **Listen Together** in Axolotl Music DE. It is our own
service: the desktop edition is pointed at it, and it holds no account, no
library and no listening history.

A room lives in memory and disappears when its last member leaves. The relay
forwards playback actions from the host to the listeners, keeps the room state
for a client that reconnects, and answers a health check.

## Run it locally

```bash
cd listen-together-server
npm install
npm start            # http + ws on :8080
```

The app takes the address from **Settings → Listen Together → server**, so
during development point it at `ws://127.0.0.1:8080`.

## Deploy it

`render.yaml` at the root of the repository declares the service, so the Render
blueprint creates it together with the device-sync relay:

- service `axolotl-listen-together`, root `listen-together-server`,
  `npm install` then `npm start`, health check `/health`.

After the first deploy the address is `wss://axolotl-listen-together.onrender.com`,
which is the default the app ships with. Any other host works too: build the
`Dockerfile` and terminate TLS in front of it.

Once the service is up, set the default in two places if the host name differs:
`ListenTogetherManager.DEFAULT_SERVER_URL` and the
`listenTogetherServerUrl` default in `UserSettings`.

## Protocol

JSON frames, `{ "type": string, "payload": object | null }`:

| Client → server | Effect |
|---|---|
| `create_room` `{username, avatar_index}` | makes a room, the sender is host; answers `room_created` |
| `join_room` `{room_code, username, avatar_index}` | asks the host; the host gets `join_request` |
| `approve_join` / `reject_join` `{user_id}` | host only; the guest gets `join_approved` with the room state, or `join_rejected` |
| `playback_action` `{action, ...}` | host only; relayed to the other members as `sync_playback` with `server_time` |
| `kick_user` `{user_id}` | host only; the target gets `kicked` |
| `transfer_host` `{new_host_id}` | host only; everyone gets `host_changed` |
| `request_sync` | answers `sync_state` to the sender |
| `reconnect` `{session_token}` | rejoins the same seat; answers `reconnected` |
| `leave_room` | leaves; the others get `user_left` |
| `ping` | answers `pong` |

A dropped socket marks the member disconnected and keeps the seat for 45
seconds; the host keeps the room during that window so a flaky connection does
not hand the room to somebody else.

## Health check

```bash
curl http://127.0.0.1:8080/health
# {"service":"axolotl-listen-together","status":"ok","rooms":0,"listeners":0}
```
