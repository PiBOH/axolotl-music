# Axolotl Music — Error Codes

Every error that can appear in Axolotl Music DE carries a code. If you hit an error, look its code up in the
table below to understand what happened and how to try to fix it.

- **Playback failures** come from libmpv: the message the engine reports is
  written to `playback.log` (Settings → Content → Playback logs) together with
  the stream handoff (`--msg-level=all=v` style diagnostics are in the same file).
- **Axolotl codes (E1000+)** are Axolotl-specific errors (login, sync, backup…)
  and are shown with the `E` prefix in the error dialog.
- **Spotify codes (SPOT-*)** come from the Spotify sign-in and import (see the
  table at the end); they are shown on the import screen or in `spotify.log`.

---

## Playback failures

The engine is libmpv, so a playback failure is an mpv message rather than a
numeric code. The window shows a short reason and the long one lands in
`playback.log`:

| Message | What it means | What to try |
| --- | --- | --- |
| `Failed to open` / `error opening` | mpv could not open the resolved URL. | Check the connection, retry the track, and try a different audio quality. |
| `403` / `Forbidden` | The stream URL is stale or the request lost its headers. | Retry the track; the resolver re-resolves the stream. |
| `audio writer stalled` | The audio output stopped consuming samples. | Restart playback; if it keeps happening, set `super_logs_writer` in `settings.json` and report the log. |
| `no audio device` | No output device is available. | Pick another output in Settings → Playback → Audio output. |

## Axolotl-specific error codes

| Code | Name | What it means | How to try to fix it |
| --- | --- | --- | --- |
| E1000 | LOGIN_VALIDATION_FAILED | The saved session could not be validated (missing/invalid cookies, e.g. expired `SAPISIDHASH`). | Sign in again: Settings → Account → "Sign in with Google" (or paste fresh cookies with the manual method). |
| E1001 | LOGIN_WEBVIEW_CLOSED | The sign-in window was closed before the login completed. | Try again, or use the manual cookie method. |
| E1002 | LOGIN_WEBVIEW_UNAVAILABLE | The embedded sign-in window is not available on this system. | Use the manual cookie method (open music.youtube.com in your browser). |
| E1003 | LOGIN_UNAUTHORIZED | YouTube Music answered 401 — the request is missing a valid credential. | Your cookies/session are stale. Sign in again. |
| E1004 | SYNC_PAIR_CODE_INVALID | The pairing code is invalid or expired. | Generate a new pairing code on the desktop and retry. |
| E1005 | SYNC_CONNECTION_FAILED | Could not connect to the sync relay/LAN server. | Check that both devices are on the same network (LAN) or that the relay is reachable; verify the server URL in Device sync. |
| E1006 | SYNC_PEER_DISCONNECTED | The paired device went offline. | Wake the device / check the connection; it will reconnect automatically. |
| E1007 | BACKUP_INTEGRITY_FAILED | The backup file failed the integrity check. | The file is corrupt or was modified — restore a different backup. |
| E1008 | BACKUP_RESTORE_FAILED | Restoring the backup failed. | The file may be from an incompatible version — check the date/version and try again. |
| E1009 | UPDATE_DOWNLOAD_FAILED | Downloading the update failed. | Check your connection and retry; the download resumes from where it stopped. |
| E1010 | UPDATE_INSTALL_FAILED | Installing the update failed. | Close Axolotl and run the downloaded installer manually, or restart and retry. |
| E1011 | IMPORT_EQ_FAILED | The equalizer profile could not be imported. | The file is not a valid AutoEQ `ParametricEQ.txt` — check the file and retry. |
| E1012 | AI_TRANSLATION_FAILED | The AI lyrics translation request failed. | Check the provider URL, your API key and the network; see Settings → AI Lyrics Translation. |
| E1013 | UPDATE_CHECK_FAILED | Checking for updates failed (network, GitHub API error or no desktop release found). | Check your connection and retry; the update check runs again automatically on the next start. |
| E1014 | UPDATE_DOWNLOAD_HTTP | Downloading the installer failed with an HTTP error from the release server. | Retry the download; if it keeps failing, open the release page and download the installer manually. |
| E1015 | UPDATE_INSTALLER_NOT_FOUND | The release has no installer for your operating system/architecture. | Open the release page and check the available assets, or switch update source (fork/original) in Settings → Updates. |
| E1016 | SYNC_SELF_PAIR | The pairing was rejected because the two devices are the same one. | Generate a new pairing code on the desktop and retry with the phone. |
| E1017 | SYNC_NOT_PAIRED | A sync message arrived from a device that is not paired. | Re-pair the device from the Devices screen; the pairing is cleared when either app closes. |
| E1018 | SYNC_RELAY_BIND_FAILED | The LAN relay could not bind a port (usually already in use). | Restart Axolotl or close the app holding the port; the relay picks a new port automatically. |
| E1019 | SYNC_LAN_ERROR | A LAN sync error occurred while talking to the paired device. | Check that both devices are on the same network (or hotspot) and that the relay URL is correct. |
| E1020 | BACKUP_EMPTY_ARCHIVE | The backup archive contains no settings entries. | The file is not a valid Axolotl backup — choose the right file and retry. |
| E1021 | BACKUP_CREATE_FAILED | Creating the backup failed. | Check disk space/permissions in the destination folder and retry. |
| E1022 | LOGIN_COOKIE_EMPTY | The pasted cookie is empty. | Copy the full `Cookie` header value and paste it again (Settings → Account → manual sign-in). |
| E1023 | LOGIN_COOKIE_MISSING_SAPISID | The pasted cookie is missing `SAPISID` — it is not a full Cookie header. | Copy the whole Cookie header from the browser (it contains several `name=value` pairs separated by `;`). |
| E1024 | LOGIN_WEBVIEW_TIMEOUT | The embedded sign-in window did not start in time. | Try again, or use the manual cookie method. |
| E1025 | RECOGNITION_NO_MIC | Song recognition could not find/access a microphone. | Check the microphone permission and that a mic is connected; retry. |
| E1026 | LISTEN_TOGETHER_FAILED | Connecting to a Listen Together room failed. | Check the room code and your connection, then retry. |
| E1027 | COMMITS_LOAD_FAILED | Loading the commit list failed. | Check your connection and reopen the Commit screen. |
| E1028 | STREAM_RESOLUTION_FAILED | Axolotl could not resolve a playable stream for the track. | Skip the track and come back (forces a fresh URL), or try a different audio quality. |
| E1029 | LOGIN_SERVER_ERROR | YouTube Music answered with a server error (HTTP 5xx, e.g. 500 "Internal error encountered") while validating the session — the credentials may be fine, Google's backend just failed (can happen on any OS, with both the embedded sign-in and the manual cookie method). | Wait a few minutes and try again; if it keeps failing, check https://status.google.com or wait for YouTube to recover, then retry the sign-in. |
| E1030 | LOGIN_IDS_MISSING | `DATASYNC_ID` and/or `VISITOR_DATA` could not be extracted — they are **mandatory**: innertube puts them in the API context (`visitorData` + `onBehalfOfUser`) and the account validation answers as a guest (cryptic NPE or 5xx) without them. | Retry the sign-in so the extraction runs again (the embedded window reads them from the page; the manual method fetches the music.youtube.com shell), or paste them manually in the manual cookie section. |
| E1031 | BROWSE_UNAUTHENTICATED | A browse request (e.g. `New release albums` / `FEmusic_new_releases_albums` or any other browse page) returned `401 UNAUTHENTICATED — Request is missing required authentication credential` (`music.youtube.com/youtubei/v1/browse`). The cookies/session used for the request are missing, expired or rejected (notably `__Secure-3PAPISID` / `VISITOR_DATA` / `SAPISIDHASH`). The server therefore treats the client as signed-out. | Sign in again from **Settings → Account**: use *Sign in with Google* (embedded WebView) or paste a fresh `Cookie` header from `music.youtube.com`. If it was working before, the session expired — a new sign-in fixes it. If it persists after signing in again, check that the browser profile isn't behind a challenge/captcha that blocks headless browsing. |
| E1032 | BROWSE_BAD_REQUEST | A browse request reached the server but was rejected as invalid: `400 INVALID_ARGUMENT — Request contains an invalid argument` (`music.youtube.com/youtubei/v1/browse`). The session is fine — the request itself is wrong, typically a tabbed page opened without the selection params it requires (e.g. the library corpus root `FEmusic_library_corpus` instead of one of its browsable views such as `FEmusic_library_corpus_artists`). Before, such a failure was reported as E1031, which sent users to re-sign-in for a request problem. | Update Axolotl (the wrong request is a bug on our side); if it appears on a specific page, report that page so its request can be fixed. |
| E1033 | LOGIN_INFO_MISSING | The embedded sign-in captured a session without the `LOGIN_INFO` cookie. The session itself is valid, but YouTube issues that cookie for its **own** domain and the sign-in window is opened on `accounts.google.com` (with `music.youtube.com` as the post-login target), so the cookie store can come back with the whole Google session and no `LOGIN_INFO`. Validating with such a header answers `401 UNAUTHENTICATED`, which looks exactly like an expired session, while the very same cookies pasted by hand include `LOGIN_INFO` and work. Two things feed it: a cookie store that still holds a half-finished session from an earlier attempt, and a capture that dropped store cookies it did not name. | Update Axolotl (1.54.19 and later). The sign-in window visits `www.youtube.com` once (that is where the cookie is issued) before handing the session over, the captured header now carries **every** cookie of the store for the sign-in domains instead of a short list (`login-debug.log` records `session header: N cookie(s) sent`), and **Sign in with Google** after a failure clears the YouTube/Google cookies first, so the next attempt starts from a clean store (that is the "I cleared the cache and it works" workaround as a single click, and `login-debug.log` records it as `fresh sign-in: dropped N of M cookie(s)`). On an older build, or if it still appears: use the manual cookie method (Settings → Account), which always carries `LOGIN_INFO`. **Expect two attempts:** in the large majority of reports (roughly nine out of ten) the session is only handed over on the **second** press of *Sign in with Google* — the first capture comes back before YouTube has issued `LOGIN_INFO`, which is exactly what `login-debug.log` shows as `after www.youtube.com (visit 1/2): N cookies, missing=[LOGIN_INFO]` followed by a completed session on the next pass. The sign-in window therefore waits and polls (1.54.22 and later), the login screen says so above the button (`login_retry_hint`), and a first attempt that ends in `E1033` is **not** a broken sign-in: press the button again before concluding anything, and only then fall back to the manual cookie method. This is written down because the opposite conclusion ("sign-in is broken") is what made the report an issue in the first place. |
| E1034 | PLAYLIST_DUPLICATED_BY_SYNC | Every playlist that also lives on YouTube Music appeared **two or more times** in the playlist list after pairing the phone with the desktop. The identity of a playlist across the two apps is its **account** id, but both apps generate their own local row id (`LP` + 8 characters) and that is what the sync sent, so the copy arriving from the paired device could not be recognised as the playlist already there: each side imported the other's copy, and each sync round could import it again. The duplicates could not even be cleaned up by hand, because a local playlist that knows its account id is deleted **on YouTube Music** together with it. | Update Axolotl on **both** devices (desktop and the paired app): the account's playlist id now travels with the playlist (`remoteId`), so a mirrored copy is merged into the single local playlist instead of being imported, and the copies that a pairing already created are collapsed automatically at startup. **That cleanup is local only** — the extra copies are removed here and never from your YouTube Music account; it is recorded in `playlists.log` (`repair: …`). Only the delete you perform yourself (and a rename, and a song you add) still reaches the account. |

## Spotify login error codes (SPOT-*)

The Spotify import (Settings → Import from Spotify) connects by reading the
`sp_dc` cookie the sign-in window captures, turning it into an access token
(`SpotifyAuth`) and talking to the web player with it. These codes cover every
failure that flow can produce. "Where" is the surface that shows the message:
**window** (the sign-in window's header), **screen** (the red error line on the
import screen) or **log** (the `spotify` tag in the app log).

| Code | Where | What it means | How to try to fix it |
| --- | --- | --- | --- |
| SPOT-001 | screen | The embedded sign-in window is unavailable, so cookies have to be pasted (`login_webview_unavailable`). | JavaFX could not start, or there is no display. The screen opens the manual `sp_dc` / `sp_key` paste on its own: paste the cookie from a browser session on `open.spotify.com`. |
| SPOT-002 | window | Google refused its sign-in page inside the window (`spotify_google_blocked`). | The account was created with Google. Set a password on `spotify.com` (the on-screen button opens the password-reset page), then sign in with the email and password; `Retry` reloads Spotify's own form. |
| SPOT-003 | - | The sign-in window was closed without finishing (no message). | Reopen the window and complete the sign-in, or paste the cookie manually. |
| SPOT-004 | screen | The manual `sp_dc` field is empty (the Connect button stays disabled). | Paste a non-empty `sp_dc`; the `sp_key` is optional. |
| SPOT-005 | screen | `Received anonymous token - sp_dc cookie is invalid or expired`. | The cookie is wrong, expired or belongs to no session. Sign in again in the window, or paste a fresh `sp_dc` from a logged-in browser. |
| SPOT-006 | screen | `Failed to fetch TOTP secret from gist: <reason>`. | The token endpoint needs a TOTP whose secret is fetched at sign-in time; that fetch failed. Check the connection and retry. |
| SPOT-007 | screen | `Gist has no files`. | The TOTP-secret gist answered empty (it changed shape upstream). Retry later. |
| SPOT-008 | screen | `No nuance data found in gist`. | The gist answered but held no usable nuance entry. Retry later. |
| SPOT-009 | screen | `Failed to fetch Spotify server time: <reason>`. | The TOTP is computed against Spotify's clock; that request failed. Check the connection and retry. |
| SPOT-010 | screen | `HTTP <status>: <body>` from the token endpoint. | `401`: the cookie (`SPOT-005`). `429`: rate limited, wait. `5xx`: Spotify side, retry later. |
| SPOT-011 | screen | The stored session expired and could not be refreshed (`<message>`). | The app disconnects rather than keep a dead session: connect again (window or manual paste). |
| SPOT-012 | screen | Loading the account failed (`<message>`) - profile, Liked Songs count or a playlists page. | Retry with Refresh; a repeated `401` means the cookie is dead (`SPOT-005`). |
| SPOT-013 | screen | The import itself failed (`<message>`) - reading a source, searching YouTube Music, or writing the local playlist. | Retry the import. A single unmatched track is not an error: it just lowers the matched figure. |

`SPOT-002` is the only error the sign-in window itself raises; the others reach
the screen or the log. Signing in with a Google-created account can never
succeed inside the window - Google refuses embedded browsers - so `SPOT-002` is
the honest answer, and the password-reset button plus the manual paste are the
two ways past it.

---

If your error code is not listed here, report it (with the exact code and
message) in the [GitHub issues](https://github.com/PiBOH/axolotl-music/issues)
so it can be added to this table.
