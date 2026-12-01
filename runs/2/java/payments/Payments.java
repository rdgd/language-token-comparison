import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class Payments {

    record Payment(String id, String merchant, long amountCents, String status, String createdAt) {}

    record MerchantTotal(String merchant, long count, long totalCents) {}

    public static void main(String[] args) throws IOException {
        if (args.length != 1) {
            System.err.println("usage: payments <path-to-json>");
            System.exit(2);
        }

        var mapper = new ObjectMapper()
                .setPropertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        List<Payment> payments = mapper.readValue(Path.of(args[0]).toFile(), new TypeReference<>() {});

        var settled = payments.stream()
                .filter(p -> "settled".equals(p.status()))
                .toList();

        Map<String, List<Payment>> byMerchant = settled.stream()
                .collect(Collectors.groupingBy(Payment::merchant));

        byMerchant.entrySet().stream()
                .map(e -> new MerchantTotal(e.getKey(), e.getValue().size(), sum(e.getValue())))
                .sorted(Comparator.comparingLong(MerchantTotal::totalCents).reversed()
                        .thenComparing(MerchantTotal::merchant))
                .limit(5)
                .forEach(m -> printRow(m.merchant(), m.count(), m.totalCents()));

        printRow("TOTAL", settled.size(), sum(settled));
    }

    private static long sum(List<Payment> payments) {
        return payments.stream().mapToLong(Payment::amountCents).sum();
    }

    private static void printRow(String label, long count, long cents) {
        System.out.printf("%s\t%d\t%d.%02d%n", label, count, cents / 100, cents % 100);
    }
}
