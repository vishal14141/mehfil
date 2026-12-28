import { WalletService } from './wallet.service';

describe('WalletService', () => {
  it('rejects non-positive amounts before touching the database', async () => {
    const service = new WalletService({} as any);
    await expect(
      (service as any).apply({}, 'user', 0, 'coins', 'credit', 'test', 'key'),
    ).rejects.toThrow('Amount must be positive');
  });
});
