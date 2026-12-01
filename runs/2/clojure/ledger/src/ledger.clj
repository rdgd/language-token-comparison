(ns ledger
  (:require [clojure.java.io :as io]
            [clojure.string :as str]))

(def ^:private arities
  {"open" 1 "deposit" 2 "withdraw" 2 "transfer" 3 "balance" 1})

(defn- error [accounts reason]
  [accounts (str "error " reason)])

(defn- execute [accounts [cmd & args]]
  (let [amount-arg (when (#{"deposit" "withdraw" "transfer"} cmd) (last args))
        named (case cmd
                "open" []
                "transfer" (butlast args)
                (take 1 args))
        [account other] args]
    (cond
      (not= (arities cmd) (count args))
      (error accounts "unknown-command")

      (and amount-arg (not (re-matches #"[1-9][0-9]{0,11}" amount-arg)))
      (error accounts "invalid-amount")

      (and (= "open" cmd) (contains? accounts account))
      (error accounts "account-exists")

      (some #(not (contains? accounts %)) named)
      (error accounts "unknown-account")

      (and (= "transfer" cmd) (= account other))
      (error accounts "same-account")

      (and (#{"withdraw" "transfer"} cmd) (> (parse-long amount-arg) (accounts account)))
      (error accounts "insufficient-funds")

      :else
      (let [amount (some-> amount-arg parse-long)]
        (case cmd
          "open" [(assoc accounts account 0) "ok"]
          "deposit" [(update accounts account + amount) "ok"]
          "withdraw" [(update accounts account - amount) "ok"]
          "transfer" [(-> accounts
                          (update account - amount)
                          (update other + amount))
                      "ok"]
          "balance" [accounts (str "balance " account " " (accounts account))])))))

(defn -main []
  (->> (line-seq (io/reader *in*))
       (remove str/blank?)
       (map #(str/split (str/trim %) #"\s+"))
       (reduce (fn [accounts command]
                 (let [[accounts output] (execute accounts command)]
                   (println output)
                   accounts))
               {})))
