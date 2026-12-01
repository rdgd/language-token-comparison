import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

public class Main {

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

    String execute(String[] tokens) throws LedgerException {
        String command = tokens[0];
        Integer arity = ARITY.get(command);
        if (arity == null || tokens.length - 1 != arity) {
            throw new LedgerException("unknown-command");
        }

        return switch (command) {
            case "open" -> open(tokens[1]);
            case "deposit" -> deposit(tokens[1], parseAmount(tokens[2]));
            case "withdraw" -> withdraw(tokens[1], parseAmount(tokens[2]));
            case "transfer" -> transfer(tokens[1], tokens[2], parseAmount(tokens[3]));
            case "balance" -> "balance %s %d".formatted(tokens[1], balanceOf(tokens[1]));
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
        if (amount > balance) {
            throw new LedgerException("insufficient-funds");
        }
        balances.put(account, balance - amount);
        return "ok";
    }

    private String transfer(String from, String to, long amount) throws LedgerException {
        long fromBalance = balanceOf(from);
        long toBalance = balanceOf(to);
        if (from.equals(to)) {
            throw new LedgerException("same-account");
        }
        if (amount > fromBalance) {
            throw new LedgerException("insufficient-funds");
        }
        balances.put(from, fromBalance - amount);
        balances.put(to, toBalance + amount);
        return "ok";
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

    public static void main(String[] args) throws IOException {
        Main ledger = new Main();
        var in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        var out = new PrintWriter(System.out, false, StandardCharsets.UTF_8);

        String line;
        while ((line = in.readLine()) != null) {
            String trimmed = line.strip();
            if (trimmed.isEmpty()) {
                continue;
            }
            try {
                out.print(ledger.execute(trimmed.split("\\s+")) + "\n");
            } catch (LedgerException e) {
                out.print("error " + e.getMessage() + "\n");
            }
        }
        out.flush();
    }
}
