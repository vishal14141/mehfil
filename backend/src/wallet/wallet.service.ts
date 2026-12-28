import { BadRequestException, Injectable } from '@nestjs/common';
import { DataSource, EntityManager } from 'typeorm';
import { WalletEntity, WalletTransactionEntity } from '../database/entities';

@Injectable()
export class WalletService {
  constructor(private readonly dataSource: DataSource) {}

  async getWallet(userId: string) {
    const wallet = await this.dataSource.getRepository(WalletEntity).findOneBy({ userId });
    return {
      coins: Number(wallet?.coins ?? 0),
      diamonds: Number(wallet?.diamonds ?? 0),
    };
  }

  async credit(
    manager: EntityManager,
    userId: string,
    amount: number,
    currency: 'coins' | 'diamonds',
    reason: string,
    idempotencyKey: string,
    referenceId?: string,
  ) {
    return this.apply(manager, userId, amount, currency, 'credit', reason, idempotencyKey, referenceId);
  }

  async debit(
    manager: EntityManager,
    userId: string,
    amount: number,
    currency: 'coins' | 'diamonds',
    reason: string,
    idempotencyKey: string,
    referenceId?: string,
  ) {
    return this.apply(manager, userId, amount, currency, 'debit', reason, idempotencyKey, referenceId);
  }

  private async apply(
    manager: EntityManager,
    userId: string,
    amount: number,
    currency: 'coins' | 'diamonds',
    direction: 'credit' | 'debit',
    reason: string,
    idempotencyKey: string,
    referenceId?: string,
  ) {
    if (amount <= 0) throw new BadRequestException('Amount must be positive');
    const existing = await manager.findOne(WalletTransactionEntity, { where: { idempotencyKey } });
    if (existing) {
      return { duplicate: true, balanceAfter: Number(existing.balanceAfter) };
    }
    const rows = await manager.query(
      `SELECT coins, diamonds FROM wallets WHERE user_id = $1 FOR UPDATE`,
      [userId],
    );
    if (!rows.length) throw new BadRequestException('Wallet not found');
    const current = Number(rows[0][currency]);
    const next = direction === 'credit' ? current + amount : current - amount;
    if (next < 0) throw new BadRequestException('Insufficient wallet balance');
    await manager.query(`UPDATE wallets SET ${currency} = $1, updated_at = now() WHERE user_id = $2`, [
      next,
      userId,
    ]);
    await manager.save(
      manager.create(WalletTransactionEntity, {
        userId,
        amount: String(amount),
        currency,
        direction,
        reason,
        referenceId: referenceId ?? null,
        idempotencyKey,
        balanceAfter: String(next),
      }),
    );
    return { duplicate: false, balanceAfter: next };
  }
}
