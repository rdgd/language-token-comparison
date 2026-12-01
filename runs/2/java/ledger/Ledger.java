import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

public class Ledger {

    private static final Pattern AMOUNT = Pattern.compile("[1-9][0-9]{0,11}");

    private static final Map<String, Integer> ARITY = Map.of(
            "open", 1,
            "deposit", 2,
            "withdraw", 2,
            "transfer", 3,
            "balance", 1);

    static final class LedgerException extends Exception {
        LedgerException(String reason) {
            super(reason, null, false, false);
        }
    }

    private final Map<String, Long> balances = new HashMap<>();

    public static void main(String[] args) throws IOException {
        var ledger = new Ledger();
        var reader = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        String line;
        while ((line = reader.readLine()) != null) {
            String trimmed = line.strip();
            if (trimmed.isEmpty()) {
                continue;
            }
            String[] parts = trimmed.split("\\s+");
            try {
                System.out.println(ledger.execute(parts));
            } catch (LedgerException e) {
                System.out.println("error " + e.getMessage());
            }
        }
    }

    String execute(String[] parts) throws LedgerException {
        String command = parts[0];
        Integer arity = ARITY.get(command);
        if (arity == null || parts.length - 1 != arity) {
            throw new LedgerException("unknown-command");
        }

        return switch (command) {
            case "open" -> open(parts[1]);
            case "deposit" -> deposit(parts[1], parseAmount(parts[2]));
            case "withdraw" -> withdraw(parts[1], parseAmount(parts[2]));
            case "transfer" -> transfer(parts[1], parts[2], parseAmount(parts[3]));
            case "balance" -> "balance " + parts[1] + " " + balanceOf(parts[1]);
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
        balances.put(account, debit(account, amount));
        return "ok";
    }

    private String transfer(String from, String to, long amount) throws LedgerException {
        balanceOf(from);
        long toBalance = balanceOf(to);
        if (from.equals(to)) {
            throw new LedgerException("same-account");
        }
        balances.put(from, debit(from, amount));
        balances.put(to, toBalance + amount);
        return "ok";
    }

    private long debit(String account, long amount) throws LedgerException {
        long balance = balanceOf(account);
        if (amount > balance) {
            throw new LedgerException("insufficient-funds");
        }
        return balance - amount;
    }

    private long balanceOf(String account) throws LedgerException {
        Long balance = balances.get(account);
        if (balance == null) {
            throw new LedgerException("unknown-account");
        }
        return balance;
    }

    private static long parseAmount(String raw) throws LedgerException {
        if (!AMOUNT.matcher(raw).matches()) {
            throw new LedgerException("invalid-amount");
        }
        return Long.parseLong(raw);
    }
}
