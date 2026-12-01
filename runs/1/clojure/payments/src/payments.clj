(ns payments
  (:require [clojure.data.json :as json]
            [clojure.java.io :as io]))

(defn format-cents [cents]
  (format "%d.%02d" (quot cents 100) (rem cents 100)))

(defn total-cents [payments]
  (transduce (map :amount_cents) + payments))

(defn merchant-totals [payments]
  (->> (group-by :merchant payments)
       (map (fn [[merchant ps]]
              {:merchant merchant
               :count (count ps)
               :total (total-cents ps)}))
       (sort-by (juxt (comp - :total) :merchant))))

(defn print-row [label n total]
  (println (str label \tab n \tab (format-cents total))))

(defn -main [path]
  (let [payments (with-open [r (io/reader path)]
                   (json/read r :key-fn keyword))
        settled (filter #(= "settled" (:status %)) payments)]
    (doseq [{:keys [merchant total] n :count} (take 5 (merchant-totals settled))]
      (print-row merchant n total))
    (print-row "TOTAL" (count settled) (total-cents settled))))
