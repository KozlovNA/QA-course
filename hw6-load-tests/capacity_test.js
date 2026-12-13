import http from 'k6/http';
import { check } from 'k6';
import execution from 'k6/execution';

const BASE_URL = 'http://127.0.0.1:3333';
const JSON_HEADERS = { 'Content-Type': 'application/json' };
const TARGET_RPS = [50, 150, 250, 350, 500];
const PLATEAU_SECONDS = 20;
const RAMP_SECONDS = 1;
const REQUESTS_PER_ITERATION = 2;

export const options = {
    scenarios: {
        read: arrivalRateScenario('readTraffic', 80, 120),
        write: arrivalRateScenario('writeTraffic', 20, 80),
    },
    thresholds: {
        http_req_duration: ['p(95)<150', 'p(99)<300'],
        http_req_failed: ['rate<0.01'],
        checks: ['rate>0.99'],
    },
};

function arrivalRateScenario(exec, percent, preAllocatedVUs) {
    const rates = TARGET_RPS.map((rps) => rps * percent / 100 / REQUESTS_PER_ITERATION);
    return {
        executor: 'ramping-arrival-rate',
        exec,
        startRate: rates[0],
        timeUnit: '1s',
        preAllocatedVUs,
        gracefulStop: '5s',
        stages: rates.flatMap((target) => [
            { duration: `${RAMP_SECONDS}s`, target },
            { duration: `${PLATEAU_SECONDS}s`, target },
        ]),
    };
}

function tagCurrentStage() {
    const elapsedSeconds = (Date.now() - execution.scenario.startTime) / 1000;
    const stageSeconds = RAMP_SECONDS + PLATEAU_SECONDS;
    const stageIndex = Math.floor(elapsedSeconds / stageSeconds);
    const isPlateau = elapsedSeconds % stageSeconds >= RAMP_SECONDS;
    const target = TARGET_RPS[stageIndex];
    execution.vu.metrics.tags.target_rps = isPlateau && target ? String(target) : 'ramp';
}

function readJson(response) {
    try {
        return response.json();
    } catch {
        return null;
    }
}

function randomInt(min, max) {
    return min + Math.floor(Math.random() * (max - min + 1));
}

export function setup() {
    const username = `k6_${Date.now()}_${Math.floor(Math.random() * 1000000)}`;
    const credentials = JSON.stringify({
        username,
        password: 'local-k6-test-password',
    });

    const registration = http.post(`${BASE_URL}/api/users`, credentials, {
        headers: JSON_HEADERS,
        tags: { name: 'POST /api/users' },
    });
    const user = readJson(registration);

    if (!check(registration, {
        'registration returns 201': (res) => res.status === 201,
        'registration returns the new user': () =>
            user?.username === username && Number.isInteger(user.id) && user.id > 0,
    })) {
        throw new Error(`Registration failed (HTTP ${registration.status})`);
    }

    const login = http.post(`${BASE_URL}/api/users/token/login`, credentials, {
        headers: JSON_HEADERS,
        tags: { name: 'POST /api/users/token/login' },
    });
    const token = readJson(login)?.token;

    if (!check(login, {
        'login returns 200': (res) => res.status === 200,
        'login returns a non-empty token': () =>
            typeof token === 'string' && token.length > 0,
    })) {
        throw new Error(`Login failed (HTTP ${login.status})`);
    }

    return { token };
}

export function readTraffic({ token }) {
    tagCurrentStage();

    const quotesResponse = http.get(`${BASE_URL}/api/quotes`, {
        tags: { name: 'GET /api/quotes' },
    });
    const quotes = readJson(quotesResponse)?.quotes;

    check(quotesResponse, {
        'quotes returns 200': (res) => res.status === 200,
        'quotes is a non-empty array': () => Array.isArray(quotes) && quotes.length > 0,
    });

    const ratingsResponse = http.get(`${BASE_URL}/api/ratings`, {
        headers: { Authorization: `Token ${token}` },
        tags: { name: 'GET /api/ratings' },
    });
    const ratings = readJson(ratingsResponse)?.ratings;

    check(ratingsResponse, {
        'ratings returns 200': (res) => res.status === 200,
        'ratings is an array': () => Array.isArray(ratings),
    });
}

export function writeTraffic({ token }) {
    tagCurrentStage();

    const headers = { ...JSON_HEADERS, Authorization: `Token ${token}` };
    const restrictions = {
        maxCaloriesPerSlice: randomInt(400, 1200),
        mustBeVegetarian: Math.random() < 0.5,
        minNumberOfToppings: 2,
        maxNumberOfToppings: randomInt(2, 6),
    };

    const pizzaResponse = http.post(`${BASE_URL}/api/pizza`, JSON.stringify(restrictions), {
        headers,
        tags: { name: 'POST /api/pizza' },
    });
    const pizzaId = readJson(pizzaResponse)?.pizza?.id;

    if (!check(pizzaResponse, {
        'pizza returns 200': (res) => res.status === 200,
        'pizza has a valid id': () => Number.isInteger(pizzaId) && pizzaId > 0,
    })) {
        return;
    }

    const stars = randomInt(1, 5);
    const ratingResponse = http.post(`${BASE_URL}/api/ratings`, JSON.stringify({
        pizza_id: pizzaId,
        stars,
    }), {
        headers,
        tags: { name: 'POST /api/ratings' },
    });
    const rating = readJson(ratingResponse);

    check(ratingResponse, {
        'rating creation returns 201': (res) => res.status === 201,
        'rating contains the requested pizza and stars': () =>
            rating?.pizza_id === pizzaId && rating.stars === stars &&
            Number.isInteger(rating.id) && rating.id > 0,
    });
}
