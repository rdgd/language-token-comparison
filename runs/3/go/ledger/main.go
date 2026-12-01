package main

import (
	"bufio"
	"errors"
	"fmt"
	"log"
	"os"
	"regexp"
	"strconv"
	"strings"
)

var (
	errUnknownCommand    = errors.New("unknown-command")
	errInvalidAmount     = errors.New("invalid-amount")
	errAccountExists     = errors.New("account-exists")
	errUnknownAccount    = errors.New("unknown-account")
	errSameAccount       = errors.New("same-account")
	errInsufficientFunds = errors.New("insufficient-funds")
)

var amountPattern = regexp.MustCompile(`^[1-9][0-9]{0,11}$`)

var arity = map[string]int{
	"open":     1,
	"deposit":  2,
	"withdraw": 2,
	"transfer": 3,
	"balance":  1,
}

type ledger struct {
	balances map[string]int64
}

func (l *ledger) execute(fields []string) (string, error) {
	name, args := fields[0], fields[1:]
	if want, ok := arity[name]; !ok || len(args) != want {
		return "", errUnknownCommand
	}

	var amount int64
	if name == "deposit" || name == "withdraw" || name == "transfer" {
		var err error
		if amount, err = parseAmount(args[len(args)-1]); err != nil {
			return "", err
		}
	}

	switch name {
	case "open":
		if _, ok := l.balances[args[0]]; ok {
			return "", errAccountExists
		}
		l.balances[args[0]] = 0
	case "deposit":
		if err := l.requireAccounts(args[0]); err != nil {
			return "", err
		}
		l.balances[args[0]] += amount
	case "withdraw":
		if err := l.requireAccounts(args[0]); err != nil {
			return "", err
		}
		if l.balances[args[0]] < amount {
			return "", errInsufficientFunds
		}
		l.balances[args[0]] -= amount
	case "transfer":
		from, to := args[0], args[1]
		if err := l.requireAccounts(from, to); err != nil {
			return "", err
		}
		if from == to {
			return "", errSameAccount
		}
		if l.balances[from] < amount {
			return "", errInsufficientFunds
		}
		l.balances[from] -= amount
		l.balances[to] += amount
	case "balance":
		if err := l.requireAccounts(args[0]); err != nil {
			return "", err
		}
		return fmt.Sprintf("balance %s %d", args[0], l.balances[args[0]]), nil
	}
	return "ok", nil
}

func (l *ledger) requireAccounts(names ...string) error {
	for _, name := range names {
		if _, ok := l.balances[name]; !ok {
			return errUnknownAccount
		}
	}
	return nil
}

func parseAmount(s string) (int64, error) {
	if !amountPattern.MatchString(s) {
		return 0, errInvalidAmount
	}
	return strconv.ParseInt(s, 10, 64)
}

func main() {
	l := &ledger{balances: make(map[string]int64)}
	out := bufio.NewWriter(os.Stdout)
	defer out.Flush()

	scanner := bufio.NewScanner(os.Stdin)
	for scanner.Scan() {
		fields := strings.Fields(scanner.Text())
		if len(fields) == 0 {
			continue
		}
		result, err := l.execute(fields)
		if err != nil {
			fmt.Fprintf(out, "error %s\n", err)
			continue
		}
		fmt.Fprintln(out, result)
	}
	if err := scanner.Err(); err != nil {
		out.Flush()
		log.Fatal(err)
	}
}
