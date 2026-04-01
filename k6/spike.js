// Spike traffic: normal load with a sudden 10x spike mid-way.
// Best demonstrates SLIDING_WINDOW behavior — it has no memory of the spike
// once the window resets, unlike token bucket which needs to refill.
import http from 'k6/http';
import { sleep } from 'k6';

export const options = {
  scenarios: {
    normal_before: {
      executor: 'constant-arrival-rate',
      rate: 20,
      timeUnit: '1s',
      duration: '15s',
      preAllocatedVUs: 10,
    },
    spike: {
      executor: 'constant-arrival-rate',
      rate: 500,
      timeUnit: '1s',
      duration: '5s',
      startTime: '15s',
      preAllocatedVUs: 100,
    },
    normal_after: {
      executor: 'constant-arrival-rate',
      rate: 20,
      timeUnit: '1s',
      duration: '20s',
      startTime: '20s',
      preAllocatedVUs: 10,
    },
  },
};

export default function () {
  http.get('http://localhost:8080/api/ping');
}
