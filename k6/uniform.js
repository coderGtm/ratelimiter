// Steady uniform traffic: constant 20 req/s for 30 seconds.
// Use this as a baseline to see normal rate limiter behavior.
import http from 'k6/http';
import { sleep } from 'k6';

export const options = {
  scenarios: {
    uniform: {
      executor: 'constant-arrival-rate',
      rate: 20,
      timeUnit: '1s',
      duration: '30s',
      preAllocatedVUs: 10,
    },
  },
};

export default function () {
  http.get('http://localhost:8080/api/ping');
}
