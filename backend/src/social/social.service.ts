import { BadRequestException, Injectable, NotFoundException } from '@nestjs/common';
import { DataSource } from 'typeorm';
import {
  AddaEntity,
  FriendEntity,
  FriendRequestEntity,
  NotificationEntity,
  ReportEntity,
  RoomInvitationEntity,
  UserEntity,
} from '../database/entities';
import { ProgressionService } from '../progression/progression.service';
import { AddaService } from '../adda/adda.service';

@Injectable()
export class SocialService {
  constructor(
    private readonly dataSource: DataSource,
    private readonly progression: ProgressionService,
    private readonly addas: AddaService,
  ) {}

  async friends(userId: string) {
    const rows = await this.dataSource.getRepository(FriendEntity).find({ where: { userId } });
    const result = [];
    for (const row of rows) {
      const user = await this.dataSource.getRepository(UserEntity).findOneBy({ id: row.friendId });
      if (user) {
        result.push({
          id: user.id,
          username: user.username,
          photoUrl: user.photoUrl,
          mehfilId: user.mehfilId,
          level: user.level,
          online: false,
        });
      }
    }
    return result;
  }

  async requests(userId: string) {
    const incoming = await this.dataSource.getRepository(FriendRequestEntity).find({
      where: { toUserId: userId, status: 'pending' },
    });
    const outgoing = await this.dataSource.getRepository(FriendRequestEntity).find({
      where: { fromUserId: userId, status: 'pending' },
    });
    return {
      incoming: await this.hydrateRequests(incoming, 'fromUserId'),
      outgoing: await this.hydrateRequests(outgoing, 'toUserId'),
    };
  }

  async sendRequest(userId: string, targetId: string) {
    if (userId === targetId) throw new BadRequestException('You cannot add yourself');
    const target = await this.dataSource.getRepository(UserEntity).findOneBy({ id: targetId });
    if (!target) throw new NotFoundException('User not found');
    const existing = await this.dataSource.getRepository(FriendEntity).findOne({
      where: { userId, friendId: targetId },
    });
    if (existing) throw new BadRequestException('Already friends');
    const request = await this.dataSource.getRepository(FriendRequestEntity).save({
      fromUserId: userId,
      toUserId: targetId,
      status: 'pending',
    });
    await this.progression.notify(targetId, 'friend_request', 'Friend request', 'Someone wants to join your MEHFIL circle', {
      requestId: request.id,
    });
    return request;
  }

  async respond(userId: string, requestId: string, accept: boolean) {
    const request = await this.dataSource.getRepository(FriendRequestEntity).findOneBy({ id: requestId });
    if (!request || request.toUserId !== userId) throw new NotFoundException('Request not found');
    request.status = accept ? 'accepted' : 'rejected';
    await this.dataSource.getRepository(FriendRequestEntity).save(request);
    if (accept) {
      await this.dataSource.getRepository(FriendEntity).save([
        { userId: request.fromUserId, friendId: request.toUserId },
        { userId: request.toUserId, friendId: request.fromUserId },
      ]);
      await this.progression.grantAchievement(userId, 'first_friend');
      await this.progression.grantAchievement(request.fromUserId, 'first_friend');
    }
    return this.requests(userId);
  }

  async removeFriend(userId: string, friendId: string) {
    await this.dataSource.getRepository(FriendEntity).delete({ userId, friendId });
    await this.dataSource.getRepository(FriendEntity).delete({ userId: friendId, friendId: userId });
    return this.friends(userId);
  }

  async block(userId: string, targetId: string) {
    await this.removeFriend(userId, targetId);
    await this.dataSource.query(
      `INSERT INTO blocked_users (user_id, blocked_user_id) VALUES ($1, $2) ON CONFLICT DO NOTHING`,
      [userId, targetId],
    );
    return { blocked: true };
  }

  async invite(userId: string, addaId: string, targetId: string) {
    const adda = await this.addas.findAdda(addaId);
    const invite = await this.dataSource.getRepository(RoomInvitationEntity).save({
      addaId: adda.id,
      fromUserId: userId,
      toUserId: targetId,
      status: 'pending',
    });
    await this.progression.notify(targetId, 'room_invitation', 'Adda invitation', `You were invited to ${adda.name}`, {
      addaId: adda.id,
      invitationId: invite.id,
    });
    return invite;
  }

  async inbox(userId: string) {
    const friendRequests = await this.requests(userId);
    const invitations = await this.dataSource.getRepository(RoomInvitationEntity).find({
      where: { toUserId: userId },
      order: { createdAt: 'DESC' },
    });
    const hydratedInvites = [];
    for (const invite of invitations) {
      const adda = await this.dataSource.getRepository(AddaEntity).findOneBy({ id: invite.addaId });
      const from = await this.dataSource.getRepository(UserEntity).findOneBy({ id: invite.fromUserId });
      hydratedInvites.push({
        ...invite,
        addaName: adda?.name,
        addaCode: adda?.addaId,
        fromUsername: from?.username,
      });
    }
    const notifications = await this.dataSource.getRepository(NotificationEntity).find({
      where: { userId },
      order: { createdAt: 'DESC' },
      take: 40,
    });
    const reports = await this.dataSource.getRepository(ReportEntity).find({
      where: { reporterId: userId },
      order: { createdAt: 'DESC' },
    });
    return { friendRequests, invitations: hydratedInvites, notifications, reports };
  }

  async report(userId: string, body: { targetType: string; targetId: string; reason: string; details?: string }) {
    return this.dataSource.getRepository(ReportEntity).save({
      reporterId: userId,
      targetType: body.targetType,
      targetId: body.targetId,
      reason: body.reason,
      details: body.details ?? '',
    });
  }

  async respondInvite(userId: string, invitationId: string, accept: boolean) {
    const invite = await this.dataSource.getRepository(RoomInvitationEntity).findOneBy({ id: invitationId });
    if (!invite || invite.toUserId !== userId) throw new NotFoundException('Invitation not found');
    invite.status = accept ? 'accepted' : 'rejected';
    await this.dataSource.getRepository(RoomInvitationEntity).save(invite);
    return invite;
  }

  private async hydrateRequests(rows: FriendRequestEntity[], key: 'fromUserId' | 'toUserId') {
    const result = [];
    for (const row of rows) {
      const user = await this.dataSource.getRepository(UserEntity).findOneBy({ id: row[key] });
      result.push({
        id: row.id,
        status: row.status,
        user: user
          ? { id: user.id, username: user.username, photoUrl: user.photoUrl, mehfilId: user.mehfilId }
          : null,
      });
    }
    return result;
  }
}
