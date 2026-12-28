import {
  createSlots,
  markAway,
  markOnline,
  promoteQueue,
  expireHeldSeat,
  releaseUser,
  restoreMic,
  seatUser,
  setSlotMute,
  type RoomRuntime,
} from './room-state';

function room(): RoomRuntime {
  return {
    addaId: 'adda',
    members: new Map(),
    slots: createSlots(5, 15),
    requests: [],
  };
}

function join(live: RoomRuntime, id: string, username: string) {
  markOnline(live, id, { socketId: id, username, photoUrl: null, role: 'member' });
}

describe('room mic seats', () => {
  it('opens the first seats and locks the rest', () => {
    const slots = createSlots(5, 15);
    expect(slots).toHaveLength(15);
    expect(slots.filter((slot) => !slot.locked)).toHaveLength(5);
    expect(slots[5].locked).toBe(true);
  });

  it('seats a speaker, mutes them, and frees the seat', () => {
    const live = room();
    join(live, 'u1', 'Aarav');
    const seated = seatUser(live, { id: 'u1', username: 'Aarav' });
    expect(seated?.index).toBe(0);
    expect(seatUser(live, { id: 'u1', username: 'Aarav' })?.index).toBe(0);
    expect(setSlotMute(live, 'u1', true)).toBe(true);
    expect(live.slots[0].muted).toBe(true);
    releaseUser(live, 'u1');
    expect(live.slots[0].userId).toBeNull();
    expect(live.members.get('u1')?.micGranted).toBe(false);
  });

  it('refuses a locked preferred seat and drops pending requests on seat', () => {
    const live = room();
    join(live, 'u2', 'Meera');
    live.requests.push({ userId: 'u2', username: 'Meera' });
    expect(seatUser(live, { id: 'u2', username: 'Meera' }, 6)).toBeNull();
    expect(live.requests).toHaveLength(1);
    expect(seatUser(live, { id: 'u2', username: 'Meera' }, 1)?.index).toBe(1);
    expect(live.requests).toHaveLength(0);
  });

  it('keeps a seat while the speaker is away and restores it on return', () => {
    const live = room();
    join(live, 'u1', 'Aarav');
    seatUser(live, { id: 'u1', username: 'Aarav' });
    markAway(live, 'u1');
    expect(live.slots[0].userId).toBe('u1');
    expect(live.members.get('u1')?.online).toBe(false);
    markOnline(live, 'u1', { socketId: 'again', username: 'Aarav', photoUrl: null, role: 'member' });
    expect(restoreMic(live, { id: 'u1', username: 'Aarav' })).toBe('seated');
    expect(live.slots[0].userId).toBe('u1');
  });

  it('reseats a returning speaker when a mic is free, otherwise queues them', () => {
    const live = room();
    join(live, 'u1', 'Aarav');
    seatUser(live, { id: 'u1', username: 'Aarav' });
    markAway(live, 'u1');
    expect(expireHeldSeat(live, 'u1')).toBe(true);
    expect(live.members.get('u1')?.micGranted).toBe(true);
    live.slots.filter((slot) => !slot.locked).forEach((slot, index) => {
      const id = `busy-${index}`;
      join(live, id, id);
      seatUser(live, { id, username: id });
    });
    markOnline(live, 'u1', { socketId: 'back', username: 'Aarav', photoUrl: null, role: 'member' });
    expect(restoreMic(live, { id: 'u1', username: 'Aarav' })).toBe('queued');
    expect(live.requests[0].userId).toBe('u1');
    releaseUser(live, 'busy-0');
    expect(promoteQueue(live)).toEqual(['u1']);
    expect(live.slots.some((slot) => slot.userId === 'u1')).toBe(true);
  });

  it('does not restore a mic after the speaker leaves the Adda', () => {
    const live = room();
    join(live, 'u1', 'Aarav');
    seatUser(live, { id: 'u1', username: 'Aarav' });
    releaseUser(live, 'u1');
    live.members.delete('u1');
    markOnline(live, 'u1', { socketId: 'fresh', username: 'Aarav', photoUrl: null, role: 'member' });
    expect(restoreMic(live, { id: 'u1', username: 'Aarav' })).toBe('none');
    expect(live.slots.every((slot) => slot.userId !== 'u1')).toBe(true);
  });
});
