import { Module } from '@nestjs/common';
import { APP_GUARD } from '@nestjs/core';
import { JwtModule } from '@nestjs/jwt';
import { PassportModule } from '@nestjs/passport';
import { ThrottlerGuard, ThrottlerModule } from '@nestjs/throttler';
import { TypeOrmModule } from '@nestjs/typeorm';
import { ApiController } from './api/api.controller';
import { AddaService } from './adda/adda.service';
import { AuthService } from './auth/auth.service';
import { JwtAuthGuard } from './auth/jwt-auth.guard';
import { JwtStrategy } from './auth/jwt.strategy';
import { ALL_ENTITIES } from './database/entities';
import { EconomyService } from './economy/economy.service';
import { GamesController } from './games/games.controller';
import { ProgressionService } from './progression/progression.service';
import { RealtimeGateway } from './realtime/realtime.gateway';
import { SocialService } from './social/social.service';
import { UsersService } from './users/users.service';
import { WalletService } from './wallet/wallet.service';

@Module({
  imports: [
    ThrottlerModule.forRoot([{ ttl: 60000, limit: 120 }]),
    PassportModule,
    JwtModule.register({
      secret: process.env.JWT_SECRET || 'mehfil-local-dev-secret-change-in-production',
      signOptions: { expiresIn: '30d' },
    }),
    TypeOrmModule.forRoot({
      type: 'postgres',
      url: process.env.DATABASE_URL || 'postgres://mehfil:mehfil_dev@127.0.0.1:5432/mehfil',
      entities: ALL_ENTITIES,
      synchronize: false,
    }),
  ],
  controllers: [ApiController, GamesController],
  providers: [
    AuthService,
    UsersService,
    AddaService,
    SocialService,
    EconomyService,
    ProgressionService,
    WalletService,
    RealtimeGateway,
    JwtStrategy,
    { provide: APP_GUARD, useClass: JwtAuthGuard },
    { provide: APP_GUARD, useClass: ThrottlerGuard },
  ],
})
export class AppModule {}
