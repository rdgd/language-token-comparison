import re
import sys

AMOUNT = re.compile(r"[1-9][0-9]{0,11}")
ARITY = {"open": 1, "deposit": 2, "withdraw": 2, "transfer": 3, "balance": 1}


class LedgerError(Exception):
    pass


class Ledger:
    def __init__(self) -> None:
        self.balances: dict[str, int] = {}

    def execute(self, command: str, args: list[str]) -> str:
        if ARITY.get(command) != len(args):
            raise LedgerError("unknown-command")
        if command in ("deposit", "withdraw", "transfer"):
            amount = parse_amount(args[-1])
            accounts = args[:-1]
        else:
            accounts = args

        if command == "open":
            if accounts[0] in self.balances:
                raise LedgerError("account-exists")
            self.balances[accounts[0]] = 0
            return "ok"

        for account in accounts:
            if account not in self.balances:
                raise LedgerError("unknown-account")

        match command:
            case "balance":
                return f"balance {accounts[0]} {self.balances[accounts[0]]}"
            case "deposit":
                self.balances[accounts[0]] += amount
            case "withdraw":
                self.debit(accounts[0], amount)
            case "transfer":
                source, target = accounts
                if source == target:
                    raise LedgerError("same-account")
                self.debit(source, amount)
                self.balances[target] += amount
        return "ok"

    def debit(self, account: str, amount: int) -> None:
        if self.balances[account] < amount:
            raise LedgerError("insufficient-funds")
        self.balances[account] -= amount


def parse_amount(text: str) -> int:
    if not AMOUNT.fullmatch(text):
        raise LedgerError("invalid-amount")
    return int(text)


def main() -> None:
    ledger = Ledger()
    for line in sys.stdin:
        parts = line.split()
        if not parts:
            continue
        try:
            print(ledger.execute(parts[0], parts[1:]))
        except LedgerError as error:
            print(f"error {error}")


if __name__ == "__main__":
    main()
