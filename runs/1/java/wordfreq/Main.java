import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

public class Main {

    private static final Pattern WORD = Pattern.compile("[a-z]{3,}");

    public static void main(String[] args) throws IOException {
        int n = Integer.parseInt(args[0]);
        var text = new String(System.in.readAllBytes(), StandardCharsets.ISO_8859_1);

        Map<String, Long> counts = new HashMap<>();
        var matcher = WORD.matcher(toAsciiLower(text));
        while (matcher.find()) {
            counts.merge(matcher.group(), 1L, Long::sum);
        }

        var out = new StringBuilder();
        counts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed()
                        .thenComparing(Map.Entry.comparingByKey()))
                .limit(n)
                .forEach(e -> out.append(e.getKey()).append(' ').append(e.getValue()).append('\n'));
        System.out.print(out);
    }

    private static String toAsciiLower(String s) {
        var chars = s.toCharArray();
        for (int i = 0; i < chars.length; i++) {
            if (chars[i] >= 'A' && chars[i] <= 'Z') {
                chars[i] = (char) (chars[i] + ('a' - 'A'));
            }
        }
        return new String(chars);
    }
}
