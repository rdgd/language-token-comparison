limit = Integer(ARGV.fetch(0))

counts = $stdin.read.downcase.scan(/[a-z]+/).select { |word| word.length >= 3 }.tally

counts.sort_by { |word, count| [-count, word] }.first(limit).each do |word, count|
  puts "#{word} #{count}"
end
