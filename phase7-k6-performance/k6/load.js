// ============================================================================
// k6 LOAD TEST - ramps up concurrent users and enforces PERFORMANCE THRESHOLDS.
//
// This is the important one: thresholds turn performance into a PASS/FAIL quality gate.
// If the API is too slow or errors too much, `k6 run` exits non-zero (so CI fails).
//
// Run it (server started in another terminal):
//     k6 run k6/load.js
// ============================================================================

import http from 'k6/http';
import { check, sleep } from 'k6';
import { Trend, Rate } from 'k6/metrics';

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';

// Custom metrics (optional) - track a specific endpoint's timing/error rate.
const createTrend = new Trend('create_pizza_duration', true);
const createErrors = new Rate('create_pizza_errors');

export const options = {
  // STAGES: shape the load over time (ramp up, hold, ramp down).
  stages: [
    { duration: '10s', target: 20 },  // ramp from 0 -> 20 virtual users over 10s
    { duration: '20s', target: 20 },  // hold at 20 users for 20s (the "soak")
    { duration: '5s',  target: 0 },   // ramp down to 0
  ],

  // THRESHOLDS: the pass/fail rules. Breaching any of these fails the test (exit code != 0).
  thresholds: {
    http_req_failed:   ['rate<0.01'],                 // < 1% of requests may fail
    http_req_duration: ['p(95)<500', 'p(99)<1000'],   // 95% under 500ms, 99% under 1s
    checks:            ['rate>0.99'],                  // > 99% of checks must pass
    create_pizza_errors: ['rate<0.01'],
  },
};

export default function () {
  // Mixed, realistic traffic: mostly reads, some writes.
  const list = http.get(`${BASE_URL}/pizzas`);
  check(list, { 'list 200': (r) => r.status === 200 });

  const one = http.get(`${BASE_URL}/pizzas/1`);
  check(one, { 'get 200': (r) => r.status === 200 });

  const payload = JSON.stringify({ name: 'LoadTest', size: 'LARGE', price: 10.0 });
  const params = { headers: { 'Content-Type': 'application/json' } };
  const created = http.post(`${BASE_URL}/pizzas`, payload, params);

  const ok = check(created, { 'create 201': (r) => r.status === 201 });
  createTrend.add(created.timings.duration);
  createErrors.add(!ok);

  sleep(0.5);
}

