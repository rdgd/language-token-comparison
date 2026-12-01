import { readFileSync } from "node:fs";

type LedgerError =
  | "unknown-command"
  | "invalid-amount"
  | "account-exists"
  | "unknown-account"
  | "same-account"
  | "insufficient-funds";

class CommandError extends Error {
  readonly reason: LedgerError;

  constructor(reason: LedgerError) {
    super(reason);
    this.reason = reason;
  }
}

const AMOUNT_PATTERN = /^[1-9][0-9]{0,11}$/;

const ARITY: Record<string, number> = {
  open: 1,
  deposit: 2,
  withdraw: 2,
  transfer: 3,
  balance: 1,
};

class Ledger {
  readonly #balances = new Map<string, bigint>();

  execute(line: string): string | undefined {
    const [command, ...args] = line.trim().split(/\s+/);
    if (command === undefined || command === "") {
      return undefined;
    }
    try {
      return this.#dispatch(command, args);
    } catch (error) {
      if (error instanceof CommandError) {
        return `error ${error.reason}`;
      }
      throw error;
    }
  }

  #dispatch(command: string, args: string[]): string {
    if (!Object.hasOwn(ARITY, command) || ARITY[command] !== args.length) {
      throw new CommandError("unknown-command");
    }
    const [first = "", second = "", third = ""] = args;
    switch (command) {
      case "open":
        return this.#open(first);
      case "deposit":
        return this.#deposit(first, parseAmount(second));
      case "withdraw":
        return this.#withdraw(first, parseAmount(second));
      case "transfer":
        return this.#transfer(first, second, parseAmount(third));
      default:
        return `balance ${first} ${this.#balanceOf(first)}`;
    }
  }

  #open(account: string): string {
    if (this.#balances.has(account)) {
      throw new CommandError("account-exists");
    }
    this.#balances.set(account, 0n);
    return "ok";
  }

  #deposit(account: string, amount: bigint): string {
    this.#balances.set(account, this.#balanceOf(account) + amount);
    return "ok";
  }

  #withdraw(account: string, amount: bigint): string {
    const balance = this.#balanceOf(account);
    if (amount > balance) {
      throw new CommandError("insufficient-funds");
    }
    this.#balances.set(account, balance - amount);
    return "ok";
  }

  #transfer(from: string, to: string, amount: bigint): string {
    const fromBalance = this.#balanceOf(from);
    const toBalance = this.#balanceOf(to);
    if (from === to) {
      throw new CommandError("same-account");
    }
    if (amount > fromBalance) {
      throw new CommandError("insufficient-funds");
    }
    this.#balances.set(from, fromBalance - amount);
    this.#balances.set(to, toBalance + amount);
    return "ok";
  }

  #balanceOf(account: string): bigint {
    const balance = this.#balances.get(account);
    if (balance === undefined) {
      throw new CommandError("unknown-account");
    }
    return balance;
  }
}

function parseAmount(raw: string): bigint {
  if (!AMOUNT_PATTERN.test(raw)) {
    throw new CommandError("invalid-amount");
  }
  return BigInt(raw);
}

const ledger = new Ledger();
const output: string[] = [];
for (const line of readFileSync(0, "utf8").split("\n")) {
  const result = ledger.execute(line);
  if (result !== undefined) {
    output.push(`${result}\n`);
  }
}
process.stdout.write(output.join(""));
