// Direct messages end to end: each VU holds a socket, sends over REST, and times how long the
// message takes to come back over its own socket (write, NOTIFY, listener, push). Messages
// stay in the conversations between seeded members (never the demo account).
import http from "k6/http";
import { check } from "k6";
import { Counter, Trend } from "k6/metrics";
import { setInterval, setTimeout, clearInterval } from "k6/timers";
import { WebSocket } from "k6/websockets";
import { authed, BASE_URL, signInAll } from "./lib/session.js";

const delivery = new Trend("message_delivery", true);
const lost = new Counter("messages_lost");
const P95 = Number(__ENV.P95_MS || 300);
const SEND_EVERY_MS = 2_000;
const HOLD_MS = Number(__ENV.HOLD_MS || 60_000);

export const options = {
  scenarios: {
    chatting: { executor: "per-vu-iterations", vus: Number(__ENV.VUS || 20), iterations: 1, maxDuration: "3m" },
  },
  thresholds: {
    message_delivery: [`p(95)<${P95}`],
    messages_lost: ["count==0"],
    "http_req_duration{name:send}": [`p(95)<${P95}`],
    http_req_failed: ["rate<0.01"],
  },
};

export const setup = () => ({ members: signInAll().filter((member) => member.username !== "demo") });

export default function ({ members }) {
  const me = members[(__VU - 1) % members.length];
  const to = members[__VU % members.length];
  const sentAt = new Map();
  const socket = new WebSocket(`${BASE_URL.replace(/^http/, "ws")}/api/v1/ws`, null,
    { headers: { Origin: "http://localhost:5173" } });

  socket.onopen = () => socket.send(JSON.stringify({ type: "auth", token: me.token }));
  socket.onmessage = (event) => {
    const frame = JSON.parse(event.data);
    if (frame.type === "ready") {
      const timer = setInterval(() => send(me, to, sentAt), SEND_EVERY_MS);
      setTimeout(() => {
        clearInterval(timer);
        // Whatever has not arrived a second after the last send is lost.
        setTimeout(() => {
          lost.add(sentAt.size);
          socket.close();
        }, 1_000);
      }, HOLD_MS);
    } else if (frame.type === "message" && sentAt.has(frame.message.body)) {
      delivery.add(Date.now() - sentAt.get(frame.message.body));
      sentAt.delete(frame.message.body);
    }
  };
  socket.onerror = (event) => console.error(`socket error for ${me.username}: ${event.error}`);
}

function send(me, to, sentAt) {
  const body = `carga ${__VU}-${Date.now()}-${Math.random().toString(36).slice(2, 8)}`;
  sentAt.set(body, Date.now());
  const response = http.post(`${BASE_URL}/api/v1/conversations`,
    JSON.stringify({ recipientId: to.id, body }), authed(me, "send"));
  check(response, { "send 201": (r) => r.status === 201 });
}
