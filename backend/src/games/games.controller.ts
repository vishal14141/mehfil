import { Controller, Get } from '@nestjs/common';
import { gameModuleRegistry } from './game-module';

@Controller('games')
export class GamesController {
  @Get()
  list() {
    return {
      modules: gameModuleRegistry.list(),
      message: 'Game modules can be registered independently. No games are enabled in this release.',
    };
  }
}
