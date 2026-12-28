export type MicSlot = {
  index: number;
  locked: boolean;
  userId: string | null;
  username: string | null;
  photoUrl: string | null;
  muted: boolean;
};

export type RoomMember = {
  socketId: string;
  username: string;
  photoUrl: string | null;
  role: string;
  online: boolean;
  micGranted: boolean;
};

export type MicRequest = { userId: string; username: string };

export type RoomRuntime = {
  addaId: string;
  members: Map<string, RoomMember>;
  slots: MicSlot[];
  requests: MicRequest[];
};

export const MIC_HOLD_MS = 60_000;

const STAFF = new Set(['owner', 'admin', 'moderator']);

export function createSlots(unlocked: number, capacity: number): MicSlot[] {
  const size = Math.min(15, Math.max(4, capacity || 15));
  const open = Math.min(size, Math.max(0, unlocked));
  return Array.from({ length: size }, (_, index) => ({
    index,
    locked: index >= open,
    userId: null,
    username: null,
    photoUrl: null,
    muted: false,
  }));
}

export function isStaff(role: string) {
  return STAFF.has(role);
}

export function firstFreeSlot(room: RoomRuntime, preferred?: number): MicSlot | undefined {
  if (preferred !== undefined) {
    return room.slots.find((slot) => slot.index === preferred && !slot.locked && !slot.userId);
  }
  return room.slots.find((slot) => !slot.locked && !slot.userId);
}

export function seatUser(
  room: RoomRuntime,
  user: { id: string; username: string; photoUrl?: string | null },
  preferred?: number,
): MicSlot | null {
  const existing = room.slots.find((slot) => slot.userId === user.id);
  const member = room.members.get(user.id);
  if (existing) {
    if (member) member.micGranted = true;
    return existing;
  }
  const slot = firstFreeSlot(room, preferred);
  if (!slot) return null;
  slot.userId = user.id;
  slot.username = user.username;
  slot.photoUrl = user.photoUrl ?? null;
  slot.muted = false;
  room.requests = room.requests.filter((request) => request.userId !== user.id);
  if (member) member.micGranted = true;
  return slot;
}

export function clearSeat(room: RoomRuntime, userId: string) {
  room.slots.forEach((slot) => {
    if (slot.userId === userId) {
      slot.userId = null;
      slot.username = null;
      slot.photoUrl = null;
      slot.muted = false;
    }
  });
}

export function releaseUser(room: RoomRuntime, userId: string) {
  clearSeat(room, userId);
  room.requests = room.requests.filter((request) => request.userId !== userId);
  const member = room.members.get(userId);
  if (member) member.micGranted = false;
}

export function expireHeldSeat(room: RoomRuntime, userId: string) {
  const member = room.members.get(userId);
  if (!member || member.online) return false;
  if (!room.slots.some((slot) => slot.userId === userId)) return false;
  clearSeat(room, userId);
  return true;
}

export function markAway(room: RoomRuntime, userId: string) {
  const member = room.members.get(userId);
  if (!member) return false;
  member.online = false;
  member.socketId = '';
  return true;
}

export function markOnline(
  room: RoomRuntime,
  userId: string,
  patch: { socketId: string; username: string; photoUrl: string | null; role: string },
) {
  const existing = room.members.get(userId);
  room.members.set(userId, {
    socketId: patch.socketId,
    username: patch.username,
    photoUrl: patch.photoUrl,
    role: patch.role,
    online: true,
    micGranted: existing?.micGranted ?? false,
  });
  return room.members.get(userId)!;
}

export function restoreMic(
  room: RoomRuntime,
  user: { id: string; username: string; photoUrl?: string | null },
): 'seated' | 'queued' | 'none' {
  const member = room.members.get(user.id);
  if (!member?.micGranted) return 'none';
  if (room.slots.some((slot) => slot.userId === user.id)) return 'seated';
  const slot = seatUser(room, user);
  if (slot) return 'seated';
  if (!room.requests.some((request) => request.userId === user.id)) {
    room.requests.push({ userId: user.id, username: user.username });
  }
  return 'queued';
}

export function promoteQueue(room: RoomRuntime) {
  const seated: string[] = [];
  for (const request of [...room.requests]) {
    const member = room.members.get(request.userId);
    if (!member?.online) continue;
    const slot = seatUser(room, { id: request.userId, username: request.username, photoUrl: member.photoUrl });
    if (!slot) break;
    seated.push(request.userId);
  }
  return seated;
}

export function setSlotMute(room: RoomRuntime, userId: string, muted: boolean) {
  let changed = false;
  room.slots.forEach((slot) => {
    if (slot.userId === userId) {
      slot.muted = muted;
      changed = true;
    }
  });
  return changed;
}

export function resizeSlots(room: RoomRuntime, unlocked: number, capacity: number) {
  const next = createSlots(unlocked, capacity);
  room.slots.forEach((slot) => {
    const target = next.find((item) => item.index === slot.index);
    if (target && slot.userId && !target.locked) {
      target.userId = slot.userId;
      target.username = slot.username;
      target.photoUrl = slot.photoUrl;
      target.muted = slot.muted;
    }
  });
  room.slots = next;
}

export function publicRoom(room: RoomRuntime) {
  const members = Array.from(room.members.entries()).map(([userId, member]) => ({
    userId,
    username: member.username,
    photoUrl: member.photoUrl,
    role: member.role,
    online: member.online,
  }));
  return {
    addaId: room.addaId,
    online: members.filter((member) => member.online).length,
    slots: room.slots,
    requests: room.requests,
    speakers: room.slots.filter((slot) => slot.userId).map((slot) => slot.userId),
    members,
  };
}
