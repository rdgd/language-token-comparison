(ns wordfreq
  (:require [clojure.string :as str]))

(defn top-words [text n]
  (->> (re-seq #"[a-z]{3,}" (str/lower-case text))
       frequencies
       (sort-by (juxt (comp - val) key))
       (take n)))

(defn -main [n]
  (doseq [[word freq] (top-words (slurp *in*) (parse-long n))]
    (println word freq)))
