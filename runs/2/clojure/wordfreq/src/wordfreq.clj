(ns wordfreq
  (:require [clojure.string :as str]))

(defn -main [n]
  (let [words (->> (str/lower-case (slurp *in*))
                   (re-seq #"[a-z]+")
                   (filter #(>= (count %) 3)))]
    (doseq [[word n] (->> (frequencies words)
                          (sort-by (fn [[word n]] [(- n) word]))
                          (take (parse-long n)))]
      (println word n))))
