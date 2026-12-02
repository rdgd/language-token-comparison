require "json"

def leaves(node, path, &block)
  children =
    case node
    when Hash then node.map { |key, value| [path.empty? ? key : "#{path}.#{key}", value] }
    when Array then node.each_with_index.map { |value, index| ["#{path}[#{index}]", value] }
    end

  if children.nil? || children.empty?
    yield path, node
  else
    children.each { |child_path, child| leaves(child, child_path, &block) }
  end
end

lines = []
leaves(JSON.parse($stdin.read), "") { |path, value| lines << [path, JSON.generate(value)] }

lines.sort_by(&:first).each { |path, value| puts "#{path} #{value}" }
