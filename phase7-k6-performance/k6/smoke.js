// ============================================================================
// k6 SMOKE TEST - the simplest possible performance check.
//
// Purpose: confirm the API works correctly under a TINY amount of load (1 user).
// You run a smoke test FIRST, before any heavier load test, to catch obvious breakage.
//
// Run it (with the server started in another terminal):
//     k6 run k6/smoke.js
// ============================================================================

import http from 'k6/http';
import { check, sleep } from 'k6';

// `options` configures HOW the test runs.
export const options = {
  vus: 1,             // "virtual users" - here just 1 concurrent user
  iterations: 5,      // run the default() function 5 times total
};

// The BASE_URL can be overridden:  k6 run -e BASE_URL=http://localhost:9090 k6/smoke.js
const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';

// The default exported function = one "iteration" performed by each virtual user.
export default function () {
  // 1) List pizzas
  const list = http.get(`${BASE_URL}/pizzas`);
  // `check` records pass/fail assertions (they do NOT stop the test, they're measured).
  check(list, {
    'GET /pizzas status is 200': (r) => r.status === 200,
    'GET /pizzas returns JSON array': (r) => Array.isArray(r.json()),
  });

  // 2) Get one pizza
  const one = http.get(`${BASE_URL}/pizzas/1`);
  check(one, {
    'GET /pizzas/1 status is 200': (r) => r.status === 200,
    'pizza name is Margherita': (r) => r.json('name') === 'Margherita',
  });

  sleep(1); // pause 1s between iterations to mimic a real user thinking
}

