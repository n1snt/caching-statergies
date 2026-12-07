import { check, sleep } from 'k6';
import { scenario } from 'k6/execution';
import http from 'k6/http';

const usersUrl = `${(__ENV.BASE_URL || 'http://localhost:8080').replace(/\/$/, '')}/api/users`;
const success = http.expectedStatuses({ min: 200, max: 299 });
const pendingRead = http.expectedStatuses(200, 404);
const pendingDelete = http.expectedStatuses(204, 409);
const notFound = http.expectedStatuses(404);

export const options = {
  vus: 10,
  duration: '30s',
  thresholds: {
    checks: ['rate>0.99'],
    http_req_failed: ['rate<0.01'],
  },
};

export function setup() {
  // Leave room for per-iteration IDs while staying within JavaScript's safe integer range.
  return Math.floor(Date.now() / 1000) * 1_000_000;
}

function request(method, path, label, body, responseCallback = success) {
  return http.request(method, `${usersUrl}/${path}`, body ? JSON.stringify(body) : null, {
    headers: { 'Content-Type': 'application/json' },
    tags: { name: label },
    responseCallback,
    timeout: '5s',
  });
}

function hasName(response, label, status, name) {
  return check(response, {
    [label]: (res) => res.status === status && res.json('name') === name,
  });
}

function waitUntilReady(send, pendingStatus) {
  // The write-behind record may still be queued when the next request arrives.
  for (let attempt = 0; attempt < 20; attempt += 1) {
    const response = send();
    if (response.status !== pendingStatus || attempt === 19) {
      return response;
    }
    sleep(0.1);
  }
}

export default function (firstId) {
  const throughId = firstId + scenario.iterationInTest * 2;
  const behindId = throughId + 1;
  const original = 'k6 original';
  const updated = 'k6 updated';

  const through = request('POST', 'write_through', 'write-through', { id: throughId, name: original });
  if (hasName(through, 'write-through created user', 201, original)) {
    hasName(request('GET', `cache_aside/${throughId}`, 'cache-aside hit'), 'cache-aside hit', 200, original);
    hasName(request('GET', `no_cache/${throughId}`, 'uncached read'), 'uncached database read', 200, original);

    // An update evicts the cache key, so the next read exercises the miss path.
    hasName(request('PUT', throughId, 'update user', { name: updated }), 'updated user', 200, updated);
    hasName(request('GET', `read_through/${throughId}`, 'read-through miss'), 'read-through miss', 200, updated);
    hasName(request('GET', `read_through/${throughId}`, 'read-through hit'), 'read-through hit', 200, updated);

    hasName(request('PUT', throughId, 'update user', { name: original }), 'updated user again', 200, original);
    hasName(request('GET', `cache_aside/${throughId}`, 'cache-aside miss'), 'cache-aside miss', 200, original);

    check(request('DELETE', throughId, 'delete user'), { 'deleted write-through user': (res) => res.status === 204 });
    const deleted = request('GET', `cache_aside/${throughId}`, 'read after delete', null, notFound);
    check(deleted, { 'deleted user absent from cache and database': (res) => res.status === 404 });
  }

  const behind = request('POST', 'write_behind', 'write-behind', { id: behindId, name: original });
  if (hasName(behind, 'write-behind accepted user', 202, original)) {
    hasName(request('GET', `cache_aside/${behindId}`, 'cache-aside hit'), 'queued user visible in cache', 200, original);
    const persisted = waitUntilReady(
      () => request('GET', `no_cache/${behindId}`, 'write-behind persistence check', null, pendingRead),
      404,
    );
    hasName(persisted, 'queued user persisted to PostgreSQL', 200, original);

    const deleted = waitUntilReady(
      () => request('DELETE', behindId, 'delete queued user', null, pendingDelete),
      409,
    );
    check(deleted, { 'deleted write-behind user': (res) => res.status === 204 });
  }

  sleep(0.2);
}
