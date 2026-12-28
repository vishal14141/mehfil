import {
  BadRequestException,
  ForbiddenException,
  Injectable,
  NotFoundException,
} from '@nestjs/common';
import * as bcrypt from 'bcrypt';
import { DataSource, ILike } from 'typeorm';
import { randomCode } from '../common/ids';
import {
  AddaEntity,
  AddaJoinRequestEntity,
  AddaMemberEntity,
  AddaRoleEntity,
  AddaSettingsEntity,
  BannedUserEntity,
  RoomMessageEntity,
  UserEntity,
} from '../database/entities';
import { ProgressionService } from '../progression/progression.service';

const ROLE_RANK: Record<string, number> = {
  visitor: 0,
  member: 1,
  moderator: 2,
  admin: 3,
  owner: 4,
};

@Injectable()
export class AddaService {
  constructor(
    private readonly dataSource: DataSource,
    private readonly progression: ProgressionService,
  ) {}

  async list(query: {
    q?: string;
    category?: string;
    country?: string;
    language?: string;
    visibility?: string;
    sort?: string;
    page?: number;
  }) {
    const page = Math.max(1, query.page ?? 1);
    const take = 20;
    const qb = this.dataSource.getRepository(AddaEntity).createQueryBuilder('a');
    if (query.q) {
      qb.andWhere('(a.name ILIKE :q OR a.adda_id ILIKE :q)', { q: `%${query.q}%` });
    }
    if (query.category) qb.andWhere('a.category = :category', { category: query.category });
    if (query.country) qb.andWhere('a.country = :country', { country: query.country });
    if (query.language) qb.andWhere('a.language = :language', { language: query.language });
    if (query.visibility === 'public') qb.andWhere('a.is_private = false');
    if (query.visibility === 'private') qb.andWhere('a.is_private = true');
    if (query.sort === 'new') qb.orderBy('a.created_at', 'DESC');
    else if (query.sort === 'featured') qb.andWhere('a.is_featured = true').orderBy('a.level', 'DESC');
    else if (query.sort === 'trending') qb.andWhere('a.is_trending = true').orderBy('a.level', 'DESC');
    else qb.orderBy('a.pinned_until', 'DESC', 'NULLS LAST').addOrderBy('a.level', 'DESC');
    const [rows, total] = await qb.skip((page - 1) * take).take(take).getManyAndCount();
    const cards = await Promise.all(rows.map((row) => this.toCard(row)));
    return { items: cards, page, total };
  }

  async home(userId: string) {
    const [featured, trending, popular, recommended, recent] = await Promise.all([
      this.list({ sort: 'featured' }),
      this.list({ sort: 'trending' }),
      this.list({ sort: 'popular' }),
      this.list({ sort: 'popular' }),
      this.recent(userId),
    ]);
    return {
      featured: featured.items,
      trending: trending.items,
      popular: popular.items,
      recommended: recommended.items.slice(0, 6),
      recent,
    };
  }

  async recent(userId: string) {
    const memberships = await this.dataSource.getRepository(AddaMemberEntity).find({
      where: { userId },
      order: { lastVisitedAt: 'DESC' },
      take: 8,
    });
    const cards = [];
    for (const membership of memberships) {
      const adda = await this.dataSource.getRepository(AddaEntity).findOneBy({ id: membership.addaId });
      if (adda) cards.push(await this.toCard(adda));
    }
    return cards;
  }

  async create(userId: string, body: any) {
    if (!body?.name || String(body.name).trim().length < 3) {
      throw new BadRequestException('Adda name must be at least 3 characters');
    }
    const adda = await this.dataSource.getRepository(AddaEntity).save({
      addaId: randomCode('AD', 6),
      name: String(body.name).trim().slice(0, 48),
      logoUrl: body.logoUrl ?? null,
      posterUrl: body.posterUrl ?? null,
      description: String(body.description ?? '').slice(0, 400),
      country: body.country || 'India',
      language: body.language || 'Hindi',
      topics: Array.isArray(body.topics) ? body.topics.slice(0, 6) : [],
      category: body.category || 'Social',
      isPrivate: Boolean(body.isPrivate),
      passwordHash: body.password ? await bcrypt.hash(String(body.password), 10) : null,
      capacity: Math.min(500, Math.max(8, Number(body.capacity) || 50)),
      micCapacity: 15,
      unlockedMicSlots: 5,
      ownerId: userId,
      isFeatured: false,
      isTrending: false,
    });
    await this.dataSource.getRepository(AddaMemberEntity).save({
      addaId: adda.id,
      userId,
      role: 'owner',
      lastVisitedAt: new Date(),
    });
    await this.dataSource.getRepository(AddaRoleEntity).save({ addaId: adda.id, userId, role: 'owner' });
    await this.dataSource.getRepository(AddaSettingsEntity).save({ addaId: adda.id });
    await this.progression.grantAchievement(userId, 'first_adda');
    return this.detail(adda.id, userId);
  }

  async detail(idOrCode: string, userId?: string) {
    const adda = await this.findAdda(idOrCode);
    const card = await this.toCard(adda);
    const members = await this.members(adda.id);
    const role = userId ? await this.roleOf(adda.id, userId) : 'visitor';
    return { ...card, description: adda.description, language: adda.language, country: adda.country, announcement: adda.announcement, micCapacity: adda.micCapacity, unlockedMicSlots: adda.unlockedMicSlots, hasPassword: Boolean(adda.passwordHash), role, members };
  }

  async join(userId: string, idOrCode: string, password?: string) {
    const adda = await this.findAdda(idOrCode);
    const banned = await this.dataSource.getRepository(BannedUserEntity).findOne({
      where: { addaId: adda.id, userId },
    });
    if (banned) throw new ForbiddenException('You are banned from this Adda');
    const existingMember = await this.dataSource.getRepository(AddaMemberEntity).findOne({
      where: { addaId: adda.id, userId },
    });
    if (adda.passwordHash && !existingMember) {
      const ok = password ? await bcrypt.compare(password, adda.passwordHash) : false;
      if (!ok) throw new ForbiddenException('Incorrect Adda password');
    }
    if (adda.isPrivate) {
      const member = existingMember;
      if (!member) {
        const request = await this.dataSource.getRepository(AddaJoinRequestEntity).findOne({
          where: { addaId: adda.id, userId },
        });
        if (!request || request.status !== 'accepted') {
          throw new ForbiddenException('This Adda is private. Request access first.');
        }
      }
    }
    const count = await this.dataSource.getRepository(AddaMemberEntity).count({ where: { addaId: adda.id } });
    let membership = await this.dataSource.getRepository(AddaMemberEntity).findOne({
      where: { addaId: adda.id, userId },
    });
    if (!membership) {
      if (count >= adda.capacity) throw new BadRequestException('Adda is full');
      membership = await this.dataSource.getRepository(AddaMemberEntity).save({
        addaId: adda.id,
        userId,
        role: 'member',
        lastVisitedAt: new Date(),
      });
      await this.dataSource.getRepository(AddaRoleEntity).save({
        addaId: adda.id,
        userId,
        role: 'member',
      });
    } else {
      membership.lastVisitedAt = new Date();
      await this.dataSource.getRepository(AddaMemberEntity).save(membership);
    }
    return this.detail(adda.id, userId);
  }

  async requestAccess(userId: string, idOrCode: string) {
    const adda = await this.findAdda(idOrCode);
    if (!adda.isPrivate) throw new BadRequestException('This Adda is public');
    await this.dataSource.getRepository(AddaJoinRequestEntity).upsert(
      { addaId: adda.id, userId, status: 'pending' },
      ['addaId', 'userId'],
    );
    await this.progression.notify(adda.ownerId, 'room_request', 'Join request', 'Someone requested access to your Adda', {
      addaId: adda.id,
    });
    return { status: 'pending' };
  }

  async update(userId: string, idOrCode: string, patch: any) {
    const adda = await this.findAdda(idOrCode);
    await this.requireRole(adda.id, userId, 'admin');
    if (patch.name) adda.name = String(patch.name).slice(0, 48);
    if (patch.description !== undefined) adda.description = String(patch.description).slice(0, 400);
    if (patch.logoUrl !== undefined) adda.logoUrl = patch.logoUrl;
    if (patch.posterUrl !== undefined) adda.posterUrl = patch.posterUrl;
    if (patch.country) adda.country = patch.country;
    if (patch.language) adda.language = patch.language;
    if (patch.topics) adda.topics = patch.topics;
    if (patch.category) adda.category = patch.category;
    if (patch.isPrivate !== undefined) adda.isPrivate = Boolean(patch.isPrivate);
    if (patch.capacity) adda.capacity = Math.min(500, Math.max(8, Number(patch.capacity)));
    if (patch.micCapacity) adda.micCapacity = Math.min(15, Math.max(4, Number(patch.micCapacity)));
    if (patch.announcement !== undefined) adda.announcement = String(patch.announcement).slice(0, 280);
    if (patch.password) adda.passwordHash = await bcrypt.hash(String(patch.password), 10);
    if (patch.clearPassword) adda.passwordHash = null;
    await this.dataSource.getRepository(AddaEntity).save(adda);
    return this.detail(adda.id, userId);
  }

  async members(addaUuid: string) {
    const rows = await this.dataSource.getRepository(AddaMemberEntity).find({ where: { addaId: addaUuid } });
    const result = [];
    for (const row of rows) {
      const user = await this.dataSource.getRepository(UserEntity).findOneBy({ id: row.userId });
      if (user) {
        result.push({
          userId: user.id,
          username: user.username,
          photoUrl: user.photoUrl,
          level: user.level,
          vipLevel: user.vipLevel,
          role: row.role,
        });
      }
    }
    return result;
  }

  async setRole(actorId: string, idOrCode: string, targetUserId: string, role: string) {
    const adda = await this.findAdda(idOrCode);
    await this.requireRole(adda.id, actorId, 'owner');
    if (!['admin', 'moderator', 'member'].includes(role)) throw new BadRequestException('Invalid role');
    await this.dataSource.getRepository(AddaMemberEntity).update({ addaId: adda.id, userId: targetUserId }, { role });
    await this.dataSource.getRepository(AddaRoleEntity).update({ addaId: adda.id, userId: targetUserId }, { role });
    return this.members(adda.id);
  }

  async ban(actorId: string, idOrCode: string, targetUserId: string, reason = '') {
    const adda = await this.findAdda(idOrCode);
    await this.requireRole(adda.id, actorId, 'moderator');
    const targetRole = await this.roleOf(adda.id, targetUserId);
    if (ROLE_RANK[targetRole] >= ROLE_RANK[await this.roleOf(adda.id, actorId)]) {
      throw new ForbiddenException('Cannot ban a user with equal or higher role');
    }
    await this.dataSource.getRepository(BannedUserEntity).upsert(
      { addaId: adda.id, userId: targetUserId, bannedBy: actorId, reason },
      ['addaId', 'userId'],
    );
    await this.dataSource.getRepository(AddaMemberEntity).delete({ addaId: adda.id, userId: targetUserId });
    return { banned: true };
  }

  async banned(actorId: string, idOrCode: string) {
    const adda = await this.findAdda(idOrCode);
    await this.requireRole(adda.id, actorId, 'moderator');
    return this.dataSource.getRepository(BannedUserEntity).find({ where: { addaId: adda.id } });
  }

  async messages(idOrCode: string, limit = 50) {
    const adda = await this.findAdda(idOrCode);
    const rows = await this.dataSource.getRepository(RoomMessageEntity).find({
      where: { addaId: adda.id },
      order: { createdAt: 'DESC' },
      take: Math.min(100, limit),
    });
    return rows.reverse();
  }

  async findAdda(idOrCode: string) {
    const repo = this.dataSource.getRepository(AddaEntity);
    const adda =
      (await repo.findOne({ where: { id: idOrCode } }).catch(() => null)) ||
      (await repo.findOne({ where: { addaId: idOrCode.toUpperCase() } })) ||
      (await repo.findOne({ where: { name: ILike(idOrCode) } }));
    if (!adda) throw new NotFoundException('Adda not found');
    return adda;
  }

  async roleOf(addaUuid: string, userId: string) {
    const member = await this.dataSource.getRepository(AddaMemberEntity).findOne({
      where: { addaId: addaUuid, userId },
    });
    return member?.role ?? 'visitor';
  }

  async requireRole(addaUuid: string, userId: string, minimum: string) {
    const role = await this.roleOf(addaUuid, userId);
    if ((ROLE_RANK[role] ?? 0) < (ROLE_RANK[minimum] ?? 99)) {
      throw new ForbiddenException('Insufficient Adda permissions');
    }
    return role;
  }

  async toCard(adda: AddaEntity) {
    const owner = await this.dataSource.getRepository(UserEntity).findOneBy({ id: adda.ownerId });
    const memberCount = await this.dataSource.getRepository(AddaMemberEntity).count({ where: { addaId: adda.id } });
    return {
      id: adda.id,
      addaId: adda.addaId,
      name: adda.name,
      logoUrl: adda.logoUrl,
      posterUrl: adda.posterUrl,
      ownerName: owner?.username ?? 'Host',
      memberCount,
      capacity: adda.capacity,
      topics: adda.topics,
      level: adda.level,
      trending: adda.isTrending,
      featured: adda.isFeatured,
      isPrivate: adda.isPrivate,
      category: adda.category,
      country: adda.country,
      language: adda.language,
      pinned: Boolean(adda.pinnedUntil && adda.pinnedUntil > new Date()),
    };
  }

  async seedDemoAddas() {
    const count = await this.dataSource.getRepository(AddaEntity).count();
    if (count > 0) return;
    const owner = await this.dataSource.getRepository(UserEntity).findOne({ where: {} });
    if (!owner) return;
    const samples = [
      ['Royal Mehfil', 'Music', true, true],
      ['Midnight Adda', 'Social', true, false],
      ['Gold Lounge', 'VIP', false, true],
      ['Poetry Baithak', 'Culture', false, false],
      ['Neon Nights', 'Party', true, false],
      ['Chai & Conversations', 'Social', false, false],
    ] as const;
    for (const [name, category, trending, featured] of samples) {
      const created = await this.create(owner.id, {
        name,
        description: `${name} is a live MEHFIL gathering for music, gifts, and conversation.`,
        category,
        country: 'India',
        language: 'Hindi',
        topics: [category, 'Live', 'Friends'],
        capacity: 80,
      });
      await this.dataSource.getRepository(AddaEntity).update(
        { id: created.id },
        { isTrending: trending, isFeatured: featured, level: featured ? 5 : 3 },
      );
    }
  }
}
