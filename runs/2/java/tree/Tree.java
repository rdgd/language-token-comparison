import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class Tree {

    record Leaf(String path, String value) {}

    public static void main(String[] args) throws IOException {
        JsonNode root = new ObjectMapper().readTree(System.in);

        var leaves = new ArrayList<Leaf>();
        collect(root, "", true, leaves);

        leaves.stream()
                .sorted(Comparator.comparing(Leaf::path))
                .forEach(leaf -> System.out.println(leaf.path() + " " + leaf.value()));
    }

    private static void collect(JsonNode node, String path, boolean isRoot, List<Leaf> leaves) {
        if (node.isContainerNode() && !node.isEmpty()) {
            if (node.isObject()) {
                node.fields().forEachRemaining(e ->
                        collect(e.getValue(), isRoot ? e.getKey() : path + "." + e.getKey(), false, leaves));
            } else {
                for (int i = 0; i < node.size(); i++) {
                    collect(node.get(i), path + "[" + i + "]", false, leaves);
                }
            }
        } else {
            leaves.add(new Leaf(path, node.toString()));
        }
    }
}
