require "json"

def leaves(node, path, &block)
  case node
  when Hash
    return yield(path, node) if node.empty?

    node.each do |key, value|
      leaves(value, path.empty? ? key : "#{path}.#{key}", &block)
    end
  when Array
    return yield(path, node) if node.empty?

    node.each_with_index do |value, index|
      leaves(value, "#{path}[#{index}]", &block)
    end
  else
    yield(path, node)
  end
end

lines = []
leaves(JSON.parse($stdin.read), "") { |path, value| lines << [path, value.to_json] }

lines.sort_by(&:first).each do |path, value|
  puts "#{path} #{value}"
end
