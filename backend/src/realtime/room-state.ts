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
};

export type MicRequest = { userId: string; username: string };

export type RoomRuntime = {
  addaId: string;
  members: Map<string, RoomMember>;
  slots: MicSlot[];
  requests: MicRequest[];
};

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
  if (existing) return existing;
  const slot = firstFreeSlot(room, preferred);
  if (!slot) return null;
  slot.userId = user.id;
  slot.username = user.username;
  slot.photoUrl = user.photoUrl ?? null;
  slot.muted = false;
  room.requests = room.requests.filter((request) => request.userId !== user.id);
  return slot;
}

export function releaseUser(room: RoomRuntime, userId: string) {
  room.slots.forEach((slot) => {
    if (slot.userId === userId) {
      slot.userId = null;
      slot.username = null;
      slot.photoUrl = null;
      slot.muted = false;
    }
  });
  room.requests = room.requests.filter((request) => request.userId !== userId);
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
  return {
    addaId: room.addaId,
    online: room.members.size,
    slots: room.slots,
    requests: room.requests,
    speakers: room.slots.filter((slot) => slot.userId).map((slot) => slot.userId),
    members: Array.from(room.members.entries()).map(([userId, member]) => ({
      userId,
      username: member.username,
      photoUrl: member.photoUrl,
      role: member.role,
    })),
  };
}
