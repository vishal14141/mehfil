export function randomCode(prefix: string, length = 8): string {
  const alphabet = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
  let out = prefix;
  for (let i = 0; i < length; i += 1) {
    out += alphabet[Math.floor(Math.random() * alphabet.length)];
  }
  return out;
}

export function periodKeys(now = new Date()) {
  const iso = now.toISOString();
  const daily = iso.slice(0, 10);
  const monthly = iso.slice(0, 7);
  const tmp = new Date(Date.UTC(now.getUTCFullYear(), now.getUTCMonth(), now.getUTCDate()));
  const dayNum = tmp.getUTCDay() || 7;
  tmp.setUTCDate(tmp.getUTCDate() + 4 - dayNum);
  const yearStart = new Date(Date.UTC(tmp.getUTCFullYear(), 0, 1));
  const week = Math.ceil(((tmp.getTime() - yearStart.getTime()) / 86400000 + 1) / 7);
  const weekly = `${tmp.getUTCFullYear()}-W${String(week).padStart(2, '0')}`;
  return { daily, weekly, monthly };
}

export function xpForLevel(level: number): number {
  const table = [0, 0, 100, 250, 500, 900, 1400, 2100, 3000, 4200, 5800];
  if (level <= 10) return table[level] ?? 0;
  return 5800 + (level - 10) * 2000;
}

export function levelFromXp(xp: number): number {
  let level = 1;
  for (let i = 2; i <= 20; i += 1) {
    if (xp >= xpForLevel(i)) level = i;
    else break;
  }
  return level;
}
