import http from 'k6/http';
import { check, sleep } from 'k6';

const BASE_URL = 'http://127.0.0.1:3333';

export default function () {
    const response = http.get(`${BASE_URL}/api/quotes`);

    check(response, {
        'status is 200': (res) => res.status === 200,
        'quotes is a non-empty array': (res) => {
            try {
                const quotes = res.json('quotes');
                return Array.isArray(quotes) && quotes.length > 0;
            } catch {
                return false;
            }
        },
    });

    sleep(1);
}
