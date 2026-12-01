import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Main {

    private static final Pattern WORD = Pattern.compile("[a-z]{3,}");

    public static void main(String[] args) throws IOException {
        if (args.length != 1) {
            System.err.println("usage: wordfreq <n>");
            System.exit(2);
        }
        int n = Integer.parseInt(args[0]);

        String text = new String(System.in.readAllBytes(), StandardCharsets.UTF_8);
        Matcher matcher = WORD.matcher(lowercaseAscii(text));
        Map<String, Integer> counts = new HashMap<>();
        while (matcher.find()) {
            counts.merge(matcher.group(), 1, Integer::sum);
        }

        StringBuilder out = new StringBuilder();
        counts.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder())
                        .thenComparing(Map.Entry.comparingByKey()))
                .limit(n)
                .forEach(e -> out.append(e.getKey()).append(' ').append(e.getValue()).append('\n'));
        System.out.print(out);
    }

    private static String lowercaseAscii(String s) {
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            sb.append(c >= 'A' && c <= 'Z' ? (char) (c + ('a' - 'A')) : c);
        }
        return sb.toString();
    }
}
