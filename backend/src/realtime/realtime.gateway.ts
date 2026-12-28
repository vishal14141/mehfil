import {
  ConnectedSocket,
  MessageBody,
  OnGatewayConnection,
  OnGatewayDisconnect,
  SubscribeMessage,
  WebSocketGateway,
  WebSocketServer,
} from '@nestjs/websockets';
import { JwtService } from '@nestjs/jwt';
import { Server, Socket } from 'socket.io';
import { DataSource } from 'typeorm';
import { AddaEntity, ProcessedEventEntity, RoomMessageEntity, UserEntity } from '../database/entities';
import { AddaService } from '../adda/adda.service';
import { EconomyService } from '../economy/economy.service';
import {
  createSlots,
  expireHeldSeat,
  isStaff,
  markAway,
  markOnline,
  MIC_HOLD_MS,
  promoteQueue,
  publicRoom,
  releaseUser,
  resizeSlots,
  restoreMic,
  RoomRuntime,
  seatUser,
  setSlotMute,
} from './room-state';

@WebSocketGateway({ cors: { origin: '*' } })
export class RealtimeGateway implements OnGatewayConnection, OnGatewayDisconnect {
  @WebSocketServer() server: Server;
  private rooms = new Map<string, RoomRuntime>();
  private sockets = new Map<string, { userId: string; addaId?: string }>();
  private holdTimers = new Map<string, NodeJS.Timeout>();

  constructor(
    private readonly jwt: JwtService,
    private readonly dataSource: DataSource,
    private readonly addas: AddaService,
    private readonly economy: EconomyService,
  ) {}

  async handleConnection(client: Socket) {
    try {
      const token = (client.handshake.auth?.token || client.handshake.query?.token) as string;
      const payload = await this.jwt.verifyAsync(token);
      const user = await this.dataSource.getRepository(UserEntity).findOneBy({ id: payload.sub });
      if (!user) throw new Error('unknown user');
      client.data.user = user;
      this.sockets.set(client.id, { userId: user.id });
      client.emit('user_connected', { userId: user.id, mehfilId: user.mehfilId, username: user.username });
    } catch {
      client.emit('error_event', { message: 'Authentication failed' });
      client.disconnect();
    }
  }

  handleDisconnect(client: Socket) {
    const meta = this.sockets.get(client.id);
    if (meta?.addaId) this.softAway(client, meta.addaId);
    this.sockets.delete(client.id);
  }

  @SubscribeMessage('join_adda')
  async onJoin(
    @ConnectedSocket() client: Socket,
    @MessageBody() body: { addaId: string; password?: string; eventId?: string },
  ) {
    const user: UserEntity = client.data.user;
    if (!user) return;
    if (!(await this.once(body?.eventId))) return;
    try {
      const adda = await this.addas.findAdda(body.addaId);
      await this.addas.join(user.id, adda.id, body.password);
      const role = await this.addas.roleOf(adda.id, user.id);
      const room = this.ensureRoom(adda.id, adda.unlockedMicSlots, adda.micCapacity);
      if (room.slots.length !== Math.min(15, Math.max(4, adda.micCapacity || 15))) {
        resizeSlots(room, adda.unlockedMicSlots, adda.micCapacity);
      }
      this.clearHold(adda.id, user.id);
      markOnline(room, user.id, {
        socketId: client.id,
        username: user.username,
        photoUrl: user.photoUrl,
        role,
      });
      client.join(adda.id);
      const meta = this.sockets.get(client.id);
      if (meta) meta.addaId = adda.id;
      const restored = restoreMic(room, user);
      if (restored === 'queued') {
        this.server.to(adda.id).emit('mic_request', { requests: room.requests, userId: user.id, username: user.username });
      }
      const payload = publicRoom(room);
      this.server.to(adda.id).emit('member_joined', { ...payload, user: this.publicMember(user, role) });
      if (user.equippedEntryEffectId) {
        this.server.to(adda.id).emit('play_entry_effect', {
          userId: user.id,
          username: user.username,
          effectId: user.equippedEntryEffectId,
        });
      }
      const history = await this.addas.messages(adda.id);
      client.emit('room_snapshot', {
        ...payload,
        role,
        messages: history,
        announcement: adda.announcement,
        unlockedMicSlots: adda.unlockedMicSlots,
      });
      this.broadcast(adda.id, room);
    } catch (error) {
      this.fail(client, error);
    }
  }

  @SubscribeMessage('leave_adda')
  onLeave(@ConnectedSocket() client: Socket, @MessageBody() body: { addaId: string }) {
    this.hardLeave(client, body?.addaId);
  }

  @SubscribeMessage('room_away')
  onAway(@ConnectedSocket() client: Socket, @MessageBody() body: { addaId: string }) {
    this.softAway(client, body?.addaId);
  }

  @SubscribeMessage('send_message')
  async onMessage(
    @ConnectedSocket() client: Socket,
    @MessageBody() body: { addaId: string; text: string; mentions?: string[]; eventId: string },
  ) {
    const user: UserEntity = client.data.user;
    if (!user || !(await this.once(body?.eventId))) return;
    try {
      const text = String(body.text || '').trim().slice(0, 500);
      if (!text) return;
      const adda = await this.addas.findAdda(body.addaId);
      this.requirePresent(adda.id, user.id);
      const saved = await this.dataSource.getRepository(RoomMessageEntity).save({
        addaId: adda.id,
        userId: user.id,
        kind: 'text',
        body: text,
        mentions: body.mentions ?? [],
        metadata: {
          username: user.username,
          vipLevel: user.vipLevel,
          usernameEffect: user.equippedUsernameEffectId,
          bubbleEffect: user.equippedBubbleEffectId,
          chatEffect: user.equippedChatEffectId,
        },
        clientEventId: body.eventId,
      });
      this.server.to(adda.id).emit('receive_message', saved);
    } catch (error) {
      this.fail(client, error);
    }
  }

  @SubscribeMessage('send_gift')
  async onGift(
    @ConnectedSocket() client: Socket,
    @MessageBody() body: { addaId: string; recipientId: string; giftId: string; quantity?: number; eventId: string },
  ) {
    const user: UserEntity = client.data.user;
    if (!user) return;
    try {
      const result = await this.economy.sendGift(user.id, {
        addaId: body.addaId,
        recipientId: body.recipientId,
        giftId: body.giftId,
        quantity: body.quantity,
        idempotencyKey: body.eventId,
      });
      const gift = 'gift' in result ? result.gift : null;
      const adda = await this.addas.findAdda(body.addaId);
      const recipient = await this.dataSource.getRepository(UserEntity).findOneBy({ id: body.recipientId });
      this.server.to(adda.id).emit('receive_gift', {
        gift,
        transaction: 'transaction' in result ? result.transaction : result,
        sender: this.publicMember(user),
        recipient: recipient ? this.publicMember(recipient) : { id: body.recipientId, username: 'Guest' },
      });
      this.server.to(adda.id).emit('receive_message', {
        id: body.eventId,
        kind: 'gift',
        body: `${user.username} sent ${gift?.name || 'a gift'}`,
        userId: user.id,
        metadata: { username: user.username, gift: gift?.name },
      });
    } catch (error) {
      this.fail(client, error);
    }
  }

  @SubscribeMessage('mic_request')
  async onMicRequest(@ConnectedSocket() client: Socket, @MessageBody() body: { addaId: string }) {
    const user: UserEntity = client.data.user;
    if (!user) return;
    try {
      const adda = await this.addas.findAdda(body.addaId);
      const room = this.ensureRoom(adda.id, adda.unlockedMicSlots, adda.micCapacity);
      this.requirePresent(adda.id, user.id);
      const role = room.members.get(user.id)?.role ?? (await this.addas.roleOf(adda.id, user.id));
      if (room.slots.some((slot) => slot.userId === user.id)) {
        this.broadcast(adda.id, room);
        return;
      }
      if (isStaff(role)) {
        const slot = seatUser(room, user);
        if (!slot) {
          if (!room.requests.find((request) => request.userId === user.id)) {
            room.requests.push({ userId: user.id, username: user.username });
          }
          const member = room.members.get(user.id);
          if (member) member.micGranted = true;
          this.server.to(adda.id).emit('mic_request', { requests: room.requests, userId: user.id, username: user.username });
          this.broadcast(adda.id, room);
          return;
        }
        this.server.to(adda.id).emit('mic_accepted', { ...publicRoom(room), userId: user.id, slots: room.slots });
        this.broadcast(adda.id, room);
        return;
      }
      if (!room.requests.find((request) => request.userId === user.id)) {
        room.requests.push({ userId: user.id, username: user.username });
      }
      this.server.to(adda.id).emit('mic_request', { requests: room.requests, userId: user.id, username: user.username });
      this.broadcast(adda.id, room);
    } catch (error) {
      this.fail(client, error);
    }
  }

  @SubscribeMessage('mic_leave')
  async onMicLeave(@ConnectedSocket() client: Socket, @MessageBody() body: { addaId: string }) {
    const user: UserEntity = client.data.user;
    if (!user) return;
    try {
      const adda = await this.addas.findAdda(body.addaId);
      const room = this.rooms.get(adda.id);
      if (!room) return;
      releaseUser(room, user.id);
      this.promote(adda.id, room);
      this.broadcast(adda.id, room);
    } catch (error) {
      this.fail(client, error);
    }
  }

  @SubscribeMessage('mic_accepted')
  async onMicAccepted(
    @ConnectedSocket() client: Socket,
    @MessageBody() body: { addaId: string; userId: string; slot?: number },
  ) {
    const actor: UserEntity = client.data.user;
    if (!actor) return;
    try {
      const adda = await this.addas.findAdda(body.addaId);
      await this.addas.requireRole(adda.id, actor.id, 'moderator');
      const room = this.ensureRoom(adda.id, adda.unlockedMicSlots, adda.micCapacity);
      const target = await this.dataSource.getRepository(UserEntity).findOneBy({ id: body.userId });
      if (!target) {
        this.fail(client, new Error('That member is not in the Adda'));
        return;
      }
      const slot = seatUser(room, target, body.slot);
      if (!slot) {
        this.fail(client, new Error('No free microphone seat'));
        return;
      }
      this.server.to(adda.id).emit('mic_accepted', { ...publicRoom(room), userId: body.userId, slots: room.slots });
      this.broadcast(adda.id, room);
    } catch (error) {
      this.fail(client, error);
    }
  }

  @SubscribeMessage('mic_rejected')
  async onMicRejected(@ConnectedSocket() client: Socket, @MessageBody() body: { addaId: string; userId: string }) {
    const actor: UserEntity = client.data.user;
    if (!actor) return;
    try {
      const adda = await this.addas.findAdda(body.addaId);
      await this.addas.requireRole(adda.id, actor.id, 'moderator');
      const room = this.ensureRoom(adda.id, adda.unlockedMicSlots, adda.micCapacity);
      room.requests = room.requests.filter((request) => request.userId !== body.userId);
      this.server.to(adda.id).emit('mic_rejected', { userId: body.userId, requests: room.requests });
      this.broadcast(adda.id, room);
    } catch (error) {
      this.fail(client, error);
    }
  }

  @SubscribeMessage('mic_muted')
  onMute(@ConnectedSocket() client: Socket, @MessageBody() body: { addaId: string; muted?: boolean; userId?: string }) {
    this.changeMute(client, body.addaId, body.muted !== false, body.userId);
  }

  @SubscribeMessage('mic_unmuted')
  onUnmute(@ConnectedSocket() client: Socket, @MessageBody() body: { addaId: string; userId?: string }) {
    this.changeMute(client, body.addaId, false, body.userId);
  }

  @SubscribeMessage('mic_remove')
  async onRemove(@ConnectedSocket() client: Socket, @MessageBody() body: { addaId: string; userId: string }) {
    const actor: UserEntity = client.data.user;
    if (!actor) return;
    try {
      const adda = await this.addas.findAdda(body.addaId);
      const room = this.ensureRoom(adda.id, adda.unlockedMicSlots, adda.micCapacity);
      const self = body.userId === actor.id;
      if (!self) await this.addas.requireRole(adda.id, actor.id, 'moderator');
      releaseUser(room, body.userId);
      this.promote(adda.id, room);
      this.broadcast(adda.id, room);
    } catch (error) {
      this.fail(client, error);
    }
  }

  @SubscribeMessage('mic_unlock')
  async onUnlock(@ConnectedSocket() client: Socket, @MessageBody() body: { addaId: string }) {
    const actor: UserEntity = client.data.user;
    if (!actor) return;
    try {
      const adda = await this.addas.findAdda(body.addaId);
      await this.addas.requireRole(adda.id, actor.id, 'admin');
      if (adda.unlockedMicSlots >= adda.micCapacity) {
        this.fail(client, new Error('Every microphone seat is already open'));
        return;
      }
      adda.unlockedMicSlots = Math.min(adda.micCapacity, adda.unlockedMicSlots + 1);
      await this.dataSource.getRepository(AddaEntity).save(adda);
      const room = this.ensureRoom(adda.id, adda.unlockedMicSlots, adda.micCapacity);
      resizeSlots(room, adda.unlockedMicSlots, adda.micCapacity);
      this.promote(adda.id, room);
      this.broadcast(adda.id, room, { unlockedMicSlots: adda.unlockedMicSlots });
    } catch (error) {
      this.fail(client, error);
    }
  }

  @SubscribeMessage('room_announcement')
  async onAnnouncement(@ConnectedSocket() client: Socket, @MessageBody() body: { addaId: string; text: string }) {
    const actor: UserEntity = client.data.user;
    if (!actor) return;
    try {
      const adda = await this.addas.findAdda(body.addaId);
      await this.addas.requireRole(adda.id, actor.id, 'moderator');
      await this.addas.update(actor.id, adda.id, { announcement: body.text });
      this.server.to(adda.id).emit('room_announcement', { text: String(body.text || '').slice(0, 280) });
    } catch (error) {
      this.fail(client, error);
    }
  }

  @SubscribeMessage('user_banned')
  async onBan(@ConnectedSocket() client: Socket, @MessageBody() body: { addaId: string; userId: string; reason?: string }) {
    const actor: UserEntity = client.data.user;
    if (!actor) return;
    try {
      await this.addas.ban(actor.id, body.addaId, body.userId, body.reason);
      const adda = await this.addas.findAdda(body.addaId);
      const room = this.rooms.get(adda.id);
      if (room) {
        const member = room.members.get(body.userId);
        this.clearHold(adda.id, body.userId);
        releaseUser(room, body.userId);
        room.members.delete(body.userId);
        this.promote(adda.id, room);
        if (member?.socketId) {
          this.server.to(member.socketId).emit('user_banned', { userId: body.userId, addaId: adda.id });
          this.server.in(member.socketId).socketsLeave(adda.id);
        }
        this.broadcast(adda.id, room);
      }
      this.server.to(adda.id).emit('user_banned', { userId: body.userId });
    } catch (error) {
      this.fail(client, error);
    }
  }

  @SubscribeMessage('webrtc_offer')
  relay(@ConnectedSocket() client: Socket, @MessageBody() body: any) {
    this.forward(client, 'webrtc_offer', body);
  }

  @SubscribeMessage('webrtc_answer')
  relayAnswer(@ConnectedSocket() client: Socket, @MessageBody() body: any) {
    this.forward(client, 'webrtc_answer', body);
  }

  @SubscribeMessage('webrtc_ice')
  relayIce(@ConnectedSocket() client: Socket, @MessageBody() body: any) {
    this.forward(client, 'webrtc_ice', body);
  }

  private async changeMute(client: Socket, addaId: string, muted: boolean, targetUserId?: string) {
    const user: UserEntity = client.data.user;
    if (!user) return;
    try {
      const adda = await this.addas.findAdda(addaId);
      const room = this.rooms.get(adda.id);
      if (!room) return;
      const target = targetUserId || user.id;
      if (target !== user.id) await this.addas.requireRole(adda.id, user.id, 'moderator');
      if (!setSlotMute(room, target, muted)) {
        this.fail(client, new Error('That person is not on a microphone'));
        return;
      }
      this.server.to(adda.id).emit(muted ? 'mic_muted' : 'mic_unmuted', { userId: target, muted, slots: room.slots });
      this.broadcast(adda.id, room);
    } catch (error) {
      this.fail(client, error);
    }
  }

  private async forward(client: Socket, event: string, body: any) {
    try {
      const user: UserEntity = client.data.user;
      if (!user || !body?.targetUserId) return;
      const adda = body.addaId ? await this.addas.findAdda(body.addaId).catch(() => null) : null;
      const room = adda ? this.rooms.get(adda.id) : this.roomForUser(user.id);
      const target = room?.members.get(body.targetUserId);
      if (!room || !target?.online || !target.socketId || body.targetUserId === user.id) return;
      this.server.to(target.socketId).emit(event, {
        addaId: room.addaId,
        targetUserId: body.targetUserId,
        fromUserId: user.id,
        sdp: body.sdp,
        type: body.type,
        candidate: body.candidate,
        sdpMid: body.sdpMid,
        sdpMLineIndex: body.sdpMLineIndex,
      });
    } catch (error) {
      this.fail(client, error);
    }
  }

  private roomForUser(userId: string) {
    for (const room of this.rooms.values()) {
      if (room.members.has(userId)) return room;
    }
    return undefined;
  }

  private requirePresent(addaId: string, userId: string) {
    const room = this.rooms.get(addaId);
    const member = room?.members.get(userId);
    if (!member?.online) {
      throw new Error('Join the Adda before using the microphone or chat');
    }
  }

  private softAway(client: Socket, addaId?: string) {
    const user: UserEntity = client.data.user;
    if (!user) return;
    const metaId = this.sockets.get(client.id)?.addaId;
    const room = (metaId && this.rooms.get(metaId)) || (addaId && this.rooms.get(addaId)) || undefined;
    if (!room) return;
    const member = room.members.get(user.id);
    if (!member || (member.socketId && member.socketId !== client.id)) return;
    markAway(room, user.id);
    client.leave(room.addaId);
    const meta = this.sockets.get(client.id);
    if (meta) meta.addaId = undefined;
    this.server.to(room.addaId).emit('member_left', { ...publicRoom(room), userId: user.id, away: true });
    this.broadcast(room.addaId, room);
    if (room.slots.some((slot) => slot.userId === user.id)) {
      this.scheduleHold(room.addaId, user.id);
    }
  }

  private hardLeave(client: Socket, addaId?: string) {
    const user: UserEntity = client.data.user;
    if (!user) return;
    const metaId = this.sockets.get(client.id)?.addaId;
    const room = (metaId && this.rooms.get(metaId)) || (addaId && this.rooms.get(addaId)) || undefined;
    if (!room) return;
    const member = room.members.get(user.id);
    if (member?.socketId && member.socketId !== client.id) return;
    this.clearHold(room.addaId, user.id);
    releaseUser(room, user.id);
    room.members.delete(user.id);
    this.promote(room.addaId, room);
    client.leave(room.addaId);
    this.server.to(room.addaId).emit('member_left', { ...publicRoom(room), userId: user.id, away: false });
    const meta = this.sockets.get(client.id);
    if (meta) meta.addaId = undefined;
    this.broadcast(room.addaId, room);
  }

  private scheduleHold(addaId: string, userId: string) {
    this.clearHold(addaId, userId);
    const timer = setTimeout(() => {
      this.holdTimers.delete(`${addaId}:${userId}`);
      const room = this.rooms.get(addaId);
      if (!room) return;
      if (!expireHeldSeat(room, userId)) return;
      this.promote(addaId, room);
      this.broadcast(addaId, room);
    }, MIC_HOLD_MS);
    this.holdTimers.set(`${addaId}:${userId}`, timer);
  }

  private clearHold(addaId: string, userId: string) {
    const key = `${addaId}:${userId}`;
    const timer = this.holdTimers.get(key);
    if (timer) clearTimeout(timer);
    this.holdTimers.delete(key);
  }

  private promote(addaId: string, room: RoomRuntime) {
    const seated = promoteQueue(room);
    seated.forEach((userId) => {
      this.server.to(addaId).emit('mic_accepted', { ...publicRoom(room), userId, slots: room.slots });
    });
  }

  private ensureRoom(addaId: string, unlocked: number, capacity: number) {
    let room = this.rooms.get(addaId);
    if (!room) {
      room = { addaId, members: new Map(), slots: createSlots(unlocked || 5, capacity || 15), requests: [] };
      this.rooms.set(addaId, room);
    }
    return room;
  }

  private broadcast(addaId: string, room: RoomRuntime, extra: Record<string, unknown> = {}) {
    this.server.to(addaId).emit('room_updated', { ...publicRoom(room), ...extra });
  }

  private publicMember(user: UserEntity, role = 'member') {
    return {
      id: user.id,
      userId: user.id,
      username: user.username,
      photoUrl: user.photoUrl,
      level: user.level,
      vipLevel: user.vipLevel,
      entryEffect: user.equippedEntryEffectId,
      role,
    };
  }

  private fail(client: Socket, error: any) {
    const raw = error?.response?.message || error?.message || 'Request failed';
    const message = Array.isArray(raw) ? raw.join(', ') : String(raw);
    client.emit('error_event', { message });
  }

  private async once(eventId?: string) {
    if (!eventId) return true;
    try {
      await this.dataSource.getRepository(ProcessedEventEntity).insert({ eventId });
      return true;
    } catch {
      return false;
    }
  }
}
