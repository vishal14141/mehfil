import { BadRequestException, Injectable } from '@nestjs/common';
import { DataSource } from 'typeorm';
import { levelFromXp } from '../common/ids';
import {
  AchievementEntity,
  DailyRewardEntity,
  NotificationEntity,
  RewardClaimEntity,
  RewardHistoryEntity,
  UserAchievementEntity,
  UserEntity,
  UserVipEntity,
  VipMembershipEntity,
} from '../database/entities';
import { WalletService } from '../wallet/wallet.service';

@Injectable()
export class ProgressionService {
  constructor(
    private readonly dataSource: DataSource,
    private readonly wallet: WalletService,
  ) {}

  async addXp(userId: string, amount: number) {
    const users = this.dataSource.getRepository(UserEntity);
    const user = await users.findOneByOrFail({ id: userId });
    const previous = user.level;
    user.xp += amount;
    user.level = levelFromXp(user.xp);
    await users.save(user);
    if (user.level > previous) {
      await this.notify(userId, 'level_up', 'Level up', `You reached level ${user.level}`);
      if (user.level >= 5) await this.grantAchievement(userId, 'level_5');
    }
    return user;
  }

  async grantAchievement(userId: string, achievementId: string) {
    const existing = await this.dataSource.getRepository(UserAchievementEntity).findOne({
      where: { userId, achievementId },
    });
    if (existing) return;
    const achievement = await this.dataSource.getRepository(AchievementEntity).findOneBy({ id: achievementId });
    if (!achievement) return;
    await this.dataSource.getRepository(UserAchievementEntity).save({ userId, achievementId });
    await this.dataSource.transaction(async (manager) => {
      if (achievement.coinReward > 0) {
        await this.wallet.credit(
          manager,
          userId,
          achievement.coinReward,
          'coins',
          'achievement',
          `ach:${userId}:${achievementId}`,
        );
      }
    });
    if (achievement.xpReward > 0) await this.addXp(userId, achievement.xpReward);
    await this.dataSource.getRepository(RewardHistoryEntity).save({
      userId,
      title: achievement.name,
      coins: achievement.coinReward,
      xp: achievement.xpReward,
    });
  }

  async dailyStatus(userId: string) {
    const today = new Date().toISOString().slice(0, 10);
    const claimed = await this.dataSource.getRepository(RewardClaimEntity).findOne({
      where: { userId, rewardType: 'daily', rewardKey: today },
    });
    const history = await this.dataSource.getRepository(RewardClaimEntity).find({
      where: { userId, rewardType: 'daily' },
      order: { rewardKey: 'DESC' },
      take: 7,
    });
    const streak = history.length;
    const dayIndex = ((streak % 7) + 1) as number;
    const reward = await this.dataSource.getRepository(DailyRewardEntity).findOneBy({
      dayIndex: claimed ? ((Math.max(streak - 1, 0) % 7) + 1) : dayIndex,
    });
    const catalog = await this.dataSource.getRepository(DailyRewardEntity).find({ order: { dayIndex: 'ASC' } });
    return { claimedToday: Boolean(claimed), dayIndex: reward?.dayIndex ?? 1, reward, catalog };
  }

  async claimDaily(userId: string) {
    const today = new Date().toISOString().slice(0, 10);
    const status = await this.dailyStatus(userId);
    if (status.claimedToday) throw new BadRequestException('Daily reward already claimed');
    const reward = status.reward!;
    await this.dataSource.transaction(async (manager) => {
      await manager.save(RewardClaimEntity, {
        userId,
        rewardType: 'daily',
        rewardKey: today,
        coins: reward.coins,
        xp: reward.xp,
      });
      await this.wallet.credit(manager, userId, reward.coins, 'coins', 'daily_reward', `daily:${userId}:${today}`);
      await manager.save(RewardHistoryEntity, {
        userId,
        title: `Day ${reward.dayIndex} login reward`,
        coins: reward.coins,
        xp: reward.xp,
      });
    });
    await this.addXp(userId, reward.xp);
    return this.dailyStatus(userId);
  }

  async rewardHistory(userId: string) {
    return this.dataSource.getRepository(RewardHistoryEntity).find({
      where: { userId },
      order: { createdAt: 'DESC' },
      take: 50,
    });
  }

  async achievements(userId: string) {
    const all = await this.dataSource.getRepository(AchievementEntity).find();
    const unlocked = await this.dataSource.getRepository(UserAchievementEntity).find({ where: { userId } });
    const set = new Set(unlocked.map((u) => u.achievementId));
    return all.map((a) => ({ ...a, unlocked: set.has(a.id) }));
  }

  async vipCatalog() {
    return this.dataSource.getRepository(VipMembershipEntity).find({ order: { level: 'ASC' } });
  }

  async purchaseVip(userId: string, level: number, idempotencyKey: string) {
    const plan = await this.dataSource.getRepository(VipMembershipEntity).findOneBy({ level });
    if (!plan) throw new BadRequestException('Unknown VIP level');
    await this.dataSource.transaction(async (manager) => {
      await this.wallet.debit(manager, userId, plan.priceDiamonds, 'diamonds', 'vip_purchase', idempotencyKey);
      const expires = new Date(Date.now() + 30 * 24 * 3600 * 1000);
      await manager.save(UserVipEntity, { userId, level, expiresAt: expires });
      await manager.update(UserEntity, { id: userId }, { vipLevel: level });
    });
    await this.grantAchievement(userId, 'vip_member');
    await this.notify(userId, 'vip', 'VIP activated', `${plan.name} is now active for 30 days`);
    return this.vipCatalog();
  }

  async notify(userId: string, type: string, title: string, body: string, payload: Record<string, unknown> = {}) {
    await this.dataSource.getRepository(NotificationEntity).save({ userId, type, title, body, payload });
  }
}
