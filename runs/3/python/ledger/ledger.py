import re
import sys

ARITY = {"open": 1, "deposit": 2, "withdraw": 2, "transfer": 3, "balance": 1}
AMOUNT = re.compile(r"[1-9][0-9]{0,11}")


class LedgerError(Exception):
    pass


class Ledger:
    def __init__(self) -> None:
        self.balances: dict[str, int] = {}

    def execute(self, command: str, args: list[str]) -> str:
        if ARITY.get(command) != len(args):
            raise LedgerError("unknown-command")
        if command in ("deposit", "withdraw", "transfer"):
            if not AMOUNT.fullmatch(args[-1]):
                raise LedgerError("invalid-amount")
            amount = int(args[-1])

        match command:
            case "open":
                (account,) = args
                if account in self.balances:
                    raise LedgerError("account-exists")
                self.balances[account] = 0
            case "deposit":
                account = self.require(args[0])
                self.balances[account] += amount
            case "withdraw":
                account = self.require(args[0])
                self.debit_check(account, amount)
                self.balances[account] -= amount
            case "transfer":
                source = self.require(args[0])
                target = self.require(args[1])
                if source == target:
                    raise LedgerError("same-account")
                self.debit_check(source, amount)
                self.balances[source] -= amount
                self.balances[target] += amount
            case "balance":
                account = self.require(args[0])
                return f"balance {account} {self.balances[account]}"
        return "ok"

    def require(self, account: str) -> str:
        if account not in self.balances:
            raise LedgerError("unknown-account")
        return account

    def debit_check(self, account: str, amount: int) -> None:
        if amount > self.balances[account]:
            raise LedgerError("insufficient-funds")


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
