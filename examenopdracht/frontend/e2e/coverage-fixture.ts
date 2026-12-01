import { test as base, type Page } from '@playwright/test';
import { writeFile } from 'node:fs/promises';
import { resolve } from 'node:path';
import { COVERAGE_DIR } from './global-setup';

type CoverageFixtures = {
  coveragePage: Page;
};

function safeName(title: string): string {
  return title.toLowerCase().replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, '');
}

export const test = base.extend<CoverageFixtures>({
  coveragePage: async ({ page }, use, testInfo) => {
    await Promise.all([
      page.coverage.startJSCoverage({ resetOnNavigation: false }),
      page.coverage.startCSSCoverage({ resetOnNavigation: false }),
    ]);

    await use(page);

    const [jsCoverage, cssCoverage] = await Promise.all([
      page.coverage.stopJSCoverage(),
      page.coverage.stopCSSCoverage(),
    ]);

    const file = resolve(
      COVERAGE_DIR,
      `${safeName(testInfo.title)}-${Date.now()}-${testInfo.workerIndex}.json`,
    );
    await writeFile(file, JSON.stringify([...jsCoverage, ...cssCoverage], null, 2));
  },
});

export { expect } from '@playwright/test';
