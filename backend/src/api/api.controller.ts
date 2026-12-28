import { Body, Controller, Delete, Get, Param, Patch, Post, Query } from '@nestjs/common';
import { CurrentUser, Public } from '../common/auth.decorators';
import { AuthService } from '../auth/auth.service';
import { UsersService } from '../users/users.service';
import { AddaService } from '../adda/adda.service';
import { SocialService } from '../social/social.service';
import { EconomyService } from '../economy/economy.service';
import { ProgressionService } from '../progression/progression.service';
import { WalletService } from '../wallet/wallet.service';

@Controller()
export class ApiController {
  constructor(
    private readonly auth: AuthService,
    private readonly users: UsersService,
    private readonly addas: AddaService,
    private readonly social: SocialService,
    private readonly economy: EconomyService,
    private readonly progression: ProgressionService,
    private readonly wallet: WalletService,
  ) {}

  @Public()
  @Get('health')
  health() {
    return { ok: true, name: 'MEHFIL', time: new Date().toISOString() };
  }

  @Public()
  @Post('auth/google')
  google(@Body() body: { idToken: string }) {
    return this.auth.loginWithGoogleIdToken(body.idToken);
  }

  @Public()
  @Post('auth/dev-google')
  devGoogle(@Body() body: { googleUid: string; email: string; displayName: string; photoUrl?: string }) {
    return this.auth.loginWithDevGoogle(body);
  }

  @Get('me')
  me(@CurrentUser() user: { sub: string }) {
    return this.users.me(user.sub);
  }

  @Patch('me')
  updateMe(@CurrentUser() user: { sub: string }, @Body() body: any) {
    return this.users.updateProfile(user.sub, body);
  }

  @Get('home')
  home(@CurrentUser() user: { sub: string }) {
    return this.addas.home(user.sub);
  }

  @Get('wallet')
  walletBalance(@CurrentUser() user: { sub: string }) {
    return this.wallet.getWallet(user.sub);
  }

  @Get('users/search')
  searchUsers(@Query('q') q: string) {
    return this.users.search(q);
  }

  @Get('addas')
  listAddas(@Query() query: any) {
    return this.addas.list(query);
  }

  @Post('addas')
  createAdda(@CurrentUser() user: { sub: string }, @Body() body: any) {
    return this.addas.create(user.sub, body);
  }

  @Get('addas/:id')
  addaDetail(@CurrentUser() user: { sub: string }, @Param('id') id: string) {
    return this.addas.detail(id, user.sub);
  }

  @Patch('addas/:id')
  updateAdda(@CurrentUser() user: { sub: string }, @Param('id') id: string, @Body() body: any) {
    return this.addas.update(user.sub, id, body);
  }

  @Post('addas/:id/join')
  join(@CurrentUser() user: { sub: string }, @Param('id') id: string, @Body() body: { password?: string }) {
    return this.addas.join(user.sub, id, body?.password);
  }

  @Post('addas/:id/request')
  requestAccess(@CurrentUser() user: { sub: string }, @Param('id') id: string) {
    return this.addas.requestAccess(user.sub, id);
  }

  @Get('addas/:id/members')
  members(@Param('id') id: string) {
    return this.addas.findAdda(id).then((adda) => this.addas.members(adda.id));
  }

  @Post('addas/:id/roles')
  setRole(@CurrentUser() user: { sub: string }, @Param('id') id: string, @Body() body: { userId: string; role: string }) {
    return this.addas.setRole(user.sub, id, body.userId, body.role);
  }

  @Post('addas/:id/ban')
  ban(@CurrentUser() user: { sub: string }, @Param('id') id: string, @Body() body: { userId: string; reason?: string }) {
    return this.addas.ban(user.sub, id, body.userId, body.reason);
  }

  @Get('addas/:id/banned')
  banned(@CurrentUser() user: { sub: string }, @Param('id') id: string) {
    return this.addas.banned(user.sub, id);
  }

  @Get('addas/:id/messages')
  messages(@Param('id') id: string) {
    return this.addas.messages(id);
  }

  @Get('addas/:id/leaderboard')
  leaderboard(
    @CurrentUser() user: { sub: string },
    @Param('id') id: string,
    @Query('period') period: 'daily' | 'weekly' | 'monthly' = 'daily',
  ) {
    return this.economy.leaderboard(id, period, user.sub);
  }

  @Get('gifts')
  gifts() {
    return this.economy.gifts();
  }

  @Post('gifts/send')
  sendGift(@CurrentUser() user: { sub: string }, @Body() body: any) {
    return this.economy.sendGift(user.sub, body);
  }

  @Get('effects/entry')
  entryEffects() {
    return this.economy.entryEffects();
  }

  @Get('effects/chat')
  chatEffects() {
    return this.economy.chatEffects();
  }

  @Get('effects/inventory')
  inventory(@CurrentUser() user: { sub: string }) {
    return this.economy.inventory(user.sub);
  }

  @Post('effects/purchase')
  purchaseEffect(@CurrentUser() user: { sub: string }, @Body() body: any) {
    return this.economy.purchaseEffect(user.sub, body.itemType, body.itemId, body.idempotencyKey);
  }

  @Post('effects/equip')
  equip(@CurrentUser() user: { sub: string }, @Body() body: any) {
    return this.economy.equip(user.sub, body.itemType, body.itemId ?? null);
  }

  @Get('shop')
  shop() {
    return this.economy.shop();
  }

  @Post('shop/purchase')
  purchaseShop(@CurrentUser() user: { sub: string }, @Body() body: any) {
    return this.economy.purchaseShop(user.sub, body.addaId, body.productId, body.idempotencyKey, body);
  }

  @Get('friends')
  friends(@CurrentUser() user: { sub: string }) {
    return this.social.friends(user.sub);
  }

  @Get('friends/requests')
  friendRequests(@CurrentUser() user: { sub: string }) {
    return this.social.requests(user.sub);
  }

  @Post('friends/request')
  sendFriend(@CurrentUser() user: { sub: string }, @Body() body: { userId: string }) {
    return this.social.sendRequest(user.sub, body.userId);
  }

  @Post('friends/requests/:id/accept')
  acceptFriend(@CurrentUser() user: { sub: string }, @Param('id') id: string) {
    return this.social.respond(user.sub, id, true);
  }

  @Post('friends/requests/:id/reject')
  rejectFriend(@CurrentUser() user: { sub: string }, @Param('id') id: string) {
    return this.social.respond(user.sub, id, false);
  }

  @Delete('friends/:id')
  removeFriend(@CurrentUser() user: { sub: string }, @Param('id') id: string) {
    return this.social.removeFriend(user.sub, id);
  }

  @Post('friends/:id/block')
  block(@CurrentUser() user: { sub: string }, @Param('id') id: string) {
    return this.social.block(user.sub, id);
  }

  @Post('invites')
  invite(@CurrentUser() user: { sub: string }, @Body() body: { addaId: string; userId: string }) {
    return this.social.invite(user.sub, body.addaId, body.userId);
  }

  @Post('invites/:id/accept')
  acceptInvite(@CurrentUser() user: { sub: string }, @Param('id') id: string) {
    return this.social.respondInvite(user.sub, id, true);
  }

  @Get('inbox')
  inbox(@CurrentUser() user: { sub: string }) {
    return this.social.inbox(user.sub);
  }

  @Post('reports')
  report(@CurrentUser() user: { sub: string }, @Body() body: any) {
    return this.social.report(user.sub, body);
  }

  @Get('notifications')
  notifications(@CurrentUser() user: { sub: string }) {
    return this.users.notifications(user.sub);
  }

  @Post('notifications/read')
  readNotifications(@CurrentUser() user: { sub: string }) {
    return this.users.markRead(user.sub);
  }

  @Patch('notifications/prefs')
  prefs(@CurrentUser() user: { sub: string }, @Body() body: Record<string, boolean>) {
    return this.users.updatePrefs(user.sub, body);
  }

  @Post('fcm/token')
  fcm(@CurrentUser() user: { sub: string }, @Body() body: { token: string }) {
    return this.users.saveFcm(user.sub, body.token);
  }

  @Get('vip')
  vip() {
    return this.progression.vipCatalog();
  }

  @Post('vip/purchase')
  buyVip(@CurrentUser() user: { sub: string }, @Body() body: { level: number; idempotencyKey: string }) {
    return this.progression.purchaseVip(user.sub, body.level, body.idempotencyKey);
  }

  @Get('rewards')
  rewards(@CurrentUser() user: { sub: string }) {
    return this.progression.dailyStatus(user.sub);
  }

  @Post('rewards/daily')
  claimDaily(@CurrentUser() user: { sub: string }) {
    return this.progression.claimDaily(user.sub);
  }

  @Get('rewards/history')
  rewardHistory(@CurrentUser() user: { sub: string }) {
    return this.progression.rewardHistory(user.sub);
  }

  @Get('achievements')
  achievements(@CurrentUser() user: { sub: string }) {
    return this.progression.achievements(user.sub);
  }
}
