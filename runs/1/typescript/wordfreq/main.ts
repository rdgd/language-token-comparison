import { readFileSync } from "node:fs";

const n = Number.parseInt(process.argv[2] ?? "", 10);
if (Number.isNaN(n) || n < 0) {
  console.error("usage: wordfreq <n> < text");
  process.exit(1);
}

const text = readFileSync(0, "utf8");
const counts = new Map<string, number>();

for (const [match] of text.matchAll(/[a-z]+/gi)) {
  if (match.length < 3) continue;
  const word = match.toLowerCase();
  counts.set(word, (counts.get(word) ?? 0) + 1);
}

const top = [...counts]
  .sort(([wordA, countA], [wordB, countB]) => countB - countA || (wordA < wordB ? -1 : wordA > wordB ? 1 : 0))
  .slice(0, n);

process.stdout.write(top.map(([word, count]) => `${word} ${count}\n`).join(""));
