import { serve } from "@hono/node-server";
import { Hono } from "hono";

interface Link {
  code: string;
  url: string;
  hits: number;
}

const links = new Map<string, Link>();
let nextId = 1;

function parseUrl(body: unknown): string | undefined {
  if (typeof body !== "object" || body === null || Array.isArray(body)) {
    return undefined;
  }
  const url: unknown = (body as Record<string, unknown>).url;
  if (typeof url !== "string" || !/^https?:\/\//.test(url)) {
    return undefined;
  }
  return url;
}

const app = new Hono();

app.post("/shorten", async (c) => {
  let body: unknown;
  try {
    body = JSON.parse(await c.req.text());
  } catch {
    return c.json({ error: "invalid-json" }, 400);
  }
  const url = parseUrl(body);
  if (url === undefined) {
    return c.json({ error: "invalid-url" }, 400);
  }
  const code = (nextId++).toString(36);
  links.set(code, { code, url, hits: 0 });
  return c.json({ code, url }, 201);
});

app.get("/stats/:code", (c) => {
  const link = links.get(c.req.param("code"));
  if (link === undefined) {
    return c.notFound();
  }
  return c.json(link);
});

app.get("/:code", (c) => {
  const link = links.get(c.req.param("code"));
  if (link === undefined) {
    return c.notFound();
  }
  link.hits += 1;
  return c.redirect(link.url, 302);
});

app.notFound((c) => c.json({ error: "not-found" }, 404));

const port = Number(process.env.PORT ?? 3000);
serve({ fetch: app.fetch, port });
