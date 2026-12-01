import { mkdir, rm } from 'node:fs/promises';
import { resolve } from 'node:path';

export const COVERAGE_DIR = resolve('e2e', 'coverage-data');

export default async function globalSetup(): Promise<void> {
  await rm(COVERAGE_DIR, { recursive: true, force: true });
  await mkdir(COVERAGE_DIR, { recursive: true });
}
