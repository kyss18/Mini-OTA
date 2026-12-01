// Small HTTP client for trying endpoints against a running backend.
const MAX_BODY = 20000;

export class HttpClient {
  constructor(baseUrl, allowRemote) {
    this.baseUrl = baseUrl;
    this.allowRemote = allowRemote;
    this.token = null;
    this.user = null;
  }

  guard() {
    const host = new URL(this.baseUrl).hostname;
    if (!this.allowRemote && !["localhost", "127.0.0.1", "::1", "[::1]"].includes(host))
      throw new Error(`Refusing to call ${this.baseUrl}: only localhost is allowed. Set MINI_OTA_ALLOW_REMOTE=1 to call a shared dev/staging server.`);
  }

  async login(email, password) {
    try {
      this.guard();
      const res = await fetch(`${this.baseUrl}/api/v1/auth/login`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ email, password }),
      });
      const json = await res.json().catch(() => null);
      const token = json?.data?.access_token;
      if (!res.ok || !token) return `Login failed (HTTP ${res.status}): ${JSON.stringify(json?.error ?? json)}`;
      this.token = token;
      this.user = json.data.user;
      return `Logged in as ${this.user?.email ?? email} (id ${this.user?.id}, hotelId ${this.user?.hotelId ?? "-"}). call_endpoint will now send this token.\nuser: ${JSON.stringify(this.user)}`;
    } catch (e) {
      return this.explain(e);
    }
  }

  async call({ method, path, query, body, headers = {}, auth = "session" }) {
    try {
      this.guard();
      const url = new URL(path.replace(/^https?:\/\/[^/]+/, ""), this.baseUrl + "/");
      for (const [k, v] of Object.entries(query || {})) url.searchParams.set(k, String(v));
      const h = { Accept: "application/json", ...headers };
      if (auth === "session") { if (this.token) h.Authorization = `Bearer ${this.token}`; }
      else if (auth && auth !== "none") h.Authorization = `Bearer ${auth}`;
      let payload;
      if (body !== undefined && body !== null) {
        payload = typeof body === "string" ? body : JSON.stringify(body);
        h["Content-Type"] = h["Content-Type"] || "application/json";
      }
      const t0 = Date.now();
      const res = await fetch(url, { method, headers: h, body: payload, redirect: "manual" });
      const ms = Date.now() - t0;
      const ct = res.headers.get("content-type") || "";
      let out;
      if (/json|text|xml|html/.test(ct) || !ct) {
        const raw = await res.text();
        try { out = JSON.stringify(JSON.parse(raw), null, 2); } catch { out = raw; }
      } else {
        out = `<${ct} body, ${(await res.arrayBuffer()).byteLength} bytes>`;
      }
      if (out.length > MAX_BODY) out = out.slice(0, MAX_BODY) + `\n…(truncated, ${out.length} chars total)`;
      const sentAuth = h.Authorization ? "Bearer token sent" : "no token sent";
      const hint = res.status === 401 ? "\nHint: 401 means a missing or expired token. Call `login` first." : res.status === 403 ? "\nHint: 403 means the user lacks the permission. Check `get_endpoint` for the required permission." : "";
      return `${method} ${url.pathname}${url.search} → HTTP ${res.status} (${ms} ms, ${sentAuth})${res.headers.get("location") ? `\nLocation: ${res.headers.get("location")}` : ""}\n\n${out}${hint}`;
    } catch (e) {
      return this.explain(e);
    }
  }

  explain(e) {
    const c = e.cause?.code || e.code;
    if (c === "ECONNREFUSED") return `Cannot reach ${this.baseUrl}: the backend is not running. Start it with \`./gradlew bootRun\` (needs MySQL + Redis), or set MINI_OTA_BASE_URL to a running server.`;
    return `Request failed: ${e.message}`;
  }
}
