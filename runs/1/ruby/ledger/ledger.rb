class Ledger
  class Error < StandardError; end

  ARITY = { "open" => 1, "deposit" => 2, "withdraw" => 2, "transfer" => 3, "balance" => 1 }.freeze
  AMOUNT = /\A[1-9][0-9]{0,11}\z/

  def initialize
    @balances = {}
  end

  def execute(name, *args)
    raise Error, "unknown-command" unless ARITY[name] == args.size

    send(name, *args)
  rescue Error => e
    "error #{e.message}"
  end

  private

  def open(account)
    raise Error, "account-exists" if @balances.key?(account)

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
    raise Error, "same-account" if from == to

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
    raise Error, "invalid-amount" unless AMOUNT.match?(amount)

    Integer(amount, 10)
  end

  def require_account(account)
    raise Error, "unknown-account" unless @balances.key?(account)
  end

  def require_funds(account, cents)
    raise Error, "insufficient-funds" if @balances[account] < cents
  end
end

ledger = Ledger.new

$stdin.each_line do |line|
  words = line.split
  puts ledger.execute(*words) unless words.empty?
end
