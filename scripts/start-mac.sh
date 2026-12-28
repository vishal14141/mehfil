#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

if ! command -v node >/dev/null; then
  echo "Install Node.js first: https://nodejs.org"
  exit 1
fi

if command -v brew >/dev/null; then
  brew list postgresql@16 >/dev/null 2>&1 || brew install postgresql@16
  brew list redis >/dev/null 2>&1 || brew install redis
  brew services start postgresql@16 >/dev/null
  brew services start redis >/dev/null
fi

export PATH="$(brew --prefix postgresql@16 2>/dev/null)/bin:$PATH"

if ! pg_isready >/dev/null 2>&1; then
  echo "PostgreSQL is not running. Start it, then run this script again."
  exit 1
fi

psql postgres -tc "SELECT 1 FROM pg_roles WHERE rolname='mehfil'" | grep -q 1 || psql postgres -c "CREATE USER mehfil WITH PASSWORD 'mehfil_dev' SUPERUSER;"
psql postgres -tc "SELECT 1 FROM pg_database WHERE datname='mehfil'" | grep -q 1 || psql postgres -c "CREATE DATABASE mehfil OWNER mehfil;"

if command -v redis-cli >/dev/null; then
  redis-cli ping >/dev/null
fi

cd "$ROOT/backend"
npm install
npm run build

IP="$(ipconfig getifaddr en0 || true)"
echo
echo "MEHFIL backend starting on port 3847"
echo "On the Mac browser open:  http://127.0.0.1:3847/health"
if [[ -n "${IP}" ]]; then
  echo "On the phone browser open: http://${IP}:3847/health"
  echo "In the MEHFIL app Backend URL enter: http://${IP}:3847"
fi
echo
echo "If macOS asks to allow incoming connections for node, click Allow."
echo

npm run start:prod
