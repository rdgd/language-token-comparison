import { readFileSync } from "node:fs";

type Status = "settled" | "pending" | "failed" | "refunded";

interface Payment {
  id: string;
  merchant: string;
  amount_cents: number;
  status: Status;
  created_at: string;
}

interface MerchantTotal {
  merchant: string;
  count: number;
  total: bigint;
}

function formatCents(cents: bigint): string {
  const dollars = cents / 100n;
  const remainder = cents % 100n;
  return `${dollars}.${remainder.toString().padStart(2, "0")}`;
}

const path = process.argv[2];
if (path === undefined) {
  console.error("usage: payments <path-to-json>");
  process.exit(1);
}

const payments: Payment[] = JSON.parse(readFileSync(path, "utf8"));
const byMerchant = new Map<string, MerchantTotal>();
let count = 0;
let total = 0n;

for (const payment of payments) {
  if (payment.status !== "settled") continue;
  const amount = BigInt(payment.amount_cents);
  const entry = byMerchant.get(payment.merchant) ?? { merchant: payment.merchant, count: 0, total: 0n };
  entry.count += 1;
  entry.total += amount;
  byMerchant.set(payment.merchant, entry);
  count += 1;
  total += amount;
}

const top = [...byMerchant.values()]
  .sort((a, b) => {
    if (a.total !== b.total) return a.total > b.total ? -1 : 1;
    return a.merchant < b.merchant ? -1 : a.merchant > b.merchant ? 1 : 0;
  })
  .slice(0, 5);

const lines = top.map((m) => `${m.merchant}\t${m.count}\t${formatCents(m.total)}`);
lines.push(`TOTAL\t${count}\t${formatCents(total)}`);
process.stdout.write(lines.join("\n") + "\n");
