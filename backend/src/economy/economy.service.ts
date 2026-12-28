import { BadRequestException, ForbiddenException, Injectable } from '@nestjs/common';
import { DataSource } from 'typeorm';
import { periodKeys } from '../common/ids';
import {
  AddaEntity,
  ChatEffectEntity,
  EntryEffectEntity,
  GiftEntity,
  GiftTransactionEntity,
  LeaderboardEntity,
  PurchaseEntity,
  RoomMessageEntity,
  ShopProductEntity,
  UserEntity,
  UserInventoryEntity,
} from '../database/entities';
import { AddaService } from '../adda/adda.service';
import { ProgressionService } from '../progression/progression.service';
import { WalletService } from '../wallet/wallet.service';

@Injectable()
export class EconomyService {
  constructor(
    private readonly dataSource: DataSource,
    private readonly wallet: WalletService,
    private readonly addas: AddaService,
    private readonly progression: ProgressionService,
  ) {}

  gifts() {
    return this.dataSource.getRepository(GiftEntity).find({ order: { price: 'ASC' } });
  }

  entryEffects() {
    return this.dataSource.getRepository(EntryEffectEntity).find();
  }

  chatEffects() {
    return this.dataSource.getRepository(ChatEffectEntity).find();
  }

  shop() {
    return this.dataSource.getRepository(ShopProductEntity).find();
  }

  async inventory(userId: string) {
    const items = await this.dataSource.getRepository(UserInventoryEntity).find({ where: { userId } });
    const user = await this.dataSource.getRepository(UserEntity).findOneByOrFail({ id: userId });
    return {
      items,
      equipped: {
        entry: user.equippedEntryEffectId,
        chat: user.equippedChatEffectId,
        username: user.equippedUsernameEffectId,
        bubble: user.equippedBubbleEffectId,
      },
    };
  }

  async purchaseEffect(userId: string, itemType: 'entry_effect' | 'chat_effect', itemId: string, idempotencyKey: string) {
    const catalog =
      itemType === 'entry_effect'
        ? await this.dataSource.getRepository(EntryEffectEntity).findOneBy({ id: itemId })
        : await this.dataSource.getRepository(ChatEffectEntity).findOneBy({ id: itemId });
    if (!catalog) throw new BadRequestException('Unknown effect');
    const owned = await this.dataSource.getRepository(UserInventoryEntity).findOne({
      where: { userId, itemType, itemId },
    });
    if (owned) return this.inventory(userId);
    if (catalog.price > 0) {
      await this.dataSource.transaction(async (manager) => {
        await this.wallet.debit(manager, userId, catalog.price, 'coins', 'effect_purchase', idempotencyKey, itemId);
        await manager.save(UserInventoryEntity, { userId, itemType, itemId, equipped: false });
        await manager.save(PurchaseEntity, {
          userId,
          productId: itemId,
          productKind: itemType,
          price: catalog.price,
          idempotencyKey,
        });
      });
    } else {
      const user = await this.dataSource.getRepository(UserEntity).findOneByOrFail({ id: userId });
      if (user.vipLevel < 1) throw new ForbiddenException('VIP membership required');
      await this.dataSource.getRepository(UserInventoryEntity).save({ userId, itemType, itemId, equipped: false });
    }
    return this.inventory(userId);
  }

  async equip(userId: string, itemType: 'entry_effect' | 'chat_effect', itemId: string | null) {
    const user = await this.dataSource.getRepository(UserEntity).findOneByOrFail({ id: userId });
    if (itemId) {
      const owned = await this.dataSource.getRepository(UserInventoryEntity).findOne({
        where: { userId, itemType, itemId },
      });
      if (!owned) throw new ForbiddenException('Effect is locked');
    }
    if (itemType === 'entry_effect') user.equippedEntryEffectId = itemId;
    else {
      const effect = itemId
        ? await this.dataSource.getRepository(ChatEffectEntity).findOneBy({ id: itemId })
        : null;
      if (!itemId) {
        user.equippedChatEffectId = null;
        user.equippedUsernameEffectId = null;
        user.equippedBubbleEffectId = null;
      } else if (effect?.kind === 'username') user.equippedUsernameEffectId = itemId;
      else if (effect?.kind === 'bubble') user.equippedBubbleEffectId = itemId;
      else user.equippedChatEffectId = itemId;
    }
    await this.dataSource.getRepository(UserEntity).save(user);
    await this.dataSource.getRepository(UserInventoryEntity).update({ userId, itemType }, { equipped: false });
    if (itemId) {
      await this.dataSource.getRepository(UserInventoryEntity).update({ userId, itemType, itemId }, { equipped: true });
    }
    return this.inventory(userId);
  }

  async sendGift(senderId: string, body: { addaId: string; recipientId: string; giftId: string; quantity?: number; idempotencyKey: string }) {
    const adda = await this.addas.findAdda(body.addaId);
    const gift = await this.dataSource.getRepository(GiftEntity).findOneBy({ id: body.giftId });
    if (!gift) throw new BadRequestException('Unknown gift');
    const sender = await this.dataSource.getRepository(UserEntity).findOneByOrFail({ id: senderId });
    if (sender.vipLevel < gift.vipRequired) throw new ForbiddenException('VIP level too low for this gift');
    const quantity = Math.min(99, Math.max(1, body.quantity ?? 1));
    const total = gift.price * quantity;
    const existing = await this.dataSource.getRepository(GiftTransactionEntity).findOne({
      where: { idempotencyKey: body.idempotencyKey },
    });
    if (existing) return existing;
    const tx = await this.dataSource.transaction(async (manager) => {
      await this.wallet.debit(manager, senderId, total, 'coins', 'gift', body.idempotencyKey, gift.id);
      await this.wallet.credit(
        manager,
        body.recipientId,
        Math.floor(total * 0.4),
        'coins',
        'gift_earn',
        `${body.idempotencyKey}:earn`,
        gift.id,
      );
      const saved = await manager.save(GiftTransactionEntity, {
        addaId: adda.id,
        senderId,
        recipientId: body.recipientId,
        giftId: gift.id,
        quantity,
        totalPrice: total,
        idempotencyKey: body.idempotencyKey,
      });
      await this.bumpLeaderboard(manager, adda.id, body.recipientId, total);
      await manager.save(RoomMessageEntity, {
        addaId: adda.id,
        userId: senderId,
        kind: 'gift',
        body: `${sender.username} sent ${gift.name} x${quantity}`,
        metadata: { giftId: gift.id, recipientId: body.recipientId, quantity, animationKey: gift.animationKey },
        clientEventId: body.idempotencyKey,
      });
      return saved;
    });
    await this.progression.grantAchievement(senderId, 'first_gift');
    await this.progression.addXp(senderId, 8);
    await this.progression.notify(body.recipientId, 'gift', 'Gift received', `${sender.username} sent you ${gift.name}`);
    return { transaction: tx, gift, total };
  }

  async purchaseShop(userId: string, addaId: string, productId: string, idempotencyKey: string, extra?: { password?: string }) {
    const adda = await this.addas.findAdda(addaId);
    await this.addas.requireRole(adda.id, userId, 'admin');
    const product = await this.dataSource.getRepository(ShopProductEntity).findOneBy({ id: productId });
    if (!product) throw new BadRequestException('Unknown product');
    const existing = await this.dataSource.getRepository(PurchaseEntity).findOne({ where: { idempotencyKey } });
    if (existing) return this.addas.detail(adda.id, userId);
    await this.dataSource.transaction(async (manager) => {
      await this.wallet.debit(manager, userId, product.price, 'coins', 'adda_shop', idempotencyKey, productId);
      await manager.save(PurchaseEntity, {
        userId,
        addaId: adda.id,
        productId,
        productKind: 'adda_shop',
        price: product.price,
        idempotencyKey,
      });
      if (productId === 'upgrade_adda') {
        await manager.update(AddaEntity, { id: adda.id }, { level: adda.level + 1, capacity: Math.min(500, adda.capacity + 20) });
      }
      if (productId === 'adda_lock' && extra?.password) {
        await this.addas.update(userId, adda.id, { password: extra.password, isPrivate: true });
      }
      if (productId === 'unique_adda_id') {
        await manager.update(AddaEntity, { id: adda.id }, { addaId: `VIP${adda.addaId.slice(-4)}` });
      }
      if (productId === 'pin_top') {
        await manager.update(AddaEntity, { id: adda.id }, { pinnedUntil: new Date(Date.now() + 86400000), isFeatured: true });
      }
      if (productId === 'upgrade_logo' || productId === 'customize_adda') {
        await manager.update(AddaEntity, { id: adda.id }, { level: Math.max(adda.level, 2) });
      }
    });
    return this.addas.detail(adda.id, userId);
  }

  async leaderboard(addaId: string, period: 'daily' | 'weekly' | 'monthly', currentUserId: string) {
    const adda = await this.addas.findAdda(addaId);
    const keys = periodKeys();
    const periodKey = keys[period];
    const rows = await this.dataSource.getRepository(LeaderboardEntity).find({
      where: { addaId: adda.id, period, periodKey },
      order: { giftEarnings: 'DESC' },
      take: 50,
    });
    const items = [];
    let rank = 1;
    for (const row of rows) {
      const user = await this.dataSource.getRepository(UserEntity).findOneBy({ id: row.userId });
      const role = await this.addas.roleOf(adda.id, row.userId);
      items.push({
        rank,
        userId: row.userId,
        username: user?.username ?? 'Guest',
        photoUrl: user?.photoUrl,
        role,
        giftEarnings: Number(row.giftEarnings),
        level: user?.level ?? 1,
        badge: user && user.vipLevel > 0 ? `VIP ${user.vipLevel}` : rank <= 3 ? 'Top Host' : null,
        highlight: row.userId === currentUserId,
      });
      rank += 1;
    }
    return { period, periodKey, items, topThree: items.slice(0, 3) };
  }

  private async bumpLeaderboard(manager: any, addaId: string, userId: string, amount: number) {
    const keys = periodKeys();
    for (const period of ['daily', 'weekly', 'monthly'] as const) {
      await manager.query(
        `INSERT INTO leaderboards (adda_id, user_id, period, period_key, gift_earnings)
         VALUES ($1, $2, $3, $4, $5)
         ON CONFLICT (adda_id, user_id, period, period_key)
         DO UPDATE SET gift_earnings = leaderboards.gift_earnings + EXCLUDED.gift_earnings`,
        [addaId, userId, period, keys[period], amount],
      );
    }
  }
}
