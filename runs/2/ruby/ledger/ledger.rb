class LedgerError < StandardError; end

class Ledger
  AMOUNT = /\A[1-9][0-9]{0,11}\z/
  ARITY = { "open" => 1, "deposit" => 2, "withdraw" => 2, "transfer" => 3, "balance" => 1 }.freeze

  def initialize
    @balances = {}
  end

  def execute(command, args)
    raise LedgerError, "unknown-command" unless ARITY[command] == args.size

    case command
    when "open" then open(*args)
    when "deposit" then deposit(*args)
    when "withdraw" then withdraw(*args)
    when "transfer" then transfer(*args)
    when "balance" then balance(*args)
    end
  end

  private

  def open(account)
    raise LedgerError, "account-exists" if @balances.key?(account)

    @balances[account] = 0
    "ok"
  end

  def deposit(account, amount)
    cents = parse_amount(amount)
    require_account(account)
    @balances[account] += cents
    "ok"
  end

  def withdraw(account, amount)
    cents = parse_amount(amount)
    require_account(account)
    require_funds(account, cents)
    @balances[account] -= cents
    "ok"
  end

  def transfer(from, to, amount)
    cents = parse_amount(amount)
    require_account(from)
    require_account(to)
    raise LedgerError, "same-account" if from == to

    require_funds(from, cents)
    @balances[from] -= cents
    @balances[to] += cents
    "ok"
  end

  def balance(account)
    require_account(account)
    "balance #{account} #{@balances[account]}"
  end

  def parse_amount(amount)
    raise LedgerError, "invalid-amount" unless AMOUNT.match?(amount)

    amount.to_i
  end

  def require_account(account)
    raise LedgerError, "unknown-account" unless @balances.key?(account)
  end

  def require_funds(account, cents)
    raise LedgerError, "insufficient-funds" if cents > @balances[account]
  end
end

ledger = Ledger.new

$stdin.each_line do |line|
  command, *args = line.split
  next if command.nil?

  begin
    puts ledger.execute(command, args)
  rescue LedgerError => e
    puts "error #{e.message}"
  end
end
