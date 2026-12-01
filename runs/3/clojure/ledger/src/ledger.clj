(ns ledger
  (:require [clojure.string :as str]))

(def arities
  {"open" 1 "deposit" 2 "withdraw" 2 "transfer" 3 "balance" 1})

(defn parse-amount [s]
  (when (re-matches #"[1-9][0-9]{0,11}" s)
    (parse-long s)))

(defn validate [accounts [cmd & args]]
  (let [amount-arg (when (#{"deposit" "withdraw" "transfer"} cmd) (last args))
        named (if (= cmd "transfer") (take 2 args) (take 1 args))
        amount (some-> amount-arg parse-amount)]
    (cond
      (not= (arities cmd) (count args)) "unknown-command"
      (and amount-arg (nil? amount)) "invalid-amount"
      (= cmd "open") (when (contains? accounts (first args)) "account-exists")
      (not-every? #(contains? accounts %) named) "unknown-account"
      (and (= cmd "transfer") (apply = named)) "same-account"
      (and (#{"withdraw" "transfer"} cmd) (> amount (accounts (first args)))) "insufficient-funds")))

(defn apply-command [accounts [cmd a b c]]
  (case cmd
    "open" [(assoc accounts a 0) "ok"]
    "deposit" [(update accounts a + (parse-long b)) "ok"]
    "withdraw" [(update accounts a - (parse-long b)) "ok"]
    "transfer" (let [amount (parse-long c)]
                 [(-> accounts (update a - amount) (update b + amount)) "ok"])
    "balance" [accounts (str "balance " a " " (accounts a))]))

(defn execute [accounts tokens]
  (if-let [error (validate accounts tokens)]
    [accounts (str "error " error)]
    (apply-command accounts tokens)))

(defn -main []
  (reduce (fn [accounts line]
            (let [tokens (str/split (str/trim line) #"\s+")]
              (if (= [""] tokens)
                accounts
                (let [[accounts' output] (execute accounts tokens)]
                  (println output)
                  accounts'))))
          {}
          (line-seq (java.io.BufferedReader. *in*))))
