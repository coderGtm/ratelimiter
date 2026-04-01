// Multi-IP traffic: simulates requests from different client IPs.
// 2 IPs send heavy traffic (exceeding per-IP limit), 3 IPs send normal traffic.
// Shows the per-IP layer blocking abusive IPs while others pass through.
import http from 'k6/http';

export const options = {
  scenarios: {
    // Abusive IPs — exceed the per-IP limit of 100/s
    abusive_ip_1: {
      executor: 'constant-arrival-rate',
      rate: 200,
      timeUnit: '1s',
      duration: '30s',
      preAllocatedVUs: 40,
      env: { CLIENT_IP: '10.0.1.100' },
      exec: 'ipRequest',
    },
    abusive_ip_2: {
      executor: 'constant-arrival-rate',
      rate: 200,
      timeUnit: '1s',
      duration: '30s',
      preAllocatedVUs: 40,
      env: { CLIENT_IP: '10.0.1.200' },
      exec: 'ipRequest',
    },
    // Normal IPs — stay under per-IP limit
    normal_ip_1: {
      executor: 'constant-arrival-rate',
      rate: 20,
      timeUnit: '1s',
      duration: '30s',
      preAllocatedVUs: 10,
      env: { CLIENT_IP: '192.168.1.10' },
      exec: 'ipRequest',
    },
    normal_ip_2: {
      executor: 'constant-arrival-rate',
      rate: 20,
      timeUnit: '1s',
      duration: '30s',
      preAllocatedVUs: 10,
      env: { CLIENT_IP: '192.168.1.20' },
      exec: 'ipRequest',
    },
    normal_ip_3: {
      executor: 'constant-arrival-rate',
      rate: 20,
      timeUnit: '1s',
      duration: '30s',
      preAllocatedVUs: 10,
      env: { CLIENT_IP: '192.168.1.30' },
      exec: 'ipRequest',
    },
  },
};

export function ipRequest() {
  http.get('http://localhost:8080/api/ping', {
    headers: { 'X-Forwarded-For': __ENV.CLIENT_IP },
  });
}
