import MCR from 'monocart-coverage-reports';
import { readdir, readFile } from 'node:fs/promises';
import { resolve } from 'node:path';

const coverageDir = resolve('e2e', 'coverage-data');
const files = (await readdir(coverageDir)).filter((file) => file.endsWith('.json'));

if (files.length === 0) {
  throw new Error('Geen e2e-coverage gevonden. Draai eerst "npm run e2e".');
}

const mcr = MCR({
  name: 'Mise frontend e2e coverage',
  outputDir: resolve('coverage', 'e2e'),
  reports: ['v8', 'lcovonly', 'text-summary', 'console-summary'],
  clean: true,
  cleanCache: true,
  entryFilter: (entry) => /(^|\/)main\.js($|\?)|styles\.css($|\?)/.test(entry.url ?? ''),
  sourceFilter: (sourcePath) =>
    /^src[\\/](app[\\/]|environments[\\/]|main\.ts$)/.test(sourcePath),
});

for (const file of files) {
  const coverage = JSON.parse(await readFile(resolve(coverageDir, file), 'utf8'));
  await mcr.add(coverage);
}

await mcr.generate();
console.log(`E2E-coverage samengevoegd uit ${files.length} testbestand(en).`);
