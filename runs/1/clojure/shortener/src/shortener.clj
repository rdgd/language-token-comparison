(ns shortener
  (:require [clojure.data.json :as json]
            [clojure.java.io :as io]
            [clojure.string :as str]
            [org.httpkit.server :as http])
  (:import (java.io PushbackReader)))

(def counter (atom 0))
(def links (atom {}))

(defn json-response [status body]
  {:status status
   :headers {"Content-Type" "application/json"}
   :body (json/write-str body :escape-slash false)})

(def not-found (json-response 404 {:error "not-found"}))

(defn shorten! [url]
  (let [code (Long/toString (swap! counter inc) 36)]
    (swap! links assoc code {:url url :hits 0})
    code))

(defn hit! [code]
  (-> (swap! links #(cond-> % (contains? % code) (update-in [code :hits] inc)))
      (get code)))

(defn parse-json [body]
  (try
    (with-open [r (PushbackReader. (io/reader body) 64)]
      (let [value (json/read r)]
        (if (= ::eof (json/read r :eof-error? false :eof-value ::eof))
          value
          ::invalid)))
    (catch Exception _ ::invalid)))

(defn web-url? [url]
  (and (string? url)
       (or (str/starts-with? url "http://")
           (str/starts-with? url "https://"))))

(defn shorten [{:keys [body]}]
  (let [payload (if body (parse-json body) ::invalid)
        url (when (map? payload) (get payload "url"))]
    (cond
      (= ::invalid payload) (json-response 400 {:error "invalid-json"})
      (not (web-url? url)) (json-response 400 {:error "invalid-url"})
      :else (json-response 201 {:code (shorten! url) :url url}))))

(defn redirect [code]
  (if-let [{:keys [url]} (hit! code)]
    {:status 302 :headers {"Location" url}}
    not-found))

(defn stats [code]
  (if-let [{:keys [url hits]} (get @links code)]
    (json-response 200 {:code code :url url :hits hits})
    not-found))

(defn handler [{:keys [request-method uri] :as request}]
  (let [[_ stats-code] (re-matches #"/stats/([0-9a-z]+)" uri)
        [_ code] (re-matches #"/([0-9a-z]+)" uri)]
    (cond
      (and (= request-method :post) (= uri "/shorten")) (shorten request)
      (and (= request-method :get) stats-code) (stats stats-code)
      (and (= request-method :get) code) (redirect code)
      :else not-found)))

(defn -main []
  (http/run-server handler {:port (parse-long (System/getenv "PORT"))}))
