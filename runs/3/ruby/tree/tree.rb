require "json"

def leaves(node, path, &block)
  case node
  when Hash
    return yield(path, node) if node.empty?

    node.each { |key, child| leaves(child, path.empty? ? key : "#{path}.#{key}", &block) }
  when Array
    return yield(path, node) if node.empty?

    node.each_with_index { |child, index| leaves(child, "#{path}[#{index}]", &block) }
  else
    yield path, node
  end
end

lines = []
leaves(JSON.parse($stdin.read), "") { |path, value| lines << [path, JSON.generate(value)] }

lines.sort_by(&:first).each { |path, value| puts "#{path} #{value}" }
