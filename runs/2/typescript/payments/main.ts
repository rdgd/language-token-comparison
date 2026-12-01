import { readFileSync } from "node:fs";

type PaymentStatus = "settled" | "pending" | "failed" | "refunded";

interface Payment {
  id: string;
  merchant: string;
  amount_cents: number;
  status: PaymentStatus;
  created_at: string;
}

interface MerchantTotal {
  merchant: string;
  count: number;
  totalCents: bigint;
}

function formatDollars(cents: bigint): string {
  const dollars = cents / 100n;
  const remainder = (cents % 100n).toString().padStart(2, "0");
  return `${dollars}.${remainder}`;
}

function compareMerchantTotals(a: MerchantTotal, b: MerchantTotal): number {
  if (a.totalCents !== b.totalCents) {
    return a.totalCents > b.totalCents ? -1 : 1;
  }
  if (a.merchant === b.merchant) {
    return 0;
  }
  return a.merchant < b.merchant ? -1 : 1;
}

const path = process.argv[2];
if (path === undefined) {
  console.error("usage: payments <path-to-json>");
  process.exit(1);
}

const payments = JSON.parse(readFileSync(path, "utf8")) as Payment[];
const settled = payments.filter((payment) => payment.status === "settled");

const byMerchant = new Map<string, MerchantTotal>();
for (const { merchant, amount_cents } of settled) {
  const entry = byMerchant.get(merchant) ?? { merchant, count: 0, totalCents: 0n };
  entry.count += 1;
  entry.totalCents += BigInt(amount_cents);
  byMerchant.set(merchant, entry);
}

const top = [...byMerchant.values()].sort(compareMerchantTotals).slice(0, 5);
const lines = top.map(({ merchant, count, totalCents }) => `${merchant}\t${count}\t${formatDollars(totalCents)}`);

const grandTotal = settled.reduce((sum, payment) => sum + BigInt(payment.amount_cents), 0n);
lines.push(`TOTAL\t${settled.length}\t${formatDollars(grandTotal)}`);

process.stdout.write(lines.map((line) => `${line}\n`).join(""));
