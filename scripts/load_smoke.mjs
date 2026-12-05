import { performance } from 'node:perf_hooks';

const baseURL = process.env.LOAD_BASE_URL || 'http://127.0.0.1:18080';
const target = new URL(baseURL);
if (!['localhost', '127.0.0.1', '[::1]'].includes(target.hostname) && process.env.LOAD_ALLOW_REMOTE !== 'true') {
  throw new Error('Remote load requires LOAD_ALLOW_REMOTE=true and an authorized test environment');
}
const concurrency = Number(process.env.LOAD_CONCURRENCY || 5);
const count = Number(process.env.LOAD_REQUESTS || 150);
const maxP95 = Number(process.env.LOAD_MAX_P95_MS || 2000);
if (!Number.isInteger(concurrency) || concurrency < 1 || concurrency > 20 || !Number.isInteger(count) || count < 1 || count > 1000) {
  throw new Error('Use 1–20 workers and 1–1000 requests');
}
let next = 0;
const times = [];
const errors = [];
const started = performance.now();
async function worker() {
  while (next < count) {
    const index = next++;
    const path = ['/api/health', '/api/tracks', '/api/sandbox/http/request'][index % 3];
    const start = performance.now();
    try {
      const response = await fetch(`${baseURL}${path}`, {
        ...(path.includes('/sandbox/') ? { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ method: 'GET', path: '/products', headers: {}, body: null }) } : {}),
        signal: AbortSignal.timeout(5000),
      });
      if (!response.ok) throw new Error(`HTTP ${response.status}`);
      const data = await response.json();
      if (path.includes('/sandbox/') && data.statusCode !== 200) throw new Error('Unexpected sandbox result');
    } catch (error) { errors.push({ index, path, error: error.message }); }
    times.push(performance.now() - start);
  }
}
await Promise.all(Array.from({ length: concurrency }, worker));
times.sort((a, b) => a - b);
const percentile = fraction => Math.round(times[Math.min(times.length - 1, Math.ceil(times.length * fraction) - 1)]);
const report = { requests: count, concurrency, durationMs: Math.round(performance.now() - started), p50Ms: percentile(.50), p95Ms: percentile(.95), p99Ms: percentile(.99), errors };
console.log(JSON.stringify(report, null, 2));
if (errors.length || report.p95Ms > maxP95) process.exitCode = 1;
