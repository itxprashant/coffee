/**
 * Cloudflare Worker mirror for streamed.pk (API + embed pages).
 *
 * Deploy:
 *   npm create cloudflare@latest streamed-proxy -- --type=worker
 *   Replace src/index.js with this file, then: npx wrangler deploy
 *
 * Module settings: paste your worker URL (no trailing slash), e.g.
 *   https://streamed-proxy.example.workers.dev
 */

const STREAMED_ORIGIN = "https://streamed.pk";

export default {
  async fetch(request) {
    const url = new URL(request.url);

    if (request.method === "OPTIONS") {
      return cors(new Response(null, { status: 204 }));
    }

    if (url.pathname === "/" || url.pathname === "") {
      return cors(text("Streamed.pk proxy. Use /api/* or /embed?url=https://..."));
    }

    if (url.pathname === "/embed") {
      const target = url.searchParams.get("url");
      if (!target) {
        return cors(text("Missing ?url= parameter", 400));
      }
      return proxy(request, target);
    }

    if (url.pathname.startsWith("/api/")) {
      const target = `${STREAMED_ORIGIN}${url.pathname}${url.search}`;
      return proxy(request, target);
    }

    return cors(text("Not found. Use /api/* or /embed?url=", 404));
  },
};

async function proxy(request, targetUrl) {
  const headers = new Headers(request.headers);
  headers.delete("host");
  headers.set("User-Agent", "CoffeePitSport-Proxy/1.0");

  const init = {
    method: request.method,
    headers,
    redirect: "follow",
  };
  if (request.method !== "GET" && request.method !== "HEAD") {
    init.body = request.body;
  }

  const response = await fetch(targetUrl, init);
  const outHeaders = new Headers(response.headers);
  outHeaders.set("Access-Control-Allow-Origin", "*");
  outHeaders.delete("content-security-policy");
  outHeaders.delete("x-frame-options");

  return new Response(response.body, {
    status: response.status,
    statusText: response.statusText,
    headers: outHeaders,
  });
}

function text(body, status = 200) {
  return new Response(body, {
    status,
    headers: { "content-type": "text/plain; charset=utf-8" },
  });
}

function cors(response) {
  const headers = new Headers(response.headers);
  headers.set("Access-Control-Allow-Origin", "*");
  headers.set("Access-Control-Allow-Methods", "GET, HEAD, OPTIONS");
  headers.set("Access-Control-Allow-Headers", "*");
  return new Response(response.body, response);
}
