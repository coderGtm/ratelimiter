// Burst traffic: slams 200 req/s for 5 seconds then goes quiet.
// Best demonstrates how TOKEN_BUCKET absorbs bursts better than LEAKY_BUCKET.
// Change the algorithm in application.yml and re-run to compare.
import http from 'k6/http';
import { sleep } from 'k6';

export const options = {
  scenarios: {
    burst: {
      executor: 'constant-arrival-rate',
      rate: 200,
      timeUnit: '1s',
      duration: '5s',
      preAllocatedVUs: 50,
    },
    quiet: {
      executor: 'constant-arrival-rate',
      rate: 5,
      timeUnit: '1s',
      duration: '25s',
      startTime: '5s',
      preAllocatedVUs: 5,
    },
  },
};

export default function () {
  http.get('http://localhost:8080/api/ping');
}
