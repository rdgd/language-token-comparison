import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.LongSummaryStatistics;
import java.util.stream.Collectors;

public class Main {

    record Payment(String id, String merchant, long amountCents, String status, String createdAt) {}

    record MerchantTotal(String merchant, long count, long totalCents) {}

    public static void main(String[] args) throws IOException {
        if (args.length != 1) {
            System.err.println("usage: payments <path-to-json>");
            System.exit(2);
        }

        ObjectMapper mapper = JsonMapper.builder()
                .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .build();
        Payment[] payments = mapper.readValue(Path.of(args[0]).toFile(), Payment[].class);

        List<Payment> settled = Arrays.stream(payments)
                .filter(p -> "settled".equals(p.status()))
                .toList();

        List<MerchantTotal> top = settled.stream()
                .collect(Collectors.groupingBy(Payment::merchant, Collectors.summarizingLong(Payment::amountCents)))
                .entrySet().stream()
                .map(e -> new MerchantTotal(e.getKey(), e.getValue().getCount(), e.getValue().getSum()))
                .sorted(Comparator.comparingLong(MerchantTotal::totalCents).reversed()
                        .thenComparing(MerchantTotal::merchant))
                .limit(5)
                .toList();

        StringBuilder out = new StringBuilder();
        for (MerchantTotal m : top) {
            out.append(line(m.merchant(), m.count(), m.totalCents()));
        }
        LongSummaryStatistics total = settled.stream().mapToLong(Payment::amountCents).summaryStatistics();
        out.append(line("TOTAL", total.getCount(), total.getSum()));
        System.out.print(out);
    }

    private static String line(String label, long count, long cents) {
        return "%s\t%d\t%d.%02d\n".formatted(label, count, cents / 100, cents % 100);
    }
}
