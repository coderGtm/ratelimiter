// Ramp traffic: linearly increases from 0 to 300 req/s over 60 seconds.
// Shows the exact threshold where the rate limiter starts blocking.
import http from 'k6/http';
import { sleep } from 'k6';

export const options = {
  scenarios: {
    ramp: {
      executor: 'ramping-arrival-rate',
      startRate: 0,
      timeUnit: '1s',
      stages: [
        { target: 300, duration: '60s' },
      ],
      preAllocatedVUs: 100,
    },
  },
};

export default function () {
  http.get('http://localhost:8080/api/ping');
}
