import { readFileSync } from "node:fs";

type Json = string | number | boolean | null | Json[] | { [key: string]: Json };

function collectLeaves(value: Json, path: string, leaves: [string, string][]): void {
  if (Array.isArray(value)) {
    if (value.length === 0) {
      leaves.push([path, "[]"]);
    }
    value.forEach((item, index) => collectLeaves(item, `${path}[${index}]`, leaves));
    return;
  }
  if (value !== null && typeof value === "object") {
    const entries = Object.entries(value);
    if (entries.length === 0) {
      leaves.push([path, "{}"]);
    }
    for (const [key, child] of entries) {
      collectLeaves(child, path === "" ? key : `${path}.${key}`, leaves);
    }
    return;
  }
  leaves.push([path, JSON.stringify(value)]);
}

const root = JSON.parse(readFileSync(0, "utf8")) as Json;
const leaves: [string, string][] = [];
collectLeaves(root, "", leaves);
leaves.sort(([a], [b]) => (a < b ? -1 : a > b ? 1 : 0));

process.stdout.write(leaves.map(([path, value]) => `${path} ${value}\n`).join(""));
