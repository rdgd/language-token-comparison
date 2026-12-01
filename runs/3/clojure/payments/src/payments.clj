(ns payments
  (:require [clojure.data.json :as json]
            [clojure.java.io :as io]))

(defn format-cents [cents]
  (format "%d.%02d" (quot cents 100) (rem cents 100)))

(defn summarize [payments]
  {:count (count payments)
   :total (transduce (map :amount_cents) + 0 payments)})

(defn print-row [label {:keys [count total]}]
  (println (str label "\t" count "\t" (format-cents total))))

(defn -main [path]
  (let [settled (->> (with-open [r (io/reader path)]
                       (json/read r :key-fn keyword))
                     (filter #(= "settled" (:status %))))
        by-merchant (->> (group-by :merchant settled)
                         (map (fn [[merchant ps]] (assoc (summarize ps) :merchant merchant)))
                         (sort-by (juxt (comp - :total) :merchant)))]
    (doseq [row (take 5 by-merchant)]
      (print-row (:merchant row) row))
    (print-row "TOTAL" (summarize settled))))
