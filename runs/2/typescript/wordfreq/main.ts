import { readFileSync } from "node:fs";

const limitArg = process.argv[2];
const limit = Number(limitArg);
if (limitArg === undefined || !Number.isInteger(limit) || limit < 0) {
  console.error("usage: wordfreq <n> < text");
  process.exit(1);
}

const text = readFileSync(0, "utf8");
const counts = new Map<string, number>();
for (const [match] of text.matchAll(/[A-Za-z]{3,}/g)) {
  const word = match.toLowerCase();
  counts.set(word, (counts.get(word) ?? 0) + 1);
}

const ranked = [...counts].sort(([wordA, countA], [wordB, countB]) => {
  if (countA !== countB) {
    return countB - countA;
  }
  return wordA < wordB ? -1 : wordA > wordB ? 1 : 0;
});

const output = ranked
  .slice(0, limit)
  .map(([word, count]) => `${word} ${count}\n`)
  .join("");
process.stdout.write(output);
