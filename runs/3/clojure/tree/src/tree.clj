(ns tree
  (:require [clojure.data.json :as json]))

(defn child-path [path k]
  (cond
    (integer? k) (str path "[" k "]")
    (= "" path) k
    :else (str path "." k)))

(defn leaves [path node]
  (if (and (coll? node) (seq node))
    (mapcat (fn [[k v]] (leaves (child-path path k) v))
            (if (map? node) node (map-indexed vector node)))
    [[path (json/write-str node :escape-slash false)]]))

(defn -main []
  (doseq [[path value] (sort-by first (leaves "" (json/read-str (slurp *in*))))]
    (println path value)))
