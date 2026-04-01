// Multi-user traffic: 5 users each sending 50 req/s.
// Per-user limit (100/s default) should start blocking heavy users
// while lighter users remain unaffected.
// Shows the per-user layer in action on the Grafana dashboard.
import http from 'k6/http';
import { sleep } from 'k6';

const USERS = ['alice', 'bob', 'charlie', 'dave', 'eve'];

export const options = {
  scenarios: {
    // Alice and Bob are heavy users — they exceed per-user limit
    heavy_alice: {
      executor: 'constant-arrival-rate',
      rate: 150,
      timeUnit: '1s',
      duration: '30s',
      preAllocatedVUs: 30,
      env: { USER_ID: 'alice' },
      exec: 'userRequest',
    },
    heavy_bob: {
      executor: 'constant-arrival-rate',
      rate: 150,
      timeUnit: '1s',
      duration: '30s',
      preAllocatedVUs: 30,
      env: { USER_ID: 'bob' },
      exec: 'userRequest',
    },
    // Charlie, Dave, Eve are normal users — stay under limit
    normal_charlie: {
      executor: 'constant-arrival-rate',
      rate: 30,
      timeUnit: '1s',
      duration: '30s',
      preAllocatedVUs: 10,
      env: { USER_ID: 'charlie' },
      exec: 'userRequest',
    },
    normal_dave: {
      executor: 'constant-arrival-rate',
      rate: 30,
      timeUnit: '1s',
      duration: '30s',
      preAllocatedVUs: 10,
      env: { USER_ID: 'dave' },
      exec: 'userRequest',
    },
    normal_eve: {
      executor: 'constant-arrival-rate',
      rate: 30,
      timeUnit: '1s',
      duration: '30s',
      preAllocatedVUs: 10,
      env: { USER_ID: 'eve' },
      exec: 'userRequest',
    },
  },
};

export function userRequest() {
  http.get('http://localhost:8080/api/ping', {
    headers: { 'X-User-Id': __ENV.USER_ID },
  });
}
