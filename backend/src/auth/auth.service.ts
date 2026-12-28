import { BadRequestException, Injectable, UnauthorizedException } from '@nestjs/common';
import { JwtService } from '@nestjs/jwt';
import { OAuth2Client } from 'google-auth-library';
import { DataSource } from 'typeorm';
import { randomCode } from '../common/ids';
import {
  GoogleAccountEntity,
  UserEntity,
  UserProfileEntity,
  WalletEntity,
} from '../database/entities';
import { ProgressionService } from '../progression/progression.service';

type GoogleIdentity = {
  googleUid: string;
  email: string;
  displayName: string;
  photoUrl?: string;
};

@Injectable()
export class AuthService {
  private readonly google = new OAuth2Client(process.env.GOOGLE_CLIENT_ID || undefined);

  constructor(
    private readonly dataSource: DataSource,
    private readonly jwt: JwtService,
    private readonly progression: ProgressionService,
  ) {}

  async loginWithGoogleIdToken(idToken: string) {
    const identity = await this.verifyGoogleIdToken(idToken);
    return this.upsertGoogleUser(identity);
  }

  async loginWithDevGoogle(identity: GoogleIdentity) {
    if (process.env.ALLOW_DEV_GOOGLE_AUTH !== 'true') {
      throw new UnauthorizedException('Development Google auth is disabled');
    }
    if (!identity.googleUid || !identity.email || !identity.displayName) {
      throw new BadRequestException('Google identity is incomplete');
    }
    return this.upsertGoogleUser(identity);
  }

  private async verifyGoogleIdToken(idToken: string): Promise<GoogleIdentity> {
    try {
      const ticket = await this.google.verifyIdToken({
        idToken,
        audience: process.env.GOOGLE_CLIENT_ID || undefined,
      });
      const payload = ticket.getPayload();
      if (!payload?.sub || !payload.email) {
        throw new UnauthorizedException('Invalid Google credential');
      }
      return {
        googleUid: payload.sub,
        email: payload.email,
        displayName: payload.name || payload.email.split('@')[0],
        photoUrl: payload.picture,
      };
    } catch {
      throw new UnauthorizedException('Google credential verification failed');
    }
  }

  private async upsertGoogleUser(identity: GoogleIdentity) {
    const users = this.dataSource.getRepository(UserEntity);
    let user = await users.findOne({ where: { googleUid: identity.googleUid } });
    let created = false;
    if (!user) {
      created = true;
      const username = await this.uniqueUsername(identity.displayName);
      user = await users.save(
        users.create({
          mehfilId: randomCode('MF', 8),
          googleUid: identity.googleUid,
          email: identity.email,
          displayName: identity.displayName,
          photoUrl: identity.photoUrl ?? null,
          username,
          country: 'India',
          bio: '',
          notificationPrefs: {
            friendRequests: true,
            roomInvitations: true,
            gifts: true,
            levelUp: true,
            vip: true,
            rewards: true,
            system: true,
          },
          lastLoginAt: new Date(),
        }),
      );
      await this.dataSource.getRepository(GoogleAccountEntity).save({
        userId: user.id,
        googleUid: identity.googleUid,
        email: identity.email,
        displayName: identity.displayName,
        photoUrl: identity.photoUrl ?? null,
      });
      await this.dataSource.getRepository(UserProfileEntity).save({
        userId: user.id,
        username,
        photoUrl: identity.photoUrl ?? null,
        country: 'India',
        bio: '',
      });
      await this.dataSource.getRepository(WalletEntity).save({
        userId: user.id,
        coins: '2500',
        diamonds: '40',
      });
      await this.progression.grantAchievement(user.id, 'first_login');
    } else {
      user.email = identity.email;
      user.displayName = identity.displayName;
      if (identity.photoUrl) user.photoUrl = identity.photoUrl;
      user.lastLoginAt = new Date();
      await users.save(user);
    }
    const token = await this.jwt.signAsync({
      sub: user.id,
      googleUid: user.googleUid,
      mehfilId: user.mehfilId,
    });
    return { token, created, user: this.publicUser(user) };
  }

  private async uniqueUsername(displayName: string) {
    const base = displayName.replace(/[^a-zA-Z0-9]/g, '').slice(0, 12) || 'Mehfil';
    const users = this.dataSource.getRepository(UserEntity);
    for (let i = 0; i < 20; i += 1) {
      const candidate = `${base}${Math.floor(1000 + Math.random() * 9000)}`;
      const exists = await users.findOne({ where: { username: candidate } });
      if (!exists) return candidate;
    }
    return `${base}${Date.now().toString().slice(-6)}`;
  }

  publicUser(user: UserEntity) {
    return {
      id: user.id,
      mehfilId: user.mehfilId,
      email: user.email,
      displayName: user.displayName,
      username: user.username,
      photoUrl: user.photoUrl,
      country: user.country,
      bio: user.bio,
      level: user.level,
      xp: user.xp,
      vipLevel: user.vipLevel,
      equippedEntryEffectId: user.equippedEntryEffectId,
      equippedChatEffectId: user.equippedChatEffectId,
      equippedUsernameEffectId: user.equippedUsernameEffectId,
      equippedBubbleEffectId: user.equippedBubbleEffectId,
      notificationPrefs: user.notificationPrefs,
    };
  }
}
