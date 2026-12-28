import { BadRequestException, Injectable, NotFoundException } from '@nestjs/common';
import { DataSource, ILike } from 'typeorm';
import {
  NotificationEntity,
  UserEntity,
  UserInventoryEntity,
  UserProfileEntity,
} from '../database/entities';
import { AuthService } from '../auth/auth.service';
import { WalletService } from '../wallet/wallet.service';
import { ProgressionService } from '../progression/progression.service';

@Injectable()
export class UsersService {
  constructor(
    private readonly dataSource: DataSource,
    private readonly auth: AuthService,
    private readonly wallet: WalletService,
    private readonly progression: ProgressionService,
  ) {}

  async me(userId: string) {
    const user = await this.dataSource.getRepository(UserEntity).findOneBy({ id: userId });
    if (!user) throw new NotFoundException('User not found');
    const wallet = await this.wallet.getWallet(userId);
    const inventory = await this.dataSource.getRepository(UserInventoryEntity).find({ where: { userId } });
    const achievements = await this.progression.achievements(userId);
    return { ...this.auth.publicUser(user), wallet, inventory, achievements };
  }

  async updateProfile(userId: string, patch: { username?: string; photoUrl?: string; country?: string; bio?: string }) {
    const users = this.dataSource.getRepository(UserEntity);
    const user = await users.findOneBy({ id: userId });
    if (!user) throw new NotFoundException('User not found');
    if (patch.username) {
      const taken = await users.findOne({ where: { username: patch.username } });
      if (taken && taken.id !== userId) throw new BadRequestException('Username is taken');
      user.username = patch.username.slice(0, 32);
    }
    if (patch.photoUrl !== undefined) user.photoUrl = patch.photoUrl;
    if (patch.country) user.country = patch.country;
    if (patch.bio !== undefined) user.bio = patch.bio.slice(0, 240);
    await users.save(user);
    await this.dataSource.getRepository(UserProfileEntity).save({
      userId,
      username: user.username,
      photoUrl: user.photoUrl,
      country: user.country,
      bio: user.bio,
    });
    return this.me(userId);
  }

  async search(query: string) {
    if (!query || query.length < 2) return [];
    const users = await this.dataSource.getRepository(UserEntity).find({
      where: [{ username: ILike(`%${query}%`) }, { mehfilId: ILike(`%${query}%`) }, { displayName: ILike(`%${query}%`) }],
      take: 20,
    });
    return users.map((u) => this.auth.publicUser(u));
  }

  async notifications(userId: string) {
    return this.dataSource.getRepository(NotificationEntity).find({
      where: { userId },
      order: { createdAt: 'DESC' },
      take: 50,
    });
  }

  async markRead(userId: string) {
    await this.dataSource.getRepository(NotificationEntity).update({ userId }, { read: true });
    return this.notifications(userId);
  }

  async updatePrefs(userId: string, prefs: Record<string, boolean>) {
    const user = await this.dataSource.getRepository(UserEntity).findOneByOrFail({ id: userId });
    user.notificationPrefs = { ...user.notificationPrefs, ...prefs };
    await this.dataSource.getRepository(UserEntity).save(user);
    return user.notificationPrefs;
  }

  async saveFcm(userId: string, token: string) {
    await this.dataSource.getRepository(UserEntity).update({ id: userId }, { fcmToken: token });
    return { ok: true };
  }
}
