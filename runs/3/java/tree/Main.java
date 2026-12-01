import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class Main {

    record Leaf(String path, String value) {}

    public static void main(String[] args) throws IOException {
        JsonNode root = new ObjectMapper().readTree(System.in);

        List<Leaf> leaves = new ArrayList<>();
        collect(root, "", leaves);
        leaves.sort(Comparator.comparing(Leaf::path));

        StringBuilder out = new StringBuilder();
        for (Leaf leaf : leaves) {
            out.append(leaf.path()).append(' ').append(leaf.value()).append('\n');
        }
        System.out.print(out);
    }

    private static void collect(JsonNode node, String path, List<Leaf> leaves) {
        if (!node.isContainerNode() || node.isEmpty()) {
            leaves.add(new Leaf(path, node.toString()));
        } else if (node.isObject()) {
            node.fields().forEachRemaining(field -> {
                String childPath = path.isEmpty() ? field.getKey() : path + "." + field.getKey();
                collect(field.getValue(), childPath, leaves);
            });
        } else {
            for (int i = 0; i < node.size(); i++) {
                collect(node.get(i), path + "[" + i + "]", leaves);
            }
        }
    }
}
