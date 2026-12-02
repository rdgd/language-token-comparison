limit = Integer(ARGV.fetch(0))

counts = $stdin.binmode.read.downcase.scan(/[a-z]{3,}/).tally

counts.sort_by { |word, count| [-count, word] }.first(limit).each do |word, count|
  puts "#{word} #{count}"
end
