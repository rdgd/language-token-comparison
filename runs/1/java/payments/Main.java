import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class Main {

    record Payment(String merchant, @JsonProperty("amount_cents") long amountCents, String status) {}

    record MerchantTotal(String merchant, long count, long totalCents) {}

    public static void main(String[] args) throws IOException {
        var mapper = new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        List<Payment> payments = List.of(mapper.readValue(Path.of(args[0]).toFile(), Payment[].class));

        var settled = payments.stream().filter(p -> p.status().equals("settled")).toList();

        Map<String, MerchantTotal> byMerchant = new TreeMap<>();
        for (var p : settled) {
            byMerchant.merge(p.merchant(), new MerchantTotal(p.merchant(), 1, p.amountCents()),
                    (a, b) -> new MerchantTotal(a.merchant(), a.count() + b.count(), a.totalCents() + b.totalCents()));
        }

        var out = new StringBuilder();
        byMerchant.values().stream()
                .sorted(Comparator.comparingLong(MerchantTotal::totalCents).reversed()
                        .thenComparing(MerchantTotal::merchant))
                .limit(5)
                .forEach(m -> out.append(line(m.merchant(), m.count(), m.totalCents())));

        long totalCents = settled.stream().mapToLong(Payment::amountCents).sum();
        out.append(line("TOTAL", settled.size(), totalCents));
        System.out.print(out);
    }

    private static String line(String label, long count, long cents) {
        return "%s\t%d\t%s%n".formatted(label, count, dollars(cents));
    }

    private static String dollars(long cents) {
        return "%d.%02d".formatted(cents / 100, cents % 100);
    }
}
