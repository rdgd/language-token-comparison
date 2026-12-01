import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

public class Main {

    private static final Pattern AMOUNT = Pattern.compile("[1-9][0-9]{0,11}");

    private static final Map<String, Integer> ARITY = Map.of(
            "open", 1, "deposit", 2, "withdraw", 2, "transfer", 3, "balance", 1);

    static class LedgerException extends Exception {
        LedgerException(String reason) {
            super(reason, null, false, false);
        }
    }

    private final Map<String, Long> balances = new HashMap<>();

    public static void main(String[] args) throws IOException {
        var ledger = new Main();
        var out = new StringBuilder();
        try (var reader = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                var trimmed = line.strip();
                if (trimmed.isEmpty()) {
                    continue;
                }
                try {
                    out.append(ledger.execute(trimmed.split("\\s+"))).append('\n');
                } catch (LedgerException e) {
                    out.append("error ").append(e.getMessage()).append('\n');
                }
            }
        }
        System.out.print(out);
    }

    private String execute(String[] parts) throws LedgerException {
        var command = parts[0];
        if (!Integer.valueOf(parts.length - 1).equals(ARITY.get(command))) {
            throw new LedgerException("unknown-command");
        }
        return switch (command) {
            case "open" -> open(parts[1]);
            case "deposit" -> deposit(parts[1], parseAmount(parts[2]));
            case "withdraw" -> withdraw(parts[1], parseAmount(parts[2]));
            case "transfer" -> transfer(parts[1], parts[2], parseAmount(parts[3]));
            case "balance" -> "balance %s %d".formatted(parts[1], balanceOf(parts[1]));
            default -> throw new IllegalStateException(command);
        };
    }

    private String open(String account) throws LedgerException {
        if (balances.putIfAbsent(account, 0L) != null) {
            throw new LedgerException("account-exists");
        }
        return "ok";
    }

    private String deposit(String account, long amount) throws LedgerException {
        balances.put(account, balanceOf(account) + amount);
        return "ok";
    }

    private String withdraw(String account, long amount) throws LedgerException {
        long balance = balanceOf(account);
        requireFunds(balance, amount);
        balances.put(account, balance - amount);
        return "ok";
    }

    private String transfer(String from, String to, long amount) throws LedgerException {
        long fromBalance = balanceOf(from);
        long toBalance = balanceOf(to);
        if (from.equals(to)) {
            throw new LedgerException("same-account");
        }
        requireFunds(fromBalance, amount);
        balances.put(from, fromBalance - amount);
        balances.put(to, toBalance + amount);
        return "ok";
    }

    private long balanceOf(String account) throws LedgerException {
        var balance = balances.get(account);
        if (balance == null) {
            throw new LedgerException("unknown-account");
        }
        return balance;
    }

    private static void requireFunds(long balance, long amount) throws LedgerException {
        if (amount > balance) {
            throw new LedgerException("insufficient-funds");
        }
    }

    private static long parseAmount(String raw) throws LedgerException {
        if (!AMOUNT.matcher(raw).matches()) {
            throw new LedgerException("invalid-amount");
        }
        return Long.parseLong(raw);
    }
}
