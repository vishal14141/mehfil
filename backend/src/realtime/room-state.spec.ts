import { createSlots, releaseUser, seatUser, setSlotMute, type RoomRuntime } from './room-state';

function room(): RoomRuntime {
  return {
    addaId: 'adda',
    members: new Map(),
    slots: createSlots(5, 15),
    requests: [],
  };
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
    const seated = seatUser(live, { id: 'u1', username: 'Aarav' });
    expect(seated?.index).toBe(0);
    expect(seatUser(live, { id: 'u1', username: 'Aarav' })?.index).toBe(0);
    expect(setSlotMute(live, 'u1', true)).toBe(true);
    expect(live.slots[0].muted).toBe(true);
    releaseUser(live, 'u1');
    expect(live.slots[0].userId).toBeNull();
  });

  it('refuses a locked preferred seat and drops pending requests on seat', () => {
    const live = room();
    live.requests.push({ userId: 'u2', username: 'Meera' });
    expect(seatUser(live, { id: 'u2', username: 'Meera' }, 6)).toBeNull();
    expect(live.requests).toHaveLength(1);
    expect(seatUser(live, { id: 'u2', username: 'Meera' }, 1)?.index).toBe(1);
    expect(live.requests).toHaveLength(0);
  });
});
