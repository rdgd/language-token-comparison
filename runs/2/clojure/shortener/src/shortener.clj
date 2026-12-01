(ns shortener
  (:require [clojure.data.json :as json]
            [clojure.string :as str]
            [org.httpkit.server :as http])
  (:import (java.io PushbackReader StringReader)))

(defn- json-response [status body]
  {:status status
   :headers {"Content-Type" "application/json"}
   :body (json/write-str body :escape-slash false)})

(def ^:private not-found
  (json-response 404 {:error "not-found"}))

(defn- parse-json [s]
  (try
    (let [reader (PushbackReader. (StringReader. s) 64)
          value (json/read reader)]
      (if (str/blank? (slurp reader))
        value
        ::invalid))
    (catch Exception _ ::invalid)))

(defn- valid-url? [url]
  (and (string? url)
       (or (str/starts-with? url "http://")
           (str/starts-with? url "https://"))))

(defn- shorten [state body]
  (let [payload (parse-json body)
        url (when (map? payload) (get payload "url"))]
    (cond
      (= ::invalid payload) (json-response 400 {:error "invalid-json"})
      (not (valid-url? url)) (json-response 400 {:error "invalid-url"})
      :else
      (let [{:keys [counter]} (swap! state (fn [{:keys [counter] :as s}]
                                             (let [counter (inc counter)]
                                               (-> s
                                                   (assoc :counter counter)
                                                   (assoc-in [:links (Long/toString counter 36)]
                                                             {:url url :hits 0})))))]
        (json-response 201 {:code (Long/toString counter 36) :url url})))))

(defn- follow [state code]
  (let [[before] (swap-vals! state (fn [s]
                                     (cond-> s
                                       (get-in s [:links code])
                                       (update-in [:links code :hits] inc))))]
    (if-let [{:keys [url]} (get-in before [:links code])]
      {:status 302 :headers {"Location" url}}
      not-found)))

(defn- stats [state code]
  (if-let [{:keys [url hits]} (get-in @state [:links code])]
    (json-response 200 {:code code :url url :hits hits})
    not-found))

(defn- handler [state {:keys [request-method uri body]}]
  (cond
    (and (= :post request-method) (= "/shorten" uri))
    (shorten state (if body (slurp body) ""))

    (= :get request-method)
    (if-let [[_ code] (re-matches #"/stats/([^/]+)" uri)]
      (stats state code)
      (if-let [[_ code] (re-matches #"/([^/]+)" uri)]
        (follow state code)
        not-found))

    :else not-found))

(defn -main []
  (let [port (parse-long (or (System/getenv "PORT") "8080"))
        state (atom {:counter 0 :links {}})]
    (http/run-server #(handler state %) {:port port})))
