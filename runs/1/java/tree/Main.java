import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class Main {

    record Leaf(String path, String value) {}

    public static void main(String[] args) throws IOException {
        var root = new ObjectMapper().readTree(System.in);

        List<Leaf> leaves = new ArrayList<>();
        if (root.isObject()) {
            root.properties().forEach(e -> collect(e.getKey(), e.getValue(), leaves));
        } else {
            for (int i = 0; i < root.size(); i++) {
                collect("[" + i + "]", root.get(i), leaves);
            }
        }

        var out = new StringBuilder();
        leaves.stream()
                .sorted(Comparator.comparing(Leaf::path))
                .forEach(leaf -> out.append(leaf.path()).append(' ').append(leaf.value()).append('\n'));
        System.out.print(out);
    }

    private static void collect(String path, JsonNode node, List<Leaf> leaves) {
        if (node.isContainerNode() && !node.isEmpty()) {
            if (node.isObject()) {
                node.properties().forEach(e -> collect(path + "." + e.getKey(), e.getValue(), leaves));
            } else {
                for (int i = 0; i < node.size(); i++) {
                    collect(path + "[" + i + "]", node.get(i), leaves);
                }
            }
        } else {
            leaves.add(new Leaf(path, node.toString()));
        }
    }
}
