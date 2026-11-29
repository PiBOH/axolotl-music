'use strict';

/**
 * Axolotl Music DE — Listen Together relay
 *
 * The room server the desktop edition talks to: it creates rooms, lets the host
 * approve guests, relays playback actions and keeps the room state so a client
 * that reconnects can be brought back in sync.
 *
 * The server never sees an account and never stores a library: a room lives in
 * memory and disappears when its last member leaves. TLS is terminated by the
 * host in front of this process, so clients connect over `wss://`.
 *
 * Protocol: JSON frames of `{ "type": string, "payload": object | null }`.
 */

const { WebSocketServer } = require('ws');
const http = require('http');
const crypto = require('crypto');

const PORT = process.env.PORT || 8080;
const ROOM_CODE_ALPHABET = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
const ROOM_CODE_LENGTH = 6;
const MAX_USERS_PER_ROOM = 12;
const DISCONNECT_GRACE_MS = 45 * 1000;
const EMPTY_ROOM_TTL_MS = 10 * 60 * 1000;
const MAX_FRAME_BYTES = 512 * 1024;

const T = {
  CREATE_ROOM: 'create_room',
  JOIN_ROOM: 'join_room',
  LEAVE_ROOM: 'leave_room',
  APPROVE_JOIN: 'approve_join',
  REJECT_JOIN: 'reject_join',
  PLAYBACK_ACTION: 'playback_action',
  KICK_USER: 'kick_user',
  TRANSFER_HOST: 'transfer_host',
  PING: 'ping',
  REQUEST_SYNC: 'request_sync',
  RECONNECT: 'reconnect',

  ROOM_CREATED: 'room_created',
  JOIN_REQUEST: 'join_request',
  JOIN_APPROVED: 'join_approved',
  JOIN_REJECTED: 'join_rejected',
  USER_JOINED: 'user_joined',
  USER_LEFT: 'user_left',
  SYNC_PLAYBACK: 'sync_playback',
  ERROR: 'error',
  PONG: 'pong',
  HOST_CHANGED: 'host_changed',
  KICKED: 'kicked',
  SYNC_STATE: 'sync_state',
  RECONNECTED: 'reconnected',
  USER_RECONNECTED: 'user_reconnected',
  USER_DISCONNECTED: 'user_disconnected'
};

/** roomCode -> room */
const rooms = new Map();
/** sessionToken -> { roomCode, userId } */
const sessions = new Map();

const now = () => Date.now();

function send(ws, type, payload) {
  if (!ws || ws.readyState !== ws.OPEN) return;
  try {
    ws.send(JSON.stringify({ type, payload: payload === undefined ? null : payload }));
  } catch (_) {
    /* the socket is going away; onclose handles the cleanup */
  }
}

function fail(ws, code, message) {
  send(ws, T.ERROR, { code, message });
}

function newRoomCode() {
  for (let attempt = 0; attempt < 1000; attempt += 1) {
    let code = '';
    for (let i = 0; i < ROOM_CODE_LENGTH; i += 1) {
      code += ROOM_CODE_ALPHABET[crypto.randomInt(ROOM_CODE_ALPHABET.length)];
    }
    if (!rooms.has(code)) return code;
  }
  throw new Error('room code space is exhausted');
}

function newId(prefix) {
  return `${prefix}_${crypto.randomBytes(9).toString('hex')}`;
}

function roomState(room) {
  return {
    room_code: room.code,
    host_id: room.hostId,
    users: [...room.members.values()]
      .filter((member) => member.approved)
      .map((member) => ({
        user_id: member.userId,
        username: member.username,
        is_host: member.userId === room.hostId,
        is_connected: member.connected,
        avatar_index: member.avatarIndex
      })),
    current_track: room.currentTrack,
    is_playing: room.isPlaying,
    position: room.position,
    last_update: room.lastUpdate,
    volume: room.volume,
    queue: room.queue
  };
}

function syncState(room) {
  return {
    current_track: room.currentTrack,
    is_playing: room.isPlaying,
    position: room.position,
    last_update: room.lastUpdate,
    queue: room.queue,
    volume: room.volume
  };
}

function broadcast(room, type, payload, exceptUserId) {
  for (const member of room.members.values()) {
    if (!member.approved || member.userId === exceptUserId) continue;
    send(member.ws, type, payload);
  }
}

function memberOf(ws) {
  return ws && ws.member ? ws.member : null;
}

function leaveRoom(member, { silent = false } = {}) {
  if (!member || !member.room) return;
  const room = member.room;
  const wasHost = room.hostId === member.userId;
  room.members.delete(member.userId);
  if (!silent) {
    broadcast(room, T.USER_LEFT, { user_id: member.userId, username: member.username });
  }
  if (room.pending.has(member.userId)) room.pending.delete(member.userId);

  if (room.members.size === 0) {
    room.emptyAt = room.emptyAt || now();
    return;
  }
  if (wasHost) {
    const next = [...room.members.values()].find((candidate) => candidate.approved && candidate.connected)
      || [...room.members.values()].find((candidate) => candidate.approved);
    if (next) {
      room.hostId = next.userId;
      broadcast(room, T.HOST_CHANGED, { new_host_id: next.userId, new_host_name: next.username });
    }
  }
  member.room = null;
}

function createRoom(ws, payload) {
  const username = String(payload && payload.username || 'Listener').slice(0, 40);
  const avatarIndex = Number(payload && payload.avatar_index) || 0;
  const code = newRoomCode();
  const userId = newId('u');
  const token = newId('s');
  const member = {
    userId,
    username,
    avatarIndex,
    ws,
    approved: true,
    connected: true,
    room: null,
    disconnectTimer: null
  };
  const room = {
    code,
    hostId: userId,
    members: new Map([[userId, member]]),
    pending: new Map(),
    currentTrack: null,
    isPlaying: false,
    position: 0,
    lastUpdate: now(),
    volume: 1,
    queue: [],
    emptyAt: null
  };
  member.room = room;
  ws.member = member;
  rooms.set(code, room);
  sessions.set(token, { roomCode: code, userId });
  send(ws, T.ROOM_CREATED, { room_code: code, user_id: userId, session_token: token });
}

function joinRoom(ws, payload) {
  const code = String(payload && payload.room_code || '').toUpperCase().trim();
  const room = rooms.get(code);
  if (!room) return fail(ws, 'room_not_found', 'That room code does not exist.');
  if (room.members.size >= MAX_USERS_PER_ROOM) {
    return fail(ws, 'room_full', 'This room is full.');
  }
  const username = String(payload && payload.username || 'Listener').slice(0, 40);
  const avatarIndex = Number(payload && payload.avatar_index) || 0;
  const userId = newId('u');
  const member = {
    userId,
    username,
    avatarIndex,
    ws,
    approved: false,
    connected: true,
    room,
    disconnectTimer: null
  };
  ws.member = member;
  room.members.set(userId, member);
  room.pending.set(userId, member);

  const host = room.members.get(room.hostId);
  if (!host) {
    room.members.delete(userId);
    room.pending.delete(userId);
    return fail(ws, 'no_host', 'The host is not in the room.');
  }
  send(host.ws, T.JOIN_REQUEST, { user_id: userId, username });
}

function approveJoin(ws, payload) {
  const member = memberOf(ws);
  if (!member || !member.room) return fail(ws, 'not_in_room', 'You are not in a room.');
  const room = member.room;
  if (room.hostId !== member.userId) return fail(ws, 'not_host', 'Only the host can approve.');
  const target = room.members.get(String(payload && payload.user_id || ''));
  if (!target || !room.pending.has(target.userId)) {
    return fail(ws, 'unknown_user', 'That request is no longer pending.');
  }
  const token = newId('s');
  target.approved = true;
  room.pending.delete(target.userId);
  sessions.set(token, { roomCode: room.code, userId: target.userId });
  send(target.ws, T.JOIN_APPROVED, {
    room_code: room.code,
    user_id: target.userId,
    session_token: token,
    state: roomState(room)
  });
  broadcast(room, T.USER_JOINED, {
    user_id: target.userId,
    username: target.username,
    avatar_index: target.avatarIndex
  }, target.userId);
}

function rejectJoin(ws, payload) {
  const member = memberOf(ws);
  if (!member || !member.room) return;
  const room = member.room;
  if (room.hostId !== member.userId) return fail(ws, 'not_host', 'Only the host can reject.');
  const target = room.members.get(String(payload && payload.user_id || ''));
  if (!target) return;
  send(target.ws, T.JOIN_REJECTED, { reason: String(payload && payload.reason || 'The host declined.') });
  room.members.delete(target.userId);
  room.pending.delete(target.userId);
  target.room = null;
}

function playbackAction(ws, payload) {
  const member = memberOf(ws);
  if (!member || !member.room) return fail(ws, 'not_in_room', 'You are not in a room.');
  const room = member.room;
  if (room.hostId !== member.userId) return fail(ws, 'not_host', 'Only the host drives playback.');
  const action = payload || {};

  switch (action.action) {
    case 'play':
      room.isPlaying = true;
      if (action.track_info) room.currentTrack = action.track_info;
      if (typeof action.position === 'number') room.position = action.position;
      break;
    case 'pause':
      room.isPlaying = false;
      if (typeof action.position === 'number') room.position = action.position;
      break;
    case 'seek':
      if (typeof action.position === 'number') room.position = action.position;
      break;
    case 'change_track':
      room.currentTrack = action.track_info || room.currentTrack;
      room.position = typeof action.position === 'number' ? action.position : 0;
      room.lastUpdate = now();
      break;
    case 'queue_clear':
      room.queue = [];
      break;
    case 'queue_remove':
      room.queue = room.queue.filter((track) => track && track.id !== action.track_id);
      break;
    case 'queue_add':
      if (action.track_info) {
        if (action.insert_next) room.queue.unshift(action.track_info);
        else room.queue.push(action.track_info);
      }
      break;
    case 'sync_queue':
      if (Array.isArray(action.queue)) room.queue = action.queue;
      break;
    case 'set_volume':
      if (typeof action.volume === 'number') room.volume = action.volume;
      break;
    default:
      break;
  }

  room.lastUpdate = now();
  broadcast(room, T.SYNC_PLAYBACK, { ...action, server_time: room.lastUpdate }, member.userId);
}

function kickUser(ws, payload) {
  const member = memberOf(ws);
  if (!member || !member.room) return;
  const room = member.room;
  if (room.hostId !== member.userId) return fail(ws, 'not_host', 'Only the host can remove a listener.');
  const target = room.members.get(String(payload && payload.user_id || ''));
  if (!target) return;
  send(target.ws, T.KICKED, { reason: String(payload && payload.reason || 'You were removed from the room.') });
  room.members.delete(target.userId);
  room.pending.delete(target.userId);
  target.room = null;
  broadcast(room, T.USER_LEFT, { user_id: target.userId, username: target.username });
}

function transferHost(ws, payload) {
  const member = memberOf(ws);
  if (!member || !member.room) return;
  const room = member.room;
  if (room.hostId !== member.userId) return fail(ws, 'not_host', 'Only the host can pass the room on.');
  const next = room.members.get(String(payload && payload.new_host_id || ''));
  if (!next || !next.approved) return fail(ws, 'unknown_user', 'That listener is not in the room.');
  room.hostId = next.userId;
  broadcast(room, T.HOST_CHANGED, { new_host_id: next.userId, new_host_name: next.username });
}

function reconnect(ws, payload) {
  const token = String(payload && payload.session_token || '');
  const session = sessions.get(token);
  if (!session) return fail(ws, 'unknown_session', 'That session has expired.');
  const room = rooms.get(session.roomCode);
  if (!room) {
    sessions.delete(token);
    return fail(ws, 'room_not_found', 'That room no longer exists.');
  }
  const member = room.members.get(session.userId);
  if (!member) {
    sessions.delete(token);
    return fail(ws, 'unknown_session', 'That session is no longer in the room.');
  }
  if (member.disconnectTimer) {
    clearTimeout(member.disconnectTimer);
    member.disconnectTimer = null;
  }
  member.ws = ws;
  member.connected = true;
  ws.member = member;
  send(ws, T.RECONNECTED, {
    room_code: room.code,
    user_id: member.userId,
    state: roomState(room),
    is_host: room.hostId === member.userId
  });
  broadcast(room, T.USER_RECONNECTED, { user_id: member.userId, username: member.username }, member.userId);
}

function onMessage(ws, raw) {
  if (raw.length > MAX_FRAME_BYTES) return fail(ws, 'frame_too_large', 'Message too large.');
  let frame;
  try {
    frame = JSON.parse(raw);
  } catch (_) {
    return fail(ws, 'bad_json', 'Message is not JSON.');
  }
  const type = frame && frame.type;
  const payload = frame ? frame.payload : null;

  switch (type) {
    case T.CREATE_ROOM:
      return createRoom(ws, payload);
    case T.JOIN_ROOM:
      return joinRoom(ws, payload);
    case T.APPROVE_JOIN:
      return approveJoin(ws, payload);
    case T.REJECT_JOIN:
      return rejectJoin(ws, payload);
    case T.PLAYBACK_ACTION:
      return playbackAction(ws, payload);
    case T.KICK_USER:
      return kickUser(ws, payload);
    case T.TRANSFER_HOST:
      return transferHost(ws, payload);
    case T.RECONNECT:
      return reconnect(ws, payload);
    case T.LEAVE_ROOM: {
      const member = memberOf(ws);
      leaveRoom(member);
      return undefined;
    }
    case T.REQUEST_SYNC: {
      const member = memberOf(ws);
      if (!member || !member.room) return fail(ws, 'not_in_room', 'You are not in a room.');
      return send(ws, T.SYNC_STATE, syncState(member.room));
    }
    case T.PING:
      return send(ws, T.PONG, null);
    default:
      return fail(ws, 'unknown_type', `Unknown message type: ${String(type)}`);
  }
}

function onClose(ws) {
  const member = memberOf(ws);
  if (!member || !member.room) return;
  const room = member.room;
  member.connected = false;
  broadcast(room, T.USER_DISCONNECTED, { user_id: member.userId, username: member.username }, member.userId);
  if (room.hostId === member.userId) {
    // The host keeps the room open for the grace period so a flaky connection
    // does not hand the room to somebody else.
    member.disconnectTimer = setTimeout(() => leaveRoom(member), DISCONNECT_GRACE_MS);
    member.disconnectTimer.unref?.();
  } else {
    member.disconnectTimer = setTimeout(() => leaveRoom(member), DISCONNECT_GRACE_MS);
    member.disconnectTimer.unref?.();
  }
}

// ---------------------------------------------------------------------------
// HTTP surface: a health endpoint the host and the app can poll.
// ---------------------------------------------------------------------------

const server = http.createServer((req, res) => {
  if (req.url === '/health' || req.url === '/') {
    res.writeHead(200, { 'content-type': 'application/json' });
    res.end(JSON.stringify({
      service: 'axolotl-listen-together',
      status: 'ok',
      rooms: rooms.size,
      listeners: [...rooms.values()].reduce((total, room) => total + room.members.size, 0)
    }));
    return;
  }
  res.writeHead(404, { 'content-type': 'application/json' });
  res.end(JSON.stringify({ error: 'not_found' }));
});

const wss = new WebSocketServer({ server, maxPayload: MAX_FRAME_BYTES });

wss.on('connection', (ws) => {
  ws.isAlive = true;
  ws.on('pong', () => { ws.isAlive = true; });
  ws.on('message', (data) => onMessage(ws, data.toString()));
  ws.on('close', () => onClose(ws));
  ws.on('error', () => onClose(ws));
});

const heartbeat = setInterval(() => {
  for (const ws of wss.clients) {
    if (!ws.isAlive) {
      ws.terminate();
      continue;
    }
    ws.isAlive = false;
    ws.ping();
  }
}, 30 * 1000);
heartbeat.unref?.();

const reaper = setInterval(() => {
  const cutoff = now() - EMPTY_ROOM_TTL_MS;
  for (const [code, room] of rooms) {
    if (room.members.size === 0) {
      room.emptyAt = room.emptyAt || now();
      if (room.emptyAt < cutoff) rooms.delete(code);
    } else {
      room.emptyAt = null;
    }
  }
}, 60 * 1000);
reaper.unref?.();

server.listen(PORT, () => {
  console.log(`axolotl listen together relay listening on :${PORT} (http + ws)`);
});
