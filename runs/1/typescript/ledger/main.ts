import { createInterface } from "node:readline";

class LedgerError extends Error {}

const AMOUNT_PATTERN = /^[1-9][0-9]{0,11}$/;

const arity: Record<string, number> = {
  open: 1,
  deposit: 2,
  withdraw: 2,
  transfer: 3,
  balance: 1,
};

const accounts = new Map<string, bigint>();

function parseAmount(raw: string): bigint {
  if (!AMOUNT_PATTERN.test(raw)) throw new LedgerError("invalid-amount");
  return BigInt(raw);
}

function requireAccount(name: string): bigint {
  const balance = accounts.get(name);
  if (balance === undefined) throw new LedgerError("unknown-account");
  return balance;
}

function execute(command: string, args: string[]): string {
  if (!Object.hasOwn(arity, command) || arity[command] !== args.length) {
    throw new LedgerError("unknown-command");
  }

  switch (command) {
    case "open": {
      const [account] = args as [string];
      if (accounts.has(account)) throw new LedgerError("account-exists");
      accounts.set(account, 0n);
      return "ok";
    }
    case "deposit": {
      const [account, raw] = args as [string, string];
      const amount = parseAmount(raw);
      const balance = requireAccount(account);
      accounts.set(account, balance + amount);
      return "ok";
    }
    case "withdraw": {
      const [account, raw] = args as [string, string];
      const amount = parseAmount(raw);
      const balance = requireAccount(account);
      if (amount > balance) throw new LedgerError("insufficient-funds");
      accounts.set(account, balance - amount);
      return "ok";
    }
    case "transfer": {
      const [from, to, raw] = args as [string, string, string];
      const amount = parseAmount(raw);
      const fromBalance = requireAccount(from);
      const toBalance = requireAccount(to);
      if (from === to) throw new LedgerError("same-account");
      if (amount > fromBalance) throw new LedgerError("insufficient-funds");
      accounts.set(from, fromBalance - amount);
      accounts.set(to, toBalance + amount);
      return "ok";
    }
    default: {
      const [account] = args as [string];
      return `balance ${account} ${requireAccount(account)}`;
    }
  }
}

for await (const line of createInterface({ input: process.stdin, crlfDelay: Infinity })) {
  const [command, ...args] = line.trim().split(/\s+/);
  if (command === undefined || command === "") continue;
  try {
    console.log(execute(command, args));
  } catch (error) {
    if (!(error instanceof LedgerError)) throw error;
    console.log(`error ${error.message}`);
  }
}
