import { readFileSync } from "node:fs";

const limit = Number.parseInt(process.argv[2] ?? "", 10);
if (Number.isNaN(limit) || limit < 0) {
  console.error("usage: wordfreq <n> < text");
  process.exit(1);
}

const text = readFileSync(process.stdin.fd, "utf8");
const counts = new Map<string, number>();
for (const [match] of text.matchAll(/[a-z]{3,}/gi)) {
  const word = match.toLowerCase();
  counts.set(word, (counts.get(word) ?? 0) + 1);
}

const ranked = [...counts.entries()]
  .sort(([wordA, countA], [wordB, countB]) => countB - countA || (wordA < wordB ? -1 : 1))
  .slice(0, limit);

for (const [word, count] of ranked) {
  console.log(`${word} ${count}`);
}
