(ns ledger
  (:require [clojure.string :as str]))

(def arity {"open" 1 "deposit" 2 "withdraw" 2 "transfer" 3 "balance" 1})

(defn validate [accounts [cmd & args]]
  (let [[account to] args
        amount (when (#{"deposit" "withdraw" "transfer"} cmd) (last args))]
    (cond
      (not= (arity cmd) (count args)) "unknown-command"
      (and amount (not (re-matches #"[1-9][0-9]{0,11}" amount))) "invalid-amount"
      (= cmd "open") (when (contains? accounts account) "account-exists")
      (not (contains? accounts account)) "unknown-account"
      (not= cmd "transfer") (when (and (= cmd "withdraw") (> (parse-long amount) (accounts account)))
                              "insufficient-funds")
      (not (contains? accounts to)) "unknown-account"
      (= account to) "same-account"
      (> (parse-long amount) (accounts account)) "insufficient-funds")))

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
            (if (str/blank? line)
              accounts
              (let [[accounts output] (execute accounts (str/split (str/trim line) #"\s+"))]
                (println output)
                accounts)))
          {}
          (line-seq (java.io.BufferedReader. *in*))))
