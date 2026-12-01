import { serve } from "@hono/node-server";
import { Hono } from "hono";

interface Link {
  url: string;
  hits: number;
}

const links = new Map<string, Link>();
let counter = 0;

const app = new Hono();

app.post("/shorten", async (c) => {
  let body: unknown;
  try {
    body = JSON.parse(await c.req.text());
  } catch {
    return c.json({ error: "invalid-json" }, 400);
  }

  const url = typeof body === "object" && body !== null && !Array.isArray(body) ? (body as Record<string, unknown>).url : undefined;
  if (typeof url !== "string" || !/^https?:\/\//.test(url)) {
    return c.json({ error: "invalid-url" }, 400);
  }

  counter += 1;
  const code = counter.toString(36);
  links.set(code, { url, hits: 0 });
  return c.json({ code, url }, 201);
});

app.get("/stats/:code", (c) => {
  const code = c.req.param("code");
  const link = links.get(code);
  if (!link) {
    return c.json({ error: "not-found" }, 404);
  }
  return c.json({ code, url: link.url, hits: link.hits });
});

app.get("/:code", (c) => {
  const link = links.get(c.req.param("code"));
  if (!link) {
    return c.json({ error: "not-found" }, 404);
  }
  link.hits += 1;
  return c.redirect(link.url, 302);
});

app.notFound((c) => c.json({ error: "not-found" }, 404));

serve({ fetch: app.fetch, port: Number(process.env.PORT ?? 8080) });
