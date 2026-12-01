(ns payments
  (:require [clojure.data.json :as json]
            [clojure.java.io :as io]))

(defn- dollars [cents]
  (format "%d.%02d" (quot cents 100) (rem cents 100)))

(defn- print-row [label n total]
  (println (str label \tab n \tab (dollars total))))

(defn- sum-cents [payments]
  (transduce (map :amount_cents) + payments))

(defn -main [path]
  (let [settled (with-open [r (io/reader path)]
                  (filterv #(= "settled" (:status %)) (json/read r :key-fn keyword)))
        merchants (for [[merchant payments] (group-by :merchant settled)]
                    {:merchant merchant
                     :n (count payments)
                     :total (sum-cents payments)})]
    (doseq [{:keys [merchant n total]} (->> merchants
                                            (sort-by (juxt (comp - :total) :merchant))
                                            (take 5))]
      (print-row merchant n total))
    (print-row "TOTAL" (count settled) (sum-cents settled))))
