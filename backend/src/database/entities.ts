import {
  Column,
  CreateDateColumn,
  Entity,
  PrimaryColumn,
  PrimaryGeneratedColumn,
  UpdateDateColumn,
} from 'typeorm';

@Entity('users')
export class UserEntity {
  @PrimaryGeneratedColumn('uuid') id: string;
  @Column({ name: 'mehfil_id', unique: true }) mehfilId: string;
  @Column({ name: 'google_uid', unique: true }) googleUid: string;
  @Column() email: string;
  @Column({ name: 'display_name' }) displayName: string;
  @Column({ name: 'photo_url', type: 'text', nullable: true }) photoUrl: string | null;
  @Column({ unique: true }) username: string;
  @Column({ default: 'India' }) country: string;
  @Column({ default: '' }) bio: string;
  @Column({ default: 1 }) level: number;
  @Column({ default: 0 }) xp: number;
  @Column({ name: 'vip_level', default: 0 }) vipLevel: number;
  @Column({ name: 'equipped_entry_effect_id', nullable: true }) equippedEntryEffectId: string | null;
  @Column({ name: 'equipped_chat_effect_id', nullable: true }) equippedChatEffectId: string | null;
  @Column({ name: 'equipped_username_effect_id', nullable: true }) equippedUsernameEffectId: string | null;
  @Column({ name: 'equipped_bubble_effect_id', nullable: true }) equippedBubbleEffectId: string | null;
  @Column({ name: 'fcm_token', type: 'text', nullable: true }) fcmToken: string | null;
  @Column({ name: 'notification_prefs', type: 'jsonb' }) notificationPrefs: Record<string, boolean>;
  @Column({ name: 'last_login_at', type: 'timestamptz', nullable: true }) lastLoginAt: Date | null;
  @CreateDateColumn({ name: 'created_at' }) createdAt: Date;
  @UpdateDateColumn({ name: 'updated_at' }) updatedAt: Date;
}

@Entity('wallets')
export class WalletEntity {
  @PrimaryColumn({ name: 'user_id' }) userId: string;
  @Column({ type: 'bigint', default: 0 }) coins: string;
  @Column({ type: 'bigint', default: 0 }) diamonds: string;
  @UpdateDateColumn({ name: 'updated_at' }) updatedAt: Date;
}

@Entity('wallet_transactions')
export class WalletTransactionEntity {
  @PrimaryGeneratedColumn('uuid') id: string;
  @Column({ name: 'user_id' }) userId: string;
  @Column({ type: 'bigint' }) amount: string;
  @Column() currency: string;
  @Column() direction: string;
  @Column() reason: string;
  @Column({ name: 'reference_id', nullable: true }) referenceId: string | null;
  @Column({ name: 'idempotency_key', unique: true }) idempotencyKey: string;
  @Column({ name: 'balance_after', type: 'bigint' }) balanceAfter: string;
  @CreateDateColumn({ name: 'created_at' }) createdAt: Date;
}

@Entity('addas')
export class AddaEntity {
  @PrimaryGeneratedColumn('uuid') id: string;
  @Column({ name: 'adda_id', unique: true }) addaId: string;
  @Column() name: string;
  @Column({ name: 'logo_url', type: 'text', nullable: true }) logoUrl: string | null;
  @Column({ name: 'poster_url', type: 'text', nullable: true }) posterUrl: string | null;
  @Column({ default: '' }) description: string;
  @Column() country: string;
  @Column() language: string;
  @Column({ type: 'text', array: true, default: '{}' }) topics: string[];
  @Column() category: string;
  @Column({ name: 'is_private', default: false }) isPrivate: boolean;
  @Column({ name: 'password_hash', type: 'text', nullable: true }) passwordHash: string | null;
  @Column({ default: 50 }) capacity: number;
  @Column({ name: 'mic_capacity', default: 15 }) micCapacity: number;
  @Column({ name: 'unlocked_mic_slots', default: 5 }) unlockedMicSlots: number;
  @Column({ default: 1 }) level: number;
  @Column({ name: 'is_featured', default: false }) isFeatured: boolean;
  @Column({ name: 'is_trending', default: false }) isTrending: boolean;
  @Column({ name: 'pinned_until', type: 'timestamptz', nullable: true }) pinnedUntil: Date | null;
  @Column({ name: 'owner_id' }) ownerId: string;
  @Column({ default: '' }) announcement: string;
  @CreateDateColumn({ name: 'created_at' }) createdAt: Date;
  @UpdateDateColumn({ name: 'updated_at' }) updatedAt: Date;
}

@Entity('adda_members')
export class AddaMemberEntity {
  @PrimaryGeneratedColumn('uuid') id: string;
  @Column({ name: 'adda_id' }) addaId: string;
  @Column({ name: 'user_id' }) userId: string;
  @Column({ default: 'member' }) role: string;
  @CreateDateColumn({ name: 'joined_at' }) joinedAt: Date;
  @Column({ name: 'last_visited_at', type: 'timestamptz' }) lastVisitedAt: Date;
}

@Entity('adda_roles')
export class AddaRoleEntity {
  @PrimaryGeneratedColumn('uuid') id: string;
  @Column({ name: 'adda_id' }) addaId: string;
  @Column({ name: 'user_id' }) userId: string;
  @Column() role: string;
}

@Entity('adda_settings')
export class AddaSettingsEntity {
  @PrimaryColumn({ name: 'adda_id' }) addaId: string;
  @Column({ name: 'allow_guest_chat', default: true }) allowGuestChat: boolean;
  @Column({ name: 'allow_gift_effects', default: true }) allowGiftEffects: boolean;
  @Column({ name: 'require_approval', default: false }) requireApproval: boolean;
}

@Entity('adda_join_requests')
export class AddaJoinRequestEntity {
  @PrimaryGeneratedColumn('uuid') id: string;
  @Column({ name: 'adda_id' }) addaId: string;
  @Column({ name: 'user_id' }) userId: string;
  @Column({ default: 'pending' }) status: string;
  @CreateDateColumn({ name: 'created_at' }) createdAt: Date;
}

@Entity('room_messages')
export class RoomMessageEntity {
  @PrimaryGeneratedColumn('uuid') id: string;
  @Column({ name: 'adda_id' }) addaId: string;
  @Column({ name: 'user_id', nullable: true }) userId: string | null;
  @Column({ default: 'text' }) kind: string;
  @Column() body: string;
  @Column({ type: 'uuid', array: true, default: '{}' }) mentions: string[];
  @Column({ type: 'jsonb', default: {} }) metadata: Record<string, unknown>;
  @Column({ name: 'client_event_id', nullable: true }) clientEventId: string | null;
  @CreateDateColumn({ name: 'created_at' }) createdAt: Date;
}

@Entity('friends')
export class FriendEntity {
  @PrimaryGeneratedColumn('uuid') id: string;
  @Column({ name: 'user_id' }) userId: string;
  @Column({ name: 'friend_id' }) friendId: string;
  @CreateDateColumn({ name: 'created_at' }) createdAt: Date;
}

@Entity('friend_requests')
export class FriendRequestEntity {
  @PrimaryGeneratedColumn('uuid') id: string;
  @Column({ name: 'from_user_id' }) fromUserId: string;
  @Column({ name: 'to_user_id' }) toUserId: string;
  @Column({ default: 'pending' }) status: string;
  @CreateDateColumn({ name: 'created_at' }) createdAt: Date;
  @UpdateDateColumn({ name: 'updated_at' }) updatedAt: Date;
}

@Entity('blocked_users')
export class BlockedUserEntity {
  @PrimaryGeneratedColumn('uuid') id: string;
  @Column({ name: 'user_id' }) userId: string;
  @Column({ name: 'blocked_user_id' }) blockedUserId: string;
}

@Entity('gifts')
export class GiftEntity {
  @PrimaryColumn() id: string;
  @Column() name: string;
  @Column({ name: 'image_key' }) imageKey: string;
  @Column({ name: 'animation_key' }) animationKey: string;
  @Column() price: number;
  @Column() category: string;
  @Column() rarity: string;
  @Column({ name: 'vip_required', default: 0 }) vipRequired: number;
}

@Entity('gift_transactions')
export class GiftTransactionEntity {
  @PrimaryGeneratedColumn('uuid') id: string;
  @Column({ name: 'adda_id' }) addaId: string;
  @Column({ name: 'sender_id' }) senderId: string;
  @Column({ name: 'recipient_id' }) recipientId: string;
  @Column({ name: 'gift_id' }) giftId: string;
  @Column({ default: 1 }) quantity: number;
  @Column({ name: 'total_price' }) totalPrice: number;
  @Column({ name: 'idempotency_key', unique: true }) idempotencyKey: string;
  @CreateDateColumn({ name: 'created_at' }) createdAt: Date;
}

@Entity('entry_effects')
export class EntryEffectEntity {
  @PrimaryColumn() id: string;
  @Column() name: string;
  @Column() category: string;
  @Column() rarity: string;
  @Column({ name: 'unlock_requirement' }) unlockRequirement: string;
  @Column({ default: 0 }) price: number;
  @Column({ name: 'animation_key' }) animationKey: string;
  @Column({ name: 'preview_key' }) previewKey: string;
}

@Entity('chat_effects')
export class ChatEffectEntity {
  @PrimaryColumn() id: string;
  @Column() name: string;
  @Column() kind: string;
  @Column() rarity: string;
  @Column({ name: 'unlock_requirement' }) unlockRequirement: string;
  @Column({ default: 0 }) price: number;
  @Column({ name: 'preview_key' }) previewKey: string;
}

@Entity('user_inventory')
export class UserInventoryEntity {
  @PrimaryGeneratedColumn('uuid') id: string;
  @Column({ name: 'user_id' }) userId: string;
  @Column({ name: 'item_type' }) itemType: string;
  @Column({ name: 'item_id' }) itemId: string;
  @Column({ default: false }) equipped: boolean;
  @CreateDateColumn({ name: 'acquired_at' }) acquiredAt: Date;
}

@Entity('shop_products')
export class ShopProductEntity {
  @PrimaryColumn() id: string;
  @Column() name: string;
  @Column() description: string;
  @Column() price: number;
  @Column() category: string;
  @Column({ name: 'image_key' }) imageKey: string;
}

@Entity('purchases')
export class PurchaseEntity {
  @PrimaryGeneratedColumn('uuid') id: string;
  @Column({ name: 'user_id' }) userId: string;
  @Column({ name: 'adda_id', nullable: true }) addaId: string | null;
  @Column({ name: 'product_id' }) productId: string;
  @Column({ name: 'product_kind' }) productKind: string;
  @Column() price: number;
  @Column({ name: 'idempotency_key', unique: true }) idempotencyKey: string;
  @Column({ default: 'completed' }) status: string;
  @CreateDateColumn({ name: 'created_at' }) createdAt: Date;
}

@Entity('notifications')
export class NotificationEntity {
  @PrimaryGeneratedColumn('uuid') id: string;
  @Column({ name: 'user_id' }) userId: string;
  @Column() type: string;
  @Column() title: string;
  @Column() body: string;
  @Column({ type: 'jsonb', default: {} }) payload: Record<string, unknown>;
  @Column({ default: false }) read: boolean;
  @CreateDateColumn({ name: 'created_at' }) createdAt: Date;
}

@Entity('reports')
export class ReportEntity {
  @PrimaryGeneratedColumn('uuid') id: string;
  @Column({ name: 'reporter_id' }) reporterId: string;
  @Column({ name: 'target_type' }) targetType: string;
  @Column({ name: 'target_id' }) targetId: string;
  @Column() reason: string;
  @Column({ default: '' }) details: string;
  @Column({ default: 'open' }) status: string;
  @CreateDateColumn({ name: 'created_at' }) createdAt: Date;
}

@Entity('banned_users')
export class BannedUserEntity {
  @PrimaryGeneratedColumn('uuid') id: string;
  @Column({ name: 'adda_id' }) addaId: string;
  @Column({ name: 'user_id' }) userId: string;
  @Column({ name: 'banned_by' }) bannedBy: string;
  @Column({ default: '' }) reason: string;
  @CreateDateColumn({ name: 'created_at' }) createdAt: Date;
}

@Entity('leaderboards')
export class LeaderboardEntity {
  @PrimaryGeneratedColumn('uuid') id: string;
  @Column({ name: 'adda_id' }) addaId: string;
  @Column({ name: 'user_id' }) userId: string;
  @Column() period: string;
  @Column({ name: 'period_key' }) periodKey: string;
  @Column({ name: 'gift_earnings', type: 'bigint', default: 0 }) giftEarnings: string;
}

@Entity('room_invitations')
export class RoomInvitationEntity {
  @PrimaryGeneratedColumn('uuid') id: string;
  @Column({ name: 'adda_id' }) addaId: string;
  @Column({ name: 'from_user_id' }) fromUserId: string;
  @Column({ name: 'to_user_id' }) toUserId: string;
  @Column({ default: 'pending' }) status: string;
  @CreateDateColumn({ name: 'created_at' }) createdAt: Date;
}

@Entity('vip_memberships')
export class VipMembershipEntity {
  @PrimaryColumn() level: number;
  @Column() name: string;
  @Column({ name: 'price_diamonds' }) priceDiamonds: number;
  @Column({ type: 'jsonb' }) benefits: Record<string, unknown>;
}

@Entity('user_vip')
export class UserVipEntity {
  @PrimaryColumn({ name: 'user_id' }) userId: string;
  @Column() level: number;
  @Column({ name: 'expires_at', type: 'timestamptz' }) expiresAt: Date;
}

@Entity('achievements')
export class AchievementEntity {
  @PrimaryColumn() id: string;
  @Column() name: string;
  @Column() description: string;
  @Column({ name: 'xp_reward' }) xpReward: number;
  @Column({ name: 'coin_reward' }) coinReward: number;
}

@Entity('user_achievements')
export class UserAchievementEntity {
  @PrimaryColumn({ name: 'user_id' }) userId: string;
  @PrimaryColumn({ name: 'achievement_id' }) achievementId: string;
  @CreateDateColumn({ name: 'unlocked_at' }) unlockedAt: Date;
}

@Entity('daily_rewards')
export class DailyRewardEntity {
  @PrimaryColumn({ name: 'day_index' }) dayIndex: number;
  @Column() coins: number;
  @Column() xp: number;
}

@Entity('reward_claims')
export class RewardClaimEntity {
  @PrimaryGeneratedColumn('uuid') id: string;
  @Column({ name: 'user_id' }) userId: string;
  @Column({ name: 'reward_type' }) rewardType: string;
  @Column({ name: 'reward_key' }) rewardKey: string;
  @Column({ default: 0 }) coins: number;
  @Column({ default: 0 }) xp: number;
}

@Entity('reward_history')
export class RewardHistoryEntity {
  @PrimaryGeneratedColumn('uuid') id: string;
  @Column({ name: 'user_id' }) userId: string;
  @Column() title: string;
  @Column({ default: 0 }) coins: number;
  @Column({ default: 0 }) xp: number;
  @CreateDateColumn({ name: 'created_at' }) createdAt: Date;
}

@Entity('user_levels')
export class UserLevelEntity {
  @PrimaryColumn() level: number;
  @Column({ name: 'xp_required' }) xpRequired: number;
  @Column() title: string;
}

@Entity('google_accounts')
export class GoogleAccountEntity {
  @PrimaryGeneratedColumn('uuid') id: string;
  @Column({ name: 'user_id', unique: true }) userId: string;
  @Column({ name: 'google_uid', unique: true }) googleUid: string;
  @Column() email: string;
  @Column({ name: 'display_name', nullable: true }) displayName: string | null;
  @Column({ name: 'photo_url', type: 'text', nullable: true }) photoUrl: string | null;
}

@Entity('user_profiles')
export class UserProfileEntity {
  @PrimaryColumn({ name: 'user_id' }) userId: string;
  @Column() username: string;
  @Column({ name: 'photo_url', type: 'text', nullable: true }) photoUrl: string | null;
  @Column() country: string;
  @Column({ default: '' }) bio: string;
}

@Entity('processed_events')
export class ProcessedEventEntity {
  @PrimaryColumn({ name: 'event_id' }) eventId: string;
  @CreateDateColumn({ name: 'created_at' }) createdAt: Date;
}

export const ALL_ENTITIES = [
  UserEntity, WalletEntity, WalletTransactionEntity, AddaEntity, AddaMemberEntity,
  AddaRoleEntity, AddaSettingsEntity, AddaJoinRequestEntity, RoomMessageEntity,
  FriendEntity, FriendRequestEntity, BlockedUserEntity, GiftEntity, GiftTransactionEntity,
  EntryEffectEntity, ChatEffectEntity, UserInventoryEntity, ShopProductEntity, PurchaseEntity,
  NotificationEntity, ReportEntity, BannedUserEntity, LeaderboardEntity, RoomInvitationEntity,
  VipMembershipEntity, UserVipEntity, AchievementEntity, UserAchievementEntity, DailyRewardEntity,
  RewardClaimEntity, RewardHistoryEntity, UserLevelEntity, GoogleAccountEntity, UserProfileEntity,
  ProcessedEventEntity,
];
