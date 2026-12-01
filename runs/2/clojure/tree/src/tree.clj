(ns tree
  (:require [clojure.data.json :as json]))

(defn- leaves [path node]
  (cond
    (and (map? node) (seq node))
    (mapcat (fn [[k v]] (leaves (if (= "" path) k (str path "." k)) v)) node)

    (and (vector? node) (seq node))
    (mapcat (fn [i v] (leaves (str path "[" i "]") v)) (range) node)

    :else
    [[path (json/write-str node :escape-slash false)]]))

(defn -main []
  (doseq [[path value] (sort-by first (leaves "" (json/read-str (slurp *in*))))]
    (println path value)))
