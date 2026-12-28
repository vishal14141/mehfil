import { ValidationPipe } from '@nestjs/common';
import { NestFactory } from '@nestjs/core';
import { readFileSync } from 'fs';
import { join } from 'path';
import { DataSource } from 'typeorm';
import { AppModule } from './app.module';
import { bootstrapDatabase } from './database/bootstrap';
import { AddaService } from './adda/adda.service';
import { AuthService } from './auth/auth.service';

function loadEnv() {
  for (const candidate of [join(process.cwd(), '.env'), join(__dirname, '../.env')]) {
    try {
      const text = readFileSync(candidate, 'utf8');
      for (const line of text.split('\n')) {
        const trimmed = line.trim();
        if (!trimmed || trimmed.startsWith('#') || !trimmed.includes('=')) continue;
        const idx = trimmed.indexOf('=');
        const key = trimmed.slice(0, idx);
        const value = trimmed.slice(idx + 1);
        if (!process.env[key]) process.env[key] = value;
      }
      return;
    } catch {
      // try next candidate
    }
  }
}

async function bootstrap() {
  loadEnv();
  const app = await NestFactory.create(AppModule);
  app.enableCors({ origin: true, credentials: true });
  app.useGlobalPipes(new ValidationPipe({ whitelist: true, transform: true }));
  const dataSource = app.get(DataSource);
  await bootstrapDatabase(dataSource);
  const auth = app.get(AuthService);
  await auth.loginWithDevGoogle({
    googleUid: 'mehfil-host-google-uid',
    email: 'host@mehfil.local',
    displayName: 'Mehfil Host',
    photoUrl: '',
  });
  await app.get(AddaService).seedDemoAddas();
  const port = Number(process.env.PORT || 3847);
  await app.listen(port, '0.0.0.0');
  // eslint-disable-next-line no-console
  console.log(`MEHFIL backend listening on ${port}`);
}
bootstrap();
