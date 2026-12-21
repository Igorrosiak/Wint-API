// Read-heavy traffic, the shape of a social network: feed, explore, profiles, badges.
// docker run --rm -i --network host grafana/k6:2.4.0 run - < load/read-mix.js   (see docs/performance.md)
import http from "k6/http";
import { check, sleep } from "k6";
import { authed, BASE_URL, pick, signInAll } from "./lib/session.js";

const P95 = Number(__ENV.P95_MS || 300);

export const options = {
  scenarios: {
    browsing: {
      executor: "ramping-vus",
      startVUs: 0,
      stages: [
        { duration: __ENV.RAMP || "30s", target: Number(__ENV.VUS || 50) },
        { duration: __ENV.HOLD || "1m", target: Number(__ENV.VUS || 50) },
        { duration: "10s", target: 0 },
      ],
    },
  },
  thresholds: {
    http_req_failed: ["rate<0.01"],
    "http_req_duration{name:feed}": [`p(95)<${P95}`],
    "http_req_duration{name:explore}": [`p(95)<${P95}`],
    "http_req_duration{name:profile}": [`p(95)<${P95}`],
    "http_req_duration{name:profile-posts}": [`p(95)<${P95}`],
    "http_req_duration{name:badges}": [`p(95)<${P95}`],
    "http_req_duration{name:inbox}": [`p(95)<${P95}`],
    "http_req_duration{name:trending}": [`p(95)<${P95}`],
    checks: ["rate>0.99"],
  },
};

export const setup = () => ({ members: signInAll() });

export default function ({ members }) {
  const me = pick(members);
  const other = pick(members);
  const ok = (r) => r.status === 200;

  const feed = http.get(`${BASE_URL}/api/v1/feed?limit=20`, authed(me, "feed"));
  check(feed, { "feed 200": ok });
  check(http.get(`${BASE_URL}/api/v1/posts?limit=20`, authed(me, "explore")), { "explore 200": ok });
  check(http.get(`${BASE_URL}/api/v1/hashtags/trending`, authed(me, "trending")), { "trending 200": ok });
  sleep(Math.random());

  check(http.get(`${BASE_URL}/api/v1/users/${other.username}`, authed(me, "profile")), { "profile 200": ok });
  check(http.get(`${BASE_URL}/api/v1/users/${other.id}/posts?limit=10`, authed(me, "profile-posts")), { "posts 200": ok });
  http.batch([
    ["GET", `${BASE_URL}/api/v1/notifications/unread-count`, null, authed(me, "badges")],
    ["GET", `${BASE_URL}/api/v1/conversations/unread-count`, null, authed(me, "badges")],
  ]).forEach((r) => check(r, { "badge 200": ok }));
  check(http.get(`${BASE_URL}/api/v1/conversations?limit=20`, authed(me, "inbox")), { "inbox 200": ok });
  sleep(1 + Math.random() * 2);
}
