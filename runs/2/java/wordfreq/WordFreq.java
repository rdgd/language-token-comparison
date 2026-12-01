import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class WordFreq {

    private static final Pattern WORD = Pattern.compile("[A-Za-z]{3,}");

    public static void main(String[] args) throws IOException {
        if (args.length != 1) {
            System.err.println("usage: wordfreq <n>");
            System.exit(2);
        }
        int n = Integer.parseInt(args[0]);

        String text = new String(System.in.readAllBytes(), StandardCharsets.UTF_8);

        Map<String, Long> counts = WORD.matcher(text).results()
                .map(m -> m.group().toLowerCase(Locale.ROOT))
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));

        counts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue(Comparator.reverseOrder())
                        .thenComparing(Map.Entry.comparingByKey()))
                .limit(n)
                .forEach(e -> System.out.println(e.getKey() + " " + e.getValue()));
    }
}
