require "json"

def format_cents(cents)
  dollars, remainder = cents.divmod(100)
  format("%d.%02d", dollars, remainder)
end

payments = JSON.parse(File.read(ARGV.fetch(0)))
settled = payments.select { |payment| payment["status"] == "settled" }

totals = settled.group_by { |payment| payment["merchant"] }.map do |merchant, merchant_payments|
  [merchant, merchant_payments.size, merchant_payments.sum { |payment| payment["amount_cents"] }]
end

totals.sort_by { |merchant, _count, total| [-total, merchant] }.first(5).each do |merchant, count, total|
  puts "#{merchant}\t#{count}\t#{format_cents(total)}"
end

puts "TOTAL\t#{settled.size}\t#{format_cents(settled.sum { |payment| payment["amount_cents"] })}"
