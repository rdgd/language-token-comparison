require "json"

def leaves(node, path, &block)
  case node
  when Hash
    return yield(path, "{}") if node.empty?

    node.each { |key, value| leaves(value, path.empty? ? key : "#{path}.#{key}", &block) }
  when Array
    return yield(path, "[]") if node.empty?

    node.each_with_index { |value, index| leaves(value, "#{path}[#{index}]", &block) }
  else
    yield path, node.to_json
  end
end

entries = to_enum(:leaves, JSON.parse($stdin.read), "").to_a

entries.sort_by(&:first).each { |path, value| puts "#{path} #{value}" }
