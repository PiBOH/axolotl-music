'use strict';

/**
 * Two-client smoke check for listen-together-server.
 *
 *   node scripts/check-listen-together.js [ws://127.0.0.1:8080]
 *
 * Exits 0 only when a room can be created, a guest can be approved, playback
 * reaches the guest and a sync request answers with the room state.
 */

const WebSocket = require('ws');

const url = process.argv[2] || 'ws://127.0.0.1:8080';
const steps = [];
let failed = false;

function ok(name, condition) {
  steps.push({ name, pass: !!condition });
  if (!condition) failed = true;
  console.log(`${condition ? 'PASS' : 'FAIL'}  ${name}`);
}

function client(onFrame) {
  const ws = new WebSocket(url);
  const inbox = [];
  const waiters = [];
  ws.on('message', (data) => {
    const frame = JSON.parse(data.toString());
    inbox.push(frame);
    for (const waiter of [...waiters]) {
      if (waiter.type === frame.type) {
        waiters.splice(waiters.indexOf(waiter), 1);
        frame.consumed = true;
        waiter.resolve(frame.payload);
      }
    }
    if (onFrame) onFrame(frame);
  });
  return {
    ws,
    open: () => new Promise((resolve, reject) => {
      ws.once('open', resolve);
      ws.once('error', reject);
    }),
    send: (type, payload) => ws.send(JSON.stringify({ type, payload })),
    wait: (type, timeoutMs = 4000) => new Promise((resolve, reject) => {
      const seen = inbox.find((frame) => frame.type === type && !frame.consumed);
      if (seen) {
        seen.consumed = true;
        return resolve(seen.payload);
      }
      const waiter = { type, resolve };
      waiters.push(waiter);
      setTimeout(() => {
        if (waiters.includes(waiter)) {
          waiters.splice(waiters.indexOf(waiter), 1);
          reject(new Error(`timed out waiting for ${type}`));
        }
      }, timeoutMs);
    })
  };
}

(async () => {
  const host = client();
  const guest = client();
  await Promise.all([host.open(), guest.open()]);
  ok('both sockets open', true);

  host.send('create_room', { username: 'Host', avatar_index: 0 });
  const created = await host.wait('room_created');
  ok('room created', created && created.room_code && created.session_token);
  ok('room code is six characters', created && created.room_code.length === 6);

  guest.send('join_room', { room_code: created.room_code, username: 'Guest', avatar_index: 1 });
  const request = await host.wait('join_request');
  ok('host sees the join request', request && request.username === 'Guest');

  host.send('approve_join', { user_id: request.user_id });
  const approved = await guest.wait('join_approved');
  ok('guest approved with room state', approved && approved.state && approved.state.users.length === 2);
  ok('host is marked as host', approved && approved.state.host_id === created.user_id);

  host.send('playback_action', { action: 'change_track', position: 0, track_info: { id: 't1', title: 'One', artist: 'A', duration: 1000 } });
  const changed = await guest.wait('sync_playback');
  ok('track change reaches the guest', changed && changed.action === 'change_track');

  host.send('playback_action', { action: 'play', position: 1200 });
  const relayed = await guest.wait('sync_playback');
  ok('playback reaches the guest', relayed && relayed.action === 'play' && relayed.server_time > 0);

  guest.send('request_sync');
  const state = await guest.wait('sync_state');
  ok('sync answers with the playing track', state && state.is_playing === true && state.current_track && state.current_track.id === 't1');

  guest.send('leave_room');
  const left = await host.wait('user_left');
  ok('host sees the guest leave', left && left.username === 'Guest');

  host.ws.close();
  guest.ws.close();
  console.log(failed ? 'RESULT: FAIL' : 'RESULT: PASS');
  process.exit(failed ? 1 : 0);
})().catch((error) => {
  console.log(`ERROR ${error.message}`);
  console.log('RESULT: FAIL');
  process.exit(1);
});
