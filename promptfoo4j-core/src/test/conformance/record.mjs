// Records the results of the original promptfoo for the files in src/test/resources/conformance.
// Usage: node record.mjs [name...]
// It installs promptfoo in a temporary folder. PROMPTFOO_INSTALL gives a folder to install it once and use it again.
import { execFileSync, spawnSync } from 'node:child_process';
import { existsSync, mkdirSync, mkdtempSync, readdirSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { basename, join } from 'node:path';

const VERSION = '0.128.0';
const OFFLINE = { PROMPTFOO_DISABLE_TELEMETRY: '1', PROMPTFOO_DISABLE_UPDATE: '1', PROMPTFOO_DISABLE_REMOTE_GENERATION: '1' };
const cases = join(import.meta.dirname, '../resources/conformance');
const expected = join(cases, 'expected');
const names = process.argv.length > 2
  ? process.argv.slice(2)
  : readdirSync(cases).filter((file) => file.endsWith('.yaml')).map((file) => basename(file, '.yaml'));

const work = mkdtempSync(join(tmpdir(), 'promptfoo4j-conformance-'));
try {
  const install = process.env.PROMPTFOO_INSTALL ?? work;
  if (!existsSync(join(install, 'node_modules/promptfoo'))) {
    execFileSync('npm', ['install', '--no-audit', '--no-fund', '--prefix', install, `promptfoo@${VERSION}`], { stdio: 'inherit' });
  }
  const manifest = JSON.parse(readFileSync(join(install, 'node_modules/promptfoo/package.json'), 'utf8'));
  if (manifest.version !== VERSION) throw new Error(`Expected promptfoo ${VERSION}, but found ${manifest.version}`);
  mkdirSync(expected, { recursive: true });
  for (const name of names) {
    writeFileSync(join(expected, `${name}.json`), JSON.stringify(record(install, name), null, 2) + '\n');
    console.log(`recorded ${name}`);
  }
} finally {
  rmSync(work, { recursive: true, force: true });
}

function record(install, name) {
  const output = join(work, `${name}.json`);
  const run = spawnSync(
    join(install, 'node_modules/.bin/promptfoo'),
    ['eval', '-c', join(cases, `${name}.yaml`), '-o', output, '--no-cache', '--no-write', '--no-table', '-j', '1'],
    { cwd: work, encoding: 'utf8', env: { PATH: process.env.PATH, HOME: work, PROMPTFOO_CONFIG_DIR: work, ...OFFLINE } });
  if (!existsSync(output)) throw new Error(`promptfoo wrote no result for ${name}:\n${run.stdout}\n${run.stderr}`);
  const { results } = JSON.parse(readFileSync(output, 'utf8'));
  return results.results
    .sort((a, b) => a.testIdx - b.testIdx || a.promptIdx - b.promptIdx)
    .map(simplify);
}

function simplify(result) {
  const isError = result.failureReason === 2;
  return {
    description: result.testCase.description,
    provider: result.provider.label || result.provider.id,
    // The label of a file has its absolute path.
    promptLabel: result.prompt.label.includes('/') ? undefined : result.prompt.label,
    output: result.response?.output,
    status: isError ? 'ERROR' : result.success ? 'PASSED' : 'FAILED',
    score: isError ? undefined : result.score,
    assertions: isError ? undefined : (result.gradingResult?.componentResults ?? []).map(({ pass, score }) => ({ pass, score })),
    error: isError ? String(result.error).split('\n')[0] : undefined,
  };
}
