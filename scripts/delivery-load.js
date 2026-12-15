import { check } from 'k6';
import exec from 'k6/execution';
import http from 'k6/http';
import { Counter, Rate, Trend } from 'k6/metrics';

const api = (__ENV.API_BASE_URL || '').replace(/\/+$/, '');
const profile = __ENV.PROFILE || 'experiment';
const runId = __ENV.RUN_ID;
const operations = ['events_by_user', 'events_by_object', 'events_by_type'];
const stages = {
  warmup: { rate: 5, seconds: 15, offset: 0 },
  rate_15: { rate: 15, seconds: 45, offset: 15 },
  rate_30: { rate: 30, seconds: 45, offset: 60 },
  rate_50: { rate: 50, seconds: 60, offset: 105 },
};
const measuredStages = profile === 'smoke' ? { smoke: { rate: 1, seconds: 6, offset: 0 } } : stages;

if (!['smoke', 'experiment'].includes(profile)) {
  throw new Error('PROFILE must be smoke or experiment');
}

const requests = new Counter('event_reads');
const latency = new Trend('event_read_duration', true);
const failures = new Rate('event_read_failed');
const expectedSuccess = http.expectedStatuses(200);
const thresholds = { 'event_read_duration{phase:measurement}': ['avg>=0'] };

for (const stage of Object.keys(measuredStages)) {
  thresholds[`event_reads{scenario:${stage}}`] = ['count>0'];
  thresholds[`event_read_duration{scenario:${stage}}`] = ['avg>=0'];
  thresholds[`event_read_failed{scenario:${stage}}`] = [{
    threshold: 'rate<0.05',
    abortOnFail: true,
    delayAbortEval: `${measuredStages[stage].offset + 8}s`,
  }];
  thresholds[`dropped_iterations{scenario:${stage}}`] = ['count==0'];
}

export const options = {
  scenarios: Object.fromEntries(Object.entries(measuredStages).map(([name, stage]) => [name, {
    executor: 'constant-arrival-rate',
    rate: stage.rate,
    timeUnit: '1s',
    duration: `${stage.seconds}s`,
    startTime: `${stage.offset}s`,
    preAllocatedVUs: Math.max(3, Math.ceil(stage.rate * 0.8)),
    maxVUs: Math.max(3, stage.rate),
    gracefulStop: '5s',
    tags: { phase: name === 'warmup' ? 'warmup' : 'measurement' },
  }])),
  systemTags: ['scenario', 'name', 'status', 'method', 'expected_response', 'error_code'],
  tags: { testid: runId },
  thresholds,
  summaryTrendStats: ['avg', 'p(95)'],
};

function period() {
  const until = __ENV.EVENT_UNTIL ? Date.parse(__ENV.EVENT_UNTIL) : Date.now();
  const from = __ENV.EVENT_FROM ? Date.parse(__ENV.EVENT_FROM) : until - 14 * 86400000;
  if (!Number.isFinite(from) || !Number.isFinite(until) || from >= until || until - from > 31 * 86400000) {
    throw new Error('The event period must be valid and at most 31 days');
  }
  return `from=${encodeURIComponent(new Date(from).toISOString())}&until=${encodeURIComponent(new Date(until).toISOString())}&size=20`;
}

function requestParams(token, name) {
  return {
    headers: token ? { Cookie: `session_token=${token}` } : { 'Content-Type': 'application/json' },
    tags: { name },
    redirects: 0,
    timeout: '4s',
  };
}

function logout(token) {
  const response = http.post(`${api}/auth/logout`, null, requestParams(token, 'logout'));
  if (response.status !== 204) console.warn(`Logout returned HTTP ${response.status}`);
}

function readPage(path, token, name) {
  const params = requestParams(token, name);
  params.responseCallback = expectedSuccess;
  return http.get(`${api}${path}`, params);
}

function eventItems(response) {
  if (response.status !== 200) return [];
  try {
    const items = response.json('items');
    return Array.isArray(items) ? items : [];
  } catch {
    return [];
  }
}

export function setup() {
  if (!api || !runId || !__ENV.DELIVERY_TEST_EMAIL || !__ENV.DELIVERY_TEST_PASSWORD) {
    throw new Error('Set API_BASE_URL, RUN_ID, DELIVERY_TEST_EMAIL and DELIVERY_TEST_PASSWORD');
  }

  const query = period();
  const login = http.post(`${api}/auth/login`, JSON.stringify({
    email: __ENV.DELIVERY_TEST_EMAIL,
    password: __ENV.DELIVERY_TEST_PASSWORD,
  }), requestParams(null, 'login'));
  const token = login.cookies.session_token?.[0]?.value;
  if (login.status !== 200 || !token) throw new Error(`Test account login failed (HTTP ${login.status})`);

  try {
    const userId = login.json('userId');
    if (!userId) throw new Error('Test account login did not return a user ID');

    const userPath = `/admin/events/users/${encodeURIComponent(userId)}?${query}`;
    const typePath = `/admin/events/types/ORDER_CREATED?${query}`;
    const userEvents = eventItems(readPage(userPath, token, operations[0]));
    const objectPaths = [...new Set(userEvents.filter(event => event.objectType && event.objectId)
      .map(event => `/admin/events/objects/${encodeURIComponent(event.objectType)}/${encodeURIComponent(event.objectId)}?${query}`))];

    if (objectPaths.length === 0) throw new Error('Test account has no usable events in the selected period');
    for (const [path, name] of [[objectPaths[0], operations[1]], [typePath, operations[2]]]) {
      const response = readPage(path, token, name);
      if (eventItems(response).length === 0) throw new Error(`${name} preflight returned no events (HTTP ${response.status})`);
    }

    const settings = http.get(`${api}/admin/settings/scylla-consistency`, requestParams(token, 'scylla_consistency'));
    const consistency = settings.status === 200 ? settings.json('consistency') : 'unknown';
    console.log(JSON.stringify({ runId, profile, consistency, objectCount: objectPaths.length, startedAt: new Date().toISOString() }));
    return { token, userPath, typePath, objectPaths };
  } catch (error) {
    logout(token);
    throw error;
  }
}

export default function ({ token, userPath, typePath, objectPaths }) {
  const iteration = exec.scenario.iterationInTest;
  const objectIndex = Math.floor(iteration / operations.length) % objectPaths.length;
  const paths = [userPath, objectPaths[objectIndex], typePath];
  const index = iteration % operations.length;
  const response = readPage(paths[index], token, operations[index]);
  const success = check(response, { 'HTTP 200 with a non-empty event page': value => eventItems(value).length > 0 });
  requests.add(1);
  latency.add(response.timings.duration);
  failures.add(!success);
}

export function teardown({ token }) {
  logout(token);
}

export function handleSummary(data) {
  const metrics = data.metrics;
  const results = Object.entries(measuredStages).map(([stage, target]) => {
    const values = metric => metrics[`${metric}{scenario:${stage}}`]?.values ?? {};
    const completed = values('event_reads').count ?? 0;
    const duration = values('event_read_duration');
    return {
      stage,
      offsetSeconds: target.offset,
      durationSeconds: target.seconds,
      targetRequestsPerSecond: target.rate,
      completedRequests: completed,
      requestsPerSecond: completed / target.seconds,
      averageMs: duration.avg ?? null,
      p95Ms: duration['p(95)'] ?? null,
      failedRequests: values('event_read_failed').passes ?? 0,
      droppedIterations: values('dropped_iterations').count ?? 0,
    };
  });
  const summary = {
    runId,
    profile,
    completedAt: new Date().toISOString(),
    thresholdsPassed: Object.values(metrics).every(metric =>
      Object.values(metric.thresholds ?? {}).every(threshold => threshold.ok)),
    results,
  };
  const measured = results.filter(result => result.stage !== 'warmup');
  const measurementDuration = metrics['event_read_duration{phase:measurement}']?.values ?? {};
  const completedRequests = measured.reduce((total, result) => total + result.completedRequests, 0);
  const durationSeconds = measured.reduce((total, result) => total + result.durationSeconds, 0);
  summary.measurement = {
    durationSeconds,
    completedRequests,
    requestsPerSecond: completedRequests / durationSeconds,
    averageMs: measurementDuration.avg ?? null,
    p95Ms: measurementDuration['p(95)'] ?? null,
    failedRequests: measured.reduce((total, result) => total + result.failedRequests, 0),
    droppedIterations: measured.reduce((total, result) => total + result.droppedIterations, 0),
  };
  const json = `${JSON.stringify(summary, null, 2)}\n`;
  return __ENV.SUMMARY_FILE ? { stdout: json, [__ENV.SUMMARY_FILE]: json } : { stdout: json };
}
