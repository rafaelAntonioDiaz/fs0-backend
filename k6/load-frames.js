import http from 'k6/http';
import { check, sleep } from 'k6';
import { Trend, Rate } from 'k6/metrics';

const framesLatency = new Trend('frames_latency', true);
const framesOk = new Rate('frames_ok');

const ASSET_ID = __ENV.ASSET_ID || '00000000-0000-0000-0000-000000000002';
const TENANT_ID = __ENV.TENANT_ID || '00000000-0000-0000-0000-000000000001';
const EMAIL = __ENV.EMAIL || 'admin@fs0.local';
const PASSWORD = __ENV.PASSWORD || 'admin123';
const BASE = __ENV.BASE_URL || 'http://localhost:8080';
const WELLS = Number(__ENV.WELLS || '500');

export const options = {
    scenarios: {
        frames_load: {
            executor: 'constant-vus',
            vus: 10,
            duration: '30s',
        },
    },
    thresholds: {
        frames_latency: ['p(95)<3000'],  // CA-FS-G13: p95 <= 3s
        frames_ok: ['rate>0.99'],
        http_req_failed: ['rate<0.01'],
    },
};

export default function () {
    // Login
    const loginRes = http.post(
        `${BASE}/api/auth/login`,
        JSON.stringify({ email: EMAIL, password: PASSWORD, tenantId: TENANT_ID }),
        { headers: { 'Content-Type': 'application/json' } }
    );
    if (loginRes.status !== 200) {
        console.error(`Login failed: ${loginRes.status}`);
        return;
    }
    const token = JSON.parse(loginRes.body).accessToken;

    // GET /frames con skipSeries=true (carga inicial de geometría)
    const t0 = Date.now();
    const res = http.get(
        `${BASE}/api/visualization/frames?asset_id=${ASSET_ID}&skipSeries=true`,
        { headers: { Authorization: `Bearer ${token}` } }
    );
    const elapsed = Date.now() - t0;

    framesLatency.add(elapsed);
    const ok = res.status === 200;
    framesOk.add(ok);

    check(res, {
        'status 200': (r) => r.status === 200,
        'contains wells': (r) => {
            try {
                const j = JSON.parse(r.body);
                return j.geometry && j.geometry.nodes && j.geometry.nodes.length >= WELLS;
            } catch { return false; }
        },
    });

    sleep(0.5);
}

export function setup() {
    // 1. Login
    const loginRes = http.post(
        `${BASE}/api/auth/login`,
        JSON.stringify({ email: EMAIL, password: PASSWORD, tenantId: TENANT_ID }),
        { headers: { 'Content-Type': 'application/json' } }
    );
    const token = JSON.parse(loginRes.body).accessToken;

    // 2. Seed 500 wells
    console.log(`Seeding ${WELLS} wells...`);
    const seedRes = http.post(
        `${BASE}/api/dev/seed-wells?asset_id=${ASSET_ID}&count=${WELLS}`,
        null,
        { headers: { Authorization: `Bearer ${token}` } }
    );
    console.log(`Seed response: ${seedRes.status} ${seedRes.body}`);
    if (seedRes.status !== 200) {
        throw new Error(`Seed failed: ${seedRes.status} ${seedRes.body}`);
    }

    return { token };
}