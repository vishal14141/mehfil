import { readFileSync } from 'fs';
import { join } from 'path';
import { DataSource } from 'typeorm';

export async function bootstrapDatabase(dataSource: DataSource) {
  const roots = [
    join(__dirname, '../../../database'),
    join(process.cwd(), '../database'),
    join(process.cwd(), 'database'),
  ];
  const schemaPath = roots.map((root) => join(root, 'schema.sql')).find((path) => {
    try {
      readFileSync(path);
      return true;
    } catch {
      return false;
    }
  });
  const seedPath = roots.map((root) => join(root, 'seed.sql')).find((path) => {
    try {
      readFileSync(path);
      return true;
    } catch {
      return false;
    }
  });
  if (!schemaPath || !seedPath) {
    throw new Error('Could not find database/schema.sql');
  }
  const schema = readFileSync(schemaPath, 'utf8');
  const seed = readFileSync(seedPath, 'utf8');
  await dataSource.query(schema);
  await dataSource.query(seed);
}
