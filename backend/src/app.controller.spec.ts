import { Test } from '@nestjs/testing';
import { ApiController } from './api/api.controller';

describe('ApiController', () => {
  it('exposes a health payload shape', () => {
    const controller = new ApiController(
      {} as any,
      {} as any,
      {} as any,
      {} as any,
      {} as any,
      {} as any,
      {} as any,
    );
    expect(controller.health().ok).toBe(true);
  });
});
