import { levelFromXp, periodKeys, randomCode } from './ids';

describe('ids', () => {
  it('creates prefixed unique-looking codes', () => {
    expect(randomCode('MF', 8)).toMatch(/^MF[A-Z0-9]{8}$/);
  });

  it('maps xp to levels', () => {
    expect(levelFromXp(0)).toBe(1);
    expect(levelFromXp(100)).toBe(2);
    expect(levelFromXp(5800)).toBe(10);
  });

  it('builds period keys', () => {
    const keys = periodKeys(new Date('2026-12-28T00:00:00Z'));
    expect(keys.daily).toBe('2026-12-28');
    expect(keys.monthly).toBe('2026-12');
    expect(keys.weekly).toMatch(/^2026-W/);
  });
});
