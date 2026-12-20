import http from "k6/http";
import { check, fail } from "k6";

// The fictional members of the local seed (db/seed/R__local_demo_data.sql). Never run these
// scripts against a database with real people in it.
export const BASE_URL = __ENV.BASE_URL || "http://localhost:8080";
export const PASSWORD = __ENV.WINT_PASSWORD || "wint-demo-2026";
export const MEMBERS = [
  "demo", "marinacosta", "rafaoliveira", "biasantos", "camilaferreira", "diegocarvalho",
  "jumartins", "larissagomes", "lucasalmeida", "phsouza", "thiagoribeiro",
];

/** Signs every seeded member in once (setup), so iterations measure the API, not bcrypt. */
export function signInAll() {
  return MEMBERS.map((username) => {
    const response = http.post(`${BASE_URL}/api/v1/auth/login`,
      JSON.stringify({ email: `${username}@wint.dev`, password: PASSWORD }),
      { headers: { "Content-Type": "application/json" }, tags: { name: "login" } });
    if (!check(response, { "login 200": (r) => r.status === 200 })) {
      fail(`Login failed for ${username} (${response.status}). Is the local seed loaded and rate limiting off?`);
    }
    const body = response.json();
    return { id: body.user.id, username, token: body.accessToken };
  });
}

export const pick = (items) => items[Math.floor(Math.random() * items.length)];

export function authed(member, name) {
  return { headers: { Authorization: `Bearer ${member.token}`, "Content-Type": "application/json" }, tags: { name } };
}
