#!/usr/bin/env node
/**
 * run-master.js
 *
 * Maven-style Master Test Runner:
 * Runs all modules (or a specific tier/service) defined in `suite-manifest.json`
 * via Newman, chains exported environment state between modules, generates HTML
 * reports per module + consolidated JSON/console summary.
 *
 * Usage:
 *   node run-master.js --env dev --target all
 *   node run-master.js --env prod --target smoke
 *   node run-master.js --env dev --target regression
 *   node run-master.js --env dev --target user-registry
 *   node run-master.js --env dev --target 02-shop-service
 */

const fs = require('fs');
const path = require('path');
const { spawnSync } = require('child_process');

const args = process.argv.slice(2);
const getArg = (flag, fallback) => {
  const idx = args.indexOf(flag);
  return idx !== -1 && args[idx + 1] ? args[idx + 1] : fallback;
};

const envName = (getArg('--env', 'dev') || 'dev').toLowerCase();
const target = (getArg('--target', 'smoke') || 'smoke').toLowerCase();
const baseUrlOverride = getArg('--base-url', process.env.BASE_URL_OVERRIDE || '');
const userEmail = getArg('--user-email', process.env.USER_EMAIL || '');
const userPassword = getArg('--user-password', process.env.USER_PASSWORD || '');

if (!['dev', 'prod'].includes(envName)) {
  console.error(`ERROR: --env must be 'dev' or 'prod'. Got: ${envName}`);
  process.exit(1);
}

const baseDir = __dirname;
const manifest = JSON.parse(fs.readFileSync(path.join(baseDir, 'suite-manifest.json'), 'utf8'));
const envFile = path.join(baseDir, 'environments', `${envName}.postman_environment.json`);
const reportDir = path.join(baseDir, 'reports');
fs.mkdirSync(reportDir, { recursive: true });

let selectedModules = [];
if (target === 'all') {
  selectedModules = manifest.modules;
} else if (['smoke', 'regression', 'integration'].includes(target)) {
  selectedModules = manifest.modules.filter((m) => m.tier === target);
} else {
  selectedModules = manifest.modules.filter(
    (m) => m.id.toLowerCase() === target || m.alias.toLowerCase() === target
  );
}

if (selectedModules.length === 0) {
  console.error(`ERROR: Unknown --target '${target}'. Valid targets: all, smoke, regression, integration, or module id/alias (${manifest.modules.map((m) => m.alias).join(', ')})`);
  process.exit(1);
}

if (envName === 'prod') {
  const blocked = selectedModules.filter((m) => !m.prodAllowed);
  if (blocked.length > 0) {
    console.error(`SAFETY BLOCK: Production allows ONLY smoke tests! Blocked modules: ${blocked.map((m) => m.id).join(', ')}`);
    process.exit(1);
  }
}

const timestamp = new Date().toISOString().replace(/[:.]/g, '-').slice(0, 19);
const stateEnvFile = path.join(reportDir, `.tmp-${envName}-${timestamp}.env.json`);
fs.copyFileSync(envFile, stateEnvFile);

const results = [];
let overallExitCode = 0;
const newmanCmd = process.platform === 'win32' ? 'newman.cmd' : 'newman';

const sleepSync = (ms) => {
  if (ms > 0) Atomics.wait(new Int32Array(new SharedArrayBuffer(4)), 0, 0, ms);
};

for (let idx = 0; idx < selectedModules.length; idx++) {
  const mod = selectedModules[idx];
  const colPath = path.join(baseDir, mod.collection);
  const htmlReport = path.join(reportDir, `${envName}-${mod.id}-${timestamp}.html`);
  const jsonReport = path.join(reportDir, `${envName}-${mod.id}-${timestamp}.json`);

  console.log('\n====================================================================');
  console.log(`MODULE: ${mod.id} (${mod.tier.toUpperCase()}) -> ENV: ${envName}`);
  console.log('====================================================================');

  const newmanArgs = [
    'run',
    colPath,
    '-e',
    stateEnvFile,
    '--export-environment',
    stateEnvFile,
    '--reporters',
    'cli,htmlextra,json',
    '--reporter-htmlextra-export',
    htmlReport,
    '--reporter-json-export',
    jsonReport
  ];

  if (baseUrlOverride) newmanArgs.push('--env-var', `baseUrl=${baseUrlOverride}`);
  if (userEmail) newmanArgs.push('--env-var', `userEmail=${userEmail}`);
  if (userPassword) newmanArgs.push('--env-var', `userPassword=${userPassword}`);

  const startedAt = Date.now();
  const res = spawnSync(newmanCmd, newmanArgs, {
    stdio: 'inherit',
    shell: process.platform === 'win32'
  });
  const durationMs = Date.now() - startedAt;

  let requestsTotal = 0;
  let assertionsTotal = 0;
  let assertionsFailed = 0;
  let lastAuthRemaining = Infinity;
  let lastOtherRemaining = Infinity;
  let saw429 = false;
  if (fs.existsSync(jsonReport)) {
    try {
      const jr = JSON.parse(fs.readFileSync(jsonReport, 'utf8'));
      requestsTotal = jr.run?.stats?.requests?.total || 0;
      assertionsTotal = jr.run?.stats?.assertions?.total || 0;
      assertionsFailed = jr.run?.stats?.assertions?.failed || 0;
      for (const ex of (jr.run?.executions || [])) {
        const code = ex.response?.code;
        if (code === 429) saw429 = true;
        const hdr = (ex.response?.header || []).find(
          (h) => String(h.key || '').toLowerCase() === 'x-ratelimit-remaining'
        );
        const rem = hdr ? Number(hdr.value) : NaN;
        if (!Number.isNaN(rem)) {
          const urlPath = (ex.request?.url?.path || []).join('/');
          if (urlPath.startsWith('api/auth')) lastAuthRemaining = rem;
          else lastOtherRemaining = rem;
        }
      }
    } catch (_) {}
  }

  const passed = res.status === 0;
  if (!passed) overallExitCode = 1;

  results.push({
    module: mod.id,
    tier: mod.tier,
    status: passed ? 'PASS' : 'FAIL',
    requests: requestsTotal,
    assertions: assertionsTotal,
    failed: assertionsFailed,
    durationSec: (durationMs / 1000).toFixed(1),
    htmlReport: path.basename(htmlReport)
  });

  if (!passed && mod.tier === 'smoke' && target === 'all') {
    console.error('\n[GATE STOP] Smoke suite failed — halting downstream Regression/Integration suites.');
    break;
  }

  if (idx < selectedModules.length - 1 && (saw429 || lastAuthRemaining <= 2 || lastOtherRemaining <= 3)) {
    console.log(`\n[RATE-LIMIT PACING] Low Gateway quota detected (authRemaining=${lastAuthRemaining}, otherRemaining=${lastOtherRemaining}). Waiting 62s before next module...`);
    sleepSync(62000);
  }
}

try { fs.unlinkSync(stateEnvFile); } catch (_) {}

const summaryPath = path.join(reportDir, `${envName}-MASTER-SUMMARY-${timestamp}.json`);
fs.writeFileSync(summaryPath, JSON.stringify({ envName, target, timestamp, results }, null, 2));

console.log('\n==================== CONSOLIDATED TEST SUMMARY ====================');
console.table(results);
console.log(`Summary JSON saved: ${summaryPath}`);

process.exit(overallExitCode);
