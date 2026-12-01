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
  total: number;
}

function formatCents(cents: number): string {
  const dollars = Math.floor(cents / 100);
  const remainder = cents % 100;
  return `${dollars}.${String(remainder).padStart(2, "0")}`;
}

const path = process.argv[2];
if (!path) {
  console.error("usage: payments <path-to-json>");
  process.exit(1);
}

const payments = JSON.parse(readFileSync(path, "utf8")) as Payment[];
const settled = payments.filter((payment) => payment.status === "settled");

const byMerchant = new Map<string, MerchantTotal>();
for (const { merchant, amount_cents } of settled) {
  const entry = byMerchant.get(merchant) ?? { merchant, count: 0, total: 0 };
  entry.count += 1;
  entry.total += amount_cents;
  byMerchant.set(merchant, entry);
}

const top = [...byMerchant.values()]
  .sort((a, b) => b.total - a.total || (a.merchant < b.merchant ? -1 : a.merchant > b.merchant ? 1 : 0))
  .slice(0, 5);

for (const { merchant, count, total } of top) {
  console.log(`${merchant}\t${count}\t${formatCents(total)}`);
}

const grandTotal = settled.reduce((sum, payment) => sum + payment.amount_cents, 0);
console.log(`TOTAL\t${settled.length}\t${formatCents(grandTotal)}`);
