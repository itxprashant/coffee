#!/usr/bin/env node
/**
 * Streamed.pk gateway: API proxy, HLS resolve + relay (via hls-resolver), optional embed proxy.
 * Listens on PORT (default 8083).
 */

const http = require("http");
const { URL } = require("url");

const PORT = Number(process.env.PORT || 8083);
const STREAMED_ORIGIN = "https://streamed.pk";
const RESOLVER_URL = (process.env.RESOLVER_URL || "http://127.0.0.1:8084").replace(/\/$/, "");
const PUBLIC_BASE = (process.env.PUBLIC_BASE || "").replace(/\/$/, "");

const server = http.createServer(async (req, res) => {
  try {
    const url = new URL(req.url || "/", `http://127.0.0.1:${PORT}`);

    if (req.method === "OPTIONS") {
      return send(res, 204, "", { cors: true });
    }

    if (url.pathname === "/" || url.pathname === "") {
      return send(
        res,
        200,
        "Streamed.pk gateway. Routes: /api/* (streamed.pk), POST /api/stream (HLS resolve), GET /api/hls (HLS relay), /embed?url=",
      );
    }

    if (url.pathname === "/api/stream" && req.method === "POST") {
      return forwardStreamResolve(req, res);
    }

    if (url.pathname === "/api/hls") {
      return forwardRaw(req, res, `${RESOLVER_URL}/api/hls${url.search}`);
    }

    if (url.pathname === "/embed") {
      const target = url.searchParams.get("url");
      if (!target) {
        return send(res, 400, "Missing ?url= parameter");
      }
      return proxy(req, res, target);
    }

    if (url.pathname.startsWith("/api/")) {
      const target = `${STREAMED_ORIGIN}${url.pathname}${url.search}`;
      return proxy(req, res, target);
    }

    return send(res, 404, "Not found. Use /api/*, POST /api/stream, GET /api/hls, or /embed?url=");
  } catch (err) {
    console.error(err);
    send(res, 502, `Proxy error: ${err.message || err}`);
  }
});

async function forwardStreamResolve(req, res) {
  const body = await readBody(req);
  const upstream = await fetch(`${RESOLVER_URL}/api/stream`, {
    method: "POST",
    headers: {
      "content-type": "application/json",
      accept: "application/json",
      "user-agent": "CoffeeSportsStream-Gateway/1.0",
    },
    body,
  });

  const text = await upstream.text();
  let payload;
  try {
    payload = JSON.parse(text);
  } catch {
    res.writeHead(upstream.status, { "content-type": "application/json" });
    res.end(text);
    return;
  }

  if (payload.ok && payload.relay && PUBLIC_BASE) {
    try {
      const relay = new URL(payload.relay);
      payload.relay = `${PUBLIC_BASE}/api/hls${relay.search}`;
    } catch {
      // keep upstream relay URL
    }
  }

  res.writeHead(upstream.status, {
    "content-type": "application/json",
    "access-control-allow-origin": "*",
    "access-control-allow-methods": "GET, HEAD, POST, OPTIONS",
    "access-control-allow-headers": "*",
  });
  res.end(JSON.stringify(payload));
}

async function forwardRaw(req, res, targetUrl) {
  const headers = {
    accept: req.headers.accept || "*/*",
    "user-agent": req.headers["user-agent"] || "CoffeeSportsStream-Gateway/1.0",
  };
  if (req.headers.range) headers.range = req.headers.range;

  const upstream = await fetch(targetUrl, {
    method: req.method,
    headers,
  });

  const outHeaders = {
    "access-control-allow-origin": "*",
    "access-control-allow-methods": "GET, HEAD, OPTIONS",
    "access-control-allow-headers": "*",
  };
  upstream.headers.forEach((value, key) => {
    const lower = key.toLowerCase();
    if (lower === "transfer-encoding") return;
    outHeaders[key] = value;
  });

  const body = Buffer.from(await upstream.arrayBuffer());
  if (!outHeaders["content-length"]) {
    outHeaders["content-length"] = String(body.length);
  }
  res.writeHead(upstream.status, upstream.statusText, outHeaders);
  res.end(body);
}

async function proxy(req, res, targetUrl) {
  const upstream = await fetch(targetUrl, {
    method: req.method,
    headers: {
      "user-agent": "CoffeeSportsStream-Gateway/1.0",
      accept: req.headers.accept || "*/*",
    },
    redirect: "follow",
  });

  const body = Buffer.from(await upstream.arrayBuffer());
  const outHeaders = {
    "access-control-allow-origin": "*",
    "access-control-allow-methods": "GET, HEAD, OPTIONS",
    "access-control-allow-headers": "*",
    "content-length": String(body.length),
  };
  upstream.headers.forEach((value, key) => {
    const lower = key.toLowerCase();
    if (lower === "content-security-policy" || lower === "x-frame-options") return;
    if (lower === "transfer-encoding" || lower === "content-length" || lower === "content-encoding") return;
    outHeaders[key] = value;
  });
  res.writeHead(upstream.status, upstream.statusText, outHeaders);
  res.end(body);
}

function readBody(req) {
  return new Promise((resolve, reject) => {
    const chunks = [];
    req.on("data", (chunk) => chunks.push(chunk));
    req.on("end", () => resolve(Buffer.concat(chunks)));
    req.on("error", reject);
  });
}

function send(res, status, body, opts = {}) {
  const headers = { "content-type": "text/plain; charset=utf-8" };
  if (opts.cors) {
    headers["access-control-allow-origin"] = "*";
    headers["access-control-allow-methods"] = "GET, HEAD, POST, OPTIONS";
    headers["access-control-allow-headers"] = "*";
  }
  res.writeHead(status, headers);
  res.end(body);
}

server.listen(PORT, "0.0.0.0", () => {
  console.log(`streamed-proxy listening on 0.0.0.0:${PORT} (resolver ${RESOLVER_URL})`);
});
