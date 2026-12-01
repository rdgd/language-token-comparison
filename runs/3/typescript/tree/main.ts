import { readFileSync } from "node:fs";

type Json = string | number | boolean | null | Json[] | { [key: string]: Json };

function* leaves(value: Json, path: string): Generator<[string, string]> {
  if (Array.isArray(value)) {
    if (value.length === 0) {
      yield [path, "[]"];
      return;
    }
    for (const [index, item] of value.entries()) {
      yield* leaves(item, `${path}[${index}]`);
    }
  } else if (value !== null && typeof value === "object") {
    const entries = Object.entries(value);
    if (entries.length === 0) {
      yield [path, "{}"];
      return;
    }
    for (const [key, item] of entries) {
      yield* leaves(item, path === "" ? key : `${path}.${key}`);
    }
  } else {
    yield [path, JSON.stringify(value)];
  }
}

const document = JSON.parse(readFileSync(process.stdin.fd, "utf8")) as Json;
const lines = [...leaves(document, "")].sort(([a], [b]) => (a < b ? -1 : a > b ? 1 : 0));

for (const [path, value] of lines) {
  console.log(`${path} ${value}`);
}
