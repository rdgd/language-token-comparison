require "json"

def dollars(cents)
  format("%d.%02d", *cents.divmod(100))
end

payments = JSON.parse(File.read(ARGV.fetch(0)))
settled = payments.select { |payment| payment["status"] == "settled" }

by_merchant = settled.group_by { |payment| payment["merchant"] }.transform_values do |group|
  [group.size, group.sum { |payment| payment["amount_cents"] }]
end

top = by_merchant.sort_by { |merchant, (_, total)| [-total, merchant] }.first(5)
top.each do |merchant, (count, total)|
  puts "#{merchant}\t#{count}\t#{dollars(total)}"
end

puts "TOTAL\t#{settled.size}\t#{dollars(settled.sum { |payment| payment["amount_cents"] })}"
