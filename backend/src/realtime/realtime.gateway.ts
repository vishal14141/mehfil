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
import { createSlots, RoomRuntime } from './room-state';

@WebSocketGateway({ cors: { origin: '*' } })
export class RealtimeGateway implements OnGatewayConnection, OnGatewayDisconnect {
  @WebSocketServer() server: Server;
  private rooms = new Map<string, RoomRuntime>();
  private sockets = new Map<string, { userId: string; addaId?: string }>();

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
      client.emit('user_connected', { userId: user.id, mehfilId: user.mehfilId });
    } catch {
      client.emit('error_event', { message: 'Authentication failed' });
      client.disconnect();
    }
  }

  handleDisconnect(client: Socket) {
    const meta = this.sockets.get(client.id);
    if (meta?.addaId) this.leaveRoom(client, meta.addaId);
    this.sockets.delete(client.id);
    if (client.data.user) {
      client.emit('user_disconnected', { userId: client.data.user.id });
    }
  }

  @SubscribeMessage('join_adda')
  async onJoin(@ConnectedSocket() client: Socket, @MessageBody() body: { addaId: string; eventId?: string }) {
    const user: UserEntity = client.data.user;
    if (!(await this.once(body.eventId))) return;
    const adda = await this.addas.findAdda(body.addaId);
    await this.addas.join(user.id, adda.id).catch(async () => this.addas.detail(adda.id, user.id));
    const room = this.ensureRoom(adda.id, adda.unlockedMicSlots, adda.micCapacity);
    room.members.set(user.id, { socketId: client.id, username: user.username });
    client.join(adda.id);
    const meta = this.sockets.get(client.id);
    if (meta) meta.addaId = adda.id;
    const payload = {
      addaId: adda.id,
      user: this.publicMember(user),
      online: room.members.size,
      slots: room.slots,
    };
    this.server.to(adda.id).emit('member_joined', payload);
    if (user.equippedEntryEffectId) {
      this.server.to(adda.id).emit('play_entry_effect', {
        userId: user.id,
        username: user.username,
        effectId: user.equippedEntryEffectId,
      });
    }
    const history = await this.addas.messages(adda.id);
    client.emit('room_snapshot', { ...payload, messages: history, announcement: adda.announcement });
  }

  @SubscribeMessage('leave_adda')
  onLeave(@ConnectedSocket() client: Socket, @MessageBody() body: { addaId: string }) {
    this.leaveRoom(client, body.addaId);
  }

  @SubscribeMessage('send_message')
  async onMessage(
    @ConnectedSocket() client: Socket,
    @MessageBody() body: { addaId: string; text: string; mentions?: string[]; eventId: string },
  ) {
    const user: UserEntity = client.data.user;
    if (!(await this.once(body.eventId))) return;
    const text = String(body.text || '').trim().slice(0, 500);
    if (!text) return;
    const adda = await this.addas.findAdda(body.addaId);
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
  }

  @SubscribeMessage('send_gift')
  async onGift(
    @ConnectedSocket() client: Socket,
    @MessageBody() body: { addaId: string; recipientId: string; giftId: string; quantity?: number; eventId: string },
  ) {
    const user: UserEntity = client.data.user;
    try {
      const result = await this.economy.sendGift(user.id, {
        addaId: body.addaId,
        recipientId: body.recipientId,
        giftId: body.giftId,
        quantity: body.quantity,
        idempotencyKey: body.eventId,
      });
      const adda = await this.addas.findAdda(body.addaId);
      this.server.to(adda.id).emit('receive_gift', {
        ...result,
        sender: this.publicMember(user),
      });
    } catch (error: any) {
      client.emit('error_event', { message: error.message || 'Gift failed' });
    }
  }

  @SubscribeMessage('mic_request')
  async onMicRequest(@ConnectedSocket() client: Socket, @MessageBody() body: { addaId: string }) {
    const user: UserEntity = client.data.user;
    const adda = await this.addas.findAdda(body.addaId);
    const room = this.ensureRoom(adda.id, adda.unlockedMicSlots, adda.micCapacity);
    if (!room.requests.find((r) => r.userId === user.id)) {
      room.requests.push({ userId: user.id, username: user.username });
    }
    this.server.to(adda.id).emit('mic_request', { requests: room.requests });
  }

  @SubscribeMessage('mic_accepted')
  async onMicAccepted(
    @ConnectedSocket() client: Socket,
    @MessageBody() body: { addaId: string; userId: string; slot?: number },
  ) {
    const actor: UserEntity = client.data.user;
    const adda = await this.addas.findAdda(body.addaId);
    await this.addas.requireRole(adda.id, actor.id, 'moderator');
    const room = this.ensureRoom(adda.id, adda.unlockedMicSlots, adda.micCapacity);
    const slot = room.slots.find((s) => !s.locked && !s.userId && (body.slot === undefined || s.index === body.slot));
    if (!slot) {
      client.emit('error_event', { message: 'No free microphone slot' });
      return;
    }
    slot.userId = body.userId;
    slot.muted = false;
    room.requests = room.requests.filter((r) => r.userId !== body.userId);
    this.server.to(adda.id).emit('mic_accepted', { slots: room.slots, userId: body.userId });
  }

  @SubscribeMessage('mic_rejected')
  async onMicRejected(@ConnectedSocket() client: Socket, @MessageBody() body: { addaId: string; userId: string }) {
    const actor: UserEntity = client.data.user;
    const adda = await this.addas.findAdda(body.addaId);
    await this.addas.requireRole(adda.id, actor.id, 'moderator');
    const room = this.ensureRoom(adda.id, adda.unlockedMicSlots, adda.micCapacity);
    room.requests = room.requests.filter((r) => r.userId !== body.userId);
    this.server.to(adda.id).emit('mic_rejected', { userId: body.userId, requests: room.requests });
  }

  @SubscribeMessage('mic_muted')
  onMute(@ConnectedSocket() client: Socket, @MessageBody() body: { addaId: string; muted: boolean }) {
    this.setMute(client, body.addaId, body.muted !== false);
  }

  @SubscribeMessage('mic_unmuted')
  onUnmute(@ConnectedSocket() client: Socket, @MessageBody() body: { addaId: string }) {
    this.setMute(client, body.addaId, false);
  }

  @SubscribeMessage('mic_remove')
  async onRemove(@ConnectedSocket() client: Socket, @MessageBody() body: { addaId: string; userId: string }) {
    const actor: UserEntity = client.data.user;
    const adda = await this.addas.findAdda(body.addaId);
    await this.addas.requireRole(adda.id, actor.id, 'moderator');
    const room = this.ensureRoom(adda.id, adda.unlockedMicSlots, adda.micCapacity);
    room.slots.forEach((slot) => {
      if (slot.userId === body.userId) {
        slot.userId = null;
        slot.muted = false;
      }
    });
    this.server.to(adda.id).emit('room_updated', { slots: room.slots });
  }

  @SubscribeMessage('mic_unlock')
  async onUnlock(@ConnectedSocket() client: Socket, @MessageBody() body: { addaId: string }) {
    const actor: UserEntity = client.data.user;
    const adda = await this.addas.findAdda(body.addaId);
    await this.addas.requireRole(adda.id, actor.id, 'admin');
    adda.unlockedMicSlots = Math.min(adda.micCapacity, adda.unlockedMicSlots + 1);
    await this.dataSource.getRepository(AddaEntity).save(adda);
    const room = this.ensureRoom(adda.id, adda.unlockedMicSlots, adda.micCapacity);
    room.slots.forEach((slot) => {
      slot.locked = slot.index >= adda.unlockedMicSlots;
    });
    this.server.to(adda.id).emit('room_updated', { slots: room.slots, unlockedMicSlots: adda.unlockedMicSlots });
  }

  @SubscribeMessage('room_announcement')
  async onAnnouncement(@ConnectedSocket() client: Socket, @MessageBody() body: { addaId: string; text: string }) {
    const actor: UserEntity = client.data.user;
    const adda = await this.addas.findAdda(body.addaId);
    await this.addas.requireRole(adda.id, actor.id, 'moderator');
    await this.addas.update(actor.id, adda.id, { announcement: body.text });
    this.server.to(adda.id).emit('room_announcement', { text: body.text });
  }

  @SubscribeMessage('user_banned')
  async onBan(@ConnectedSocket() client: Socket, @MessageBody() body: { addaId: string; userId: string; reason?: string }) {
    const actor: UserEntity = client.data.user;
    await this.addas.ban(actor.id, body.addaId, body.userId, body.reason);
    const adda = await this.addas.findAdda(body.addaId);
    this.server.to(adda.id).emit('user_banned', { userId: body.userId });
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

  private forward(client: Socket, event: string, body: any) {
    const room = this.rooms.get(body.addaId);
    const target = room?.members.get(body.targetUserId);
    if (target) {
      this.server.to(target.socketId).emit(event, { ...body, fromUserId: client.data.user.id });
    }
  }

  private setMute(client: Socket, addaId: string, muted: boolean) {
    const user: UserEntity = client.data.user;
    const room = this.rooms.get(addaId);
    if (!room) return;
    room.slots.forEach((slot) => {
      if (slot.userId === user.id) slot.muted = muted;
    });
    this.server.to(addaId).emit(muted ? 'mic_muted' : 'mic_unmuted', { userId: user.id, slots: room.slots });
  }

  private leaveRoom(client: Socket, addaId: string) {
    const user: UserEntity = client.data.user;
    const room = this.rooms.get(addaId);
    if (!room || !user) return;
    room.members.delete(user.id);
    room.slots.forEach((slot) => {
      if (slot.userId === user.id) {
        slot.userId = null;
        slot.muted = false;
      }
    });
    client.leave(addaId);
    this.server.to(addaId).emit('member_left', { userId: user.id, online: room.members.size, slots: room.slots });
    const meta = this.sockets.get(client.id);
    if (meta) meta.addaId = undefined;
  }

  private ensureRoom(addaId: string, unlocked: number, capacity: number) {
    let room = this.rooms.get(addaId);
    if (!room) {
      room = { addaId, members: new Map(), slots: createSlots(unlocked, capacity), requests: [] };
      this.rooms.set(addaId, room);
    }
    return room;
  }

  private publicMember(user: UserEntity) {
    return {
      id: user.id,
      username: user.username,
      photoUrl: user.photoUrl,
      level: user.level,
      vipLevel: user.vipLevel,
      entryEffect: user.equippedEntryEffectId,
    };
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
