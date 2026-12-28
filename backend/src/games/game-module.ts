/**
 * Future entertainment modules plug in here without changing Adda room architecture.
 * MEHFIL currently ships social rooms only. No games are implemented.
 */
export type GameModuleDescriptor = {
  id: string;
  name: string;
  kind: 'multiplayer' | 'casual' | 'room' | 'competitive' | 'challenge';
  minPlayers: number;
  maxPlayers: number;
};

export interface GameModule {
  descriptor: GameModuleDescriptor;
  createSession(addaId: string, hostUserId: string): Promise<{ sessionId: string }>;
  handleAction(sessionId: string, userId: string, action: unknown): Promise<unknown>;
  destroySession(sessionId: string): Promise<void>;
}

export class GameModuleRegistry {
  private modules = new Map<string, GameModule>();

  register(module: GameModule) {
    this.modules.set(module.descriptor.id, module);
  }

  list(): GameModuleDescriptor[] {
    return [...this.modules.values()].map((m) => m.descriptor);
  }
}

export const gameModuleRegistry = new GameModuleRegistry();
