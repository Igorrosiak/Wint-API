// Writes at a fixed rate: likes, comments, posts. Everything it creates is deleted again, so
// the local seed stays as it was.
import http from "k6/http";
import { check } from "k6";
import { authed, BASE_URL, pick, signInAll } from "./lib/session.js";

const P95 = Number(__ENV.P95_MS || 300);

export const options = {
  scenarios: {
    writing: {
      executor: "constant-arrival-rate",
      rate: Number(__ENV.RATE || 20),
      timeUnit: "1s",
      duration: __ENV.DURATION || "1m",
      preAllocatedVUs: 20,
      maxVUs: 100,
    },
  },
  thresholds: {
    http_req_failed: ["rate<0.01"],
    "http_req_duration{name:like}": [`p(95)<${P95}`],
    "http_req_duration{name:comment}": [`p(95)<${P95}`],
    "http_req_duration{name:publish}": [`p(95)<${P95}`],
    checks: ["rate>0.99"],
    dropped_iterations: ["count<10"],
  },
};

export function setup() {
  const members = signInAll();
  const posts = http.get(`${BASE_URL}/api/v1/posts?limit=50`, authed(members[0], "setup")).json("items");
  return { members, postIds: posts.map((post) => post.id) };
}

export default function ({ members, postIds }) {
  const me = pick(members);
  const roll = Math.random();
  if (roll < 0.6) {
    const postId = pick(postIds);
    check(http.put(`${BASE_URL}/api/v1/posts/${postId}/like`, null, authed(me, "like")),
      { "like 2xx": (r) => r.status < 300 });
    http.del(`${BASE_URL}/api/v1/posts/${postId}/like`, null, authed(me, "unlike"));
  } else if (roll < 0.9) {
    const postId = pick(postIds);
    const comment = http.post(`${BASE_URL}/api/v1/posts/${postId}/comments`,
      JSON.stringify({ content: "Comentário do teste de carga" }), authed(me, "comment"));
    if (check(comment, { "comment 201": (r) => r.status === 201 })) {
      http.del(`${BASE_URL}/api/v1/comments/${comment.json("id")}`, null, authed(me, "cleanup"));
    }
  } else {
    const post = http.post(`${BASE_URL}/api/v1/posts`,
      JSON.stringify({ content: "Post do teste de carga #k6" }), authed(me, "publish"));
    if (check(post, { "post 201": (r) => r.status === 201 })) {
      http.del(`${BASE_URL}/api/v1/posts/${post.json("id")}`, null, authed(me, "cleanup"));
    }
  }
}
