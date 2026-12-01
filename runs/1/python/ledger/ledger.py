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

        match command, args:
            case "open", [account]:
                if account in self.balances:
                    raise LedgerError("account-exists")
                self.balances[account] = 0
            case "deposit", [account, amount]:
                cents = parse_amount(amount)
                self.require(account)
                self.balances[account] += cents
            case "withdraw", [account, amount]:
                cents = parse_amount(amount)
                self.require(account)
                self.debit(account, cents)
            case "transfer", [source, target, amount]:
                cents = parse_amount(amount)
                self.require(source)
                self.require(target)
                if source == target:
                    raise LedgerError("same-account")
                self.debit(source, cents)
                self.balances[target] += cents
            case "balance", [account]:
                self.require(account)
                return f"balance {account} {self.balances[account]}"
        return "ok"

    def require(self, account: str) -> None:
        if account not in self.balances:
            raise LedgerError("unknown-account")

    def debit(self, account: str, cents: int) -> None:
        if cents > self.balances[account]:
            raise LedgerError("insufficient-funds")
        self.balances[account] -= cents


def parse_amount(amount: str) -> int:
    if not AMOUNT.fullmatch(amount):
        raise LedgerError("invalid-amount")
    return int(amount)


def main() -> None:
    ledger = Ledger()
    for line in sys.stdin:
        match line.split():
            case []:
                continue
            case [command, *args]:
                try:
                    print(ledger.execute(command, args))
                except LedgerError as error:
                    print(f"error {error}")


if __name__ == "__main__":
    main()
