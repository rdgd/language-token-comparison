(ns wordfreq
  (:require [clojure.string :as str]))

(defn -main [n]
  (let [words (->> (slurp *in*)
                   (re-seq #"[A-Za-z]+")
                   (map str/lower-case)
                   (filter #(>= (count %) 3)))]
    (doseq [[word n] (->> (frequencies words)
                          (sort-by (juxt (comp - val) key))
                          (take (parse-long n)))]
      (println word n))))
