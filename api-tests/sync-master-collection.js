#!/usr/bin/env node
/**
 * sync-master-collection.js
 *
 * Works like Maven Parent pom.xml aggregator:
 * Reads `suite-manifest.json` + every child `services/*.postman_collection.json`
 * and builds the single main collection `dhondoo-api-tests.postman_collection.json`.
 *
 * Usage: node sync-master-collection.js
 */

const fs = require('fs');
const path = require('path');

const baseDir = __dirname;
const manifestPath = path.join(baseDir, 'suite-manifest.json');
const manifest = JSON.parse(fs.readFileSync(manifestPath, 'utf8'));

const smokeItems = [];
const regressionFolders = [];
const integrationItems = [];

for (const mod of manifest.modules) {
  const modPath = path.join(baseDir, mod.collection);
  if (!fs.existsSync(modPath)) {
    throw new Error(`Missing child collection: ${modPath}`);
  }
  const child = JSON.parse(fs.readFileSync(modPath, 'utf8'));

  if (mod.tier === 'smoke') {
    smokeItems.push(...(child.item || []));
  } else if (mod.tier === 'regression') {
    regressionFolders.push({
      name: child.info?.name || mod.folderName.split('/').pop(),
      description: child.info?.description || mod.description,
      item: child.item || []
    });
  } else if (mod.tier === 'integration') {
    integrationItems.push(...(child.item || []));
  }
}

const masterCollection = {
  info: {
    _postman_id: 'd100d000-aa11-44bb-88cc-000000000001',
    name: 'Dhondoo API Test Suite (Master Parent Collection)',
    description:
      'Auto-assembled Master Postman Collection from suite-manifest.json and services/*.postman_collection.json.\n\n' +
      'Structure:\n' +
      '1. 01_Smoke (Public APIs + Security Gates - safe on Dev & Prod)\n' +
      '2. 02_Regression (8 service branches: UserRegistry, Shop, Order, Billing, BusinessOps, Notification, Chat, SuperUser - Dev only)\n' +
      '3. 03_Integration (Chained cross-service E2E + Cleanup - Dev only)\n\n' +
      'To rebuild after editing a service JSON: node sync-master-collection.js',
    schema: 'https://schema.getpostman.com/json/collection/v2.1.0/collection.json'
  },
  event: [
    {
      listen: 'prerequest',
      script: {
        type: 'text/javascript',
        exec: [
          "const envName = pm.environment.get('envName') || '';",
          "const reqName = pm.info.requestName || '';",
          "if (envName.toLowerCase() === 'production' && !reqName.startsWith('[SMOKE]')) {",
          "    throw new Error('SAFETY BLOCK: Only [SMOKE] tests are permitted against production! Blocked: ' + reqName);",
          "}",
          "const waitUntil = Number(pm.environment.get('rateLimitWaitUntil') || 0);",
          "const now = Date.now();",
          "if (waitUntil > now) {",
          "    const waitMs = Math.min(waitUntil - now, 62000);",
          "    console.log('[RATE-LIMIT PACING] Waiting ' + Math.ceil(waitMs / 1000) + 's for Gateway rate window reset...');",
          "    pm.environment.unset('rateLimitWaitUntil');",
          "    setTimeout(function () {}, waitMs);",
          "}"
        ]
      }
    },
    {
      listen: 'test',
      script: {
        type: 'text/javascript',
        exec: [
          "const remainingHeader = pm.response.headers.get('X-RateLimit-Remaining');",
          "const remaining = remainingHeader !== undefined && remainingHeader !== null ? Number(remainingHeader) : NaN;",
          "if (pm.response.code === 429) {",
          "    const retryHeader = Number(pm.response.headers.get('Retry-After') || 60);",
          "    pm.environment.set('rateLimitWaitUntil', String(Date.now() + ((retryHeader + 1) * 1000)));",
          "} else if (!Number.isNaN(remaining) && remaining <= 0) {",
          "    pm.environment.set('rateLimitWaitUntil', String(Date.now() + 61000));",
          "}"
        ]
      }
    }
  ],
  item: [
    {
      name: '01_Smoke',
      description: '40 read-only public APIs & security gate checks (safe on Dev & Prod).',
      item: smokeItems
    },
    {
      name: '02_Regression',
      description: 'Service-by-service CRUD & contract regression tests across all 8 backend microservices (Dev only).',
      item: regressionFolders
    },
    {
      name: '03_Integration',
      description: 'End-to-end cross-service integration workflow + cleanup (Dev only).',
      item: integrationItems
    }
  ]
};

const outPath = path.join(baseDir, manifest.masterCollection);
fs.writeFileSync(outPath, JSON.stringify(masterCollection, null, 2) + '\n', 'utf8');

const countRequests = (items) =>
  items.reduce((acc, item) => acc + (Array.isArray(item.item) ? countRequests(item.item) : 1), 0);

console.log(`Synced master collection: ${manifest.masterCollection}`);
console.log(`  01_Smoke:       ${countRequests(smokeItems)} requests`);
console.log(`  02_Regression:  ${countRequests(regressionFolders)} requests across ${regressionFolders.length} service branches`);
console.log(`  03_Integration: ${countRequests(integrationItems)} requests`);
console.log(`  TOTAL:          ${countRequests(masterCollection.item)} requests`);
