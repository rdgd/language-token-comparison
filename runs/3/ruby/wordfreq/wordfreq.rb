limit = Integer(ARGV.fetch(0))

words = $stdin.binmode.read.downcase.scan(/[a-z]{3,}/)

words.tally.sort_by { |word, count| [-count, word] }.first(limit).each do |word, count|
  puts "#{word} #{count}"
end
