export type MicSlot = {
  index: number;
  locked: boolean;
  userId: string | null;
  muted: boolean;
};

export type RoomRuntime = {
  addaId: string;
  members: Map<string, { socketId: string; username: string }>;
  slots: MicSlot[];
  requests: { userId: string; username: string }[];
};

export function createSlots(unlocked: number, capacity: number): MicSlot[] {
  return Array.from({ length: capacity }, (_, index) => ({
    index,
    locked: index >= unlocked,
    userId: null,
    muted: false,
  }));
}
