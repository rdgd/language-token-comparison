import { createInterface } from "node:readline";

type LedgerError =
  | "unknown-command"
  | "invalid-amount"
  | "account-exists"
  | "unknown-account"
  | "same-account"
  | "insufficient-funds";

type Result = { ok: true; output: string } | { ok: false; error: LedgerError };

const ARITY: Record<string, number> = {
  open: 1,
  deposit: 2,
  withdraw: 2,
  transfer: 3,
  balance: 1,
};

const AMOUNT_PATTERN = /^[1-9][0-9]{0,11}$/;

const ok = (output = "ok"): Result => ({ ok: true, output });
const fail = (error: LedgerError): Result => ({ ok: false, error });

class Ledger {
  private readonly balances = new Map<string, bigint>();

  execute(command: string, args: string[]): Result {
    if (!Object.hasOwn(ARITY, command) || ARITY[command] !== args.length) {
      return fail("unknown-command");
    }

    switch (command) {
      case "open":
        return this.open(args[0]);
      case "deposit":
        return this.deposit(args[0], args[1]);
      case "withdraw":
        return this.withdraw(args[0], args[1]);
      case "transfer":
        return this.transfer(args[0], args[1], args[2]);
      default:
        return this.balance(args[0]);
    }
  }

  private open(account: string): Result {
    if (this.balances.has(account)) {
      return fail("account-exists");
    }
    this.balances.set(account, 0n);
    return ok();
  }

  private deposit(account: string, rawAmount: string): Result {
    const amount = parseAmount(rawAmount);
    if (amount === undefined) return fail("invalid-amount");
    const balance = this.balances.get(account);
    if (balance === undefined) return fail("unknown-account");
    this.balances.set(account, balance + amount);
    return ok();
  }

  private withdraw(account: string, rawAmount: string): Result {
    const amount = parseAmount(rawAmount);
    if (amount === undefined) return fail("invalid-amount");
    const balance = this.balances.get(account);
    if (balance === undefined) return fail("unknown-account");
    if (amount > balance) return fail("insufficient-funds");
    this.balances.set(account, balance - amount);
    return ok();
  }

  private transfer(from: string, to: string, rawAmount: string): Result {
    const amount = parseAmount(rawAmount);
    if (amount === undefined) return fail("invalid-amount");
    const fromBalance = this.balances.get(from);
    if (fromBalance === undefined) return fail("unknown-account");
    const toBalance = this.balances.get(to);
    if (toBalance === undefined) return fail("unknown-account");
    if (from === to) return fail("same-account");
    if (amount > fromBalance) return fail("insufficient-funds");
    this.balances.set(from, fromBalance - amount);
    this.balances.set(to, toBalance + amount);
    return ok();
  }

  private balance(account: string): Result {
    const balance = this.balances.get(account);
    if (balance === undefined) return fail("unknown-account");
    return ok(`balance ${account} ${balance}`);
  }
}

function parseAmount(raw: string): bigint | undefined {
  return AMOUNT_PATTERN.test(raw) ? BigInt(raw) : undefined;
}

const ledger = new Ledger();
const lines = createInterface({ input: process.stdin, crlfDelay: Infinity });

for await (const line of lines) {
  const [command, ...args] = line.trim().split(/\s+/);
  if (!command) continue;
  const result = ledger.execute(command, args);
  console.log(result.ok ? result.output : `error ${result.error}`);
}
