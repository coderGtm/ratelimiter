// Full demo: authenticated users from different IPs hitting all 3 layers.
// Phase 1 (0-15s):  Normal traffic — everything passes
// Phase 2 (15-30s): Per-user abuse — alice from multiple IPs exceeds her user quota
// Phase 3 (30-45s): Per-IP abuse — single IP shared by many users exceeds IP quota
// Phase 4 (45-60s): Global flood — total traffic exceeds global limit
//
// Run this with Grafana open to see each layer light up in sequence.
import http from 'k6/http';

export const options = {
  scenarios: {

    // Phase 1: Normal traffic — all layers pass
    phase1_normal: {
      executor: 'constant-arrival-rate',
      rate: 20,
      timeUnit: '1s',
      duration: '15s',
      preAllocatedVUs: 10,
      exec: 'normalTraffic',
    },

    // Phase 2: Alice hammers from different IPs — per-user layer blocks her
    phase2_alice_ip1: {
      executor: 'constant-arrival-rate',
      rate: 80,
      timeUnit: '1s',
      duration: '15s',
      startTime: '15s',
      preAllocatedVUs: 20,
      env: { USER_ID: 'alice', CLIENT_IP: '10.0.1.1' },
      exec: 'identifiedRequest',
    },
    phase2_alice_ip2: {
      executor: 'constant-arrival-rate',
      rate: 80,
      timeUnit: '1s',
      duration: '15s',
      startTime: '15s',
      preAllocatedVUs: 20,
      env: { USER_ID: 'alice', CLIENT_IP: '10.0.2.1' },
      exec: 'identifiedRequest',
    },
    // Bob stays normal during phase 2 — should remain unblocked
    phase2_bob: {
      executor: 'constant-arrival-rate',
      rate: 20,
      timeUnit: '1s',
      duration: '15s',
      startTime: '15s',
      preAllocatedVUs: 10,
      env: { USER_ID: 'bob', CLIENT_IP: '10.0.3.1' },
      exec: 'identifiedRequest',
    },

    // Phase 3: Many users from same IP — per-IP layer blocks the IP
    phase3_shared_ip_user1: {
      executor: 'constant-arrival-rate',
      rate: 50,
      timeUnit: '1s',
      duration: '15s',
      startTime: '30s',
      preAllocatedVUs: 15,
      env: { USER_ID: 'charlie', CLIENT_IP: '172.16.0.1' },
      exec: 'identifiedRequest',
    },
    phase3_shared_ip_user2: {
      executor: 'constant-arrival-rate',
      rate: 50,
      timeUnit: '1s',
      duration: '15s',
      startTime: '30s',
      preAllocatedVUs: 15,
      env: { USER_ID: 'dave', CLIENT_IP: '172.16.0.1' },
      exec: 'identifiedRequest',
    },
    phase3_shared_ip_user3: {
      executor: 'constant-arrival-rate',
      rate: 50,
      timeUnit: '1s',
      duration: '15s',
      startTime: '30s',
      preAllocatedVUs: 15,
      env: { USER_ID: 'eve', CLIENT_IP: '172.16.0.1' },
      exec: 'identifiedRequest',
    },

    // Phase 4: Flood from everywhere — global layer kicks in
    phase4_flood_1: {
      executor: 'constant-arrival-rate',
      rate: 400,
      timeUnit: '1s',
      duration: '15s',
      startTime: '45s',
      preAllocatedVUs: 80,
      env: { CLIENT_IP: '10.100.1.1' },
      exec: 'anonFlood',
    },
    phase4_flood_2: {
      executor: 'constant-arrival-rate',
      rate: 400,
      timeUnit: '1s',
      duration: '15s',
      startTime: '45s',
      preAllocatedVUs: 80,
      env: { CLIENT_IP: '10.100.2.1' },
      exec: 'anonFlood',
    },
    phase4_flood_3: {
      executor: 'constant-arrival-rate',
      rate: 400,
      timeUnit: '1s',
      duration: '15s',
      startTime: '45s',
      preAllocatedVUs: 80,
      env: { CLIENT_IP: '10.100.3.1' },
      exec: 'anonFlood',
    },
  },
};

export function normalTraffic() {
  http.get('http://localhost:8080/api/ping');
}

export function identifiedRequest() {
  http.get('http://localhost:8080/api/ping', {
    headers: {
      'X-User-Id': __ENV.USER_ID,
      'X-Forwarded-For': __ENV.CLIENT_IP,
    },
  });
}

export function anonFlood() {
  http.get('http://localhost:8080/api/ping', {
    headers: { 'X-Forwarded-For': __ENV.CLIENT_IP },
  });
}
