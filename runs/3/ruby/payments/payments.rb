require "json"

def dollars(cents)
  format("%d.%02d", *cents.divmod(100))
end

payments = JSON.parse(File.read(ARGV.fetch(0)))
settled = payments.select { |payment| payment["status"] == "settled" }

totals = settled.group_by { |payment| payment["merchant"] }.map do |merchant, group|
  [merchant, group.size, group.sum { |payment| payment["amount_cents"] }]
end

totals.sort_by { |merchant, _count, total| [-total, merchant] }.first(5).each do |merchant, count, total|
  puts "#{merchant}\t#{count}\t#{dollars(total)}"
end

puts "TOTAL\t#{settled.size}\t#{dollars(settled.sum { |payment| payment["amount_cents"] })}"
