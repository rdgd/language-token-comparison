(ns shortener
  (:require [clojure.data.json :as json]
            [clojure.string :as str]
            [org.httpkit.server :as http]))

(defonce state (atom {:counter 0 :links {}}))

(defn json-response [status body]
  {:status status
   :headers {"Content-Type" "application/json"}
   :body (json/write-str body :escape-slash false)})

(def not-found (json-response 404 {:error "not-found"}))

(defn parse-json [body]
  (try
    {:value (json/read-str (str/trim body) :extra-data-fn json/on-extra-throw)}
    (catch Exception _ nil)))

(defn valid-url? [url]
  (and (string? url)
       (or (str/starts-with? url "http://")
           (str/starts-with? url "https://"))))

(defn shorten! [url]
  (let [{:keys [counter]} (swap! state (fn [{:keys [counter] :as s}]
                                         (let [n (inc counter)]
                                           (-> s
                                               (assoc :counter n)
                                               (assoc-in [:links (Long/toString n 36)] {:url url :hits 0})))))]
    (Long/toString counter 36)))

(defn handle-shorten [{:keys [body]}]
  (if-let [{:keys [value]} (parse-json (if body (slurp body :encoding "UTF-8") ""))]
    (let [url (when (map? value) (get value "url"))]
      (if (valid-url? url)
        (json-response 201 {:code (shorten! url) :url url})
        (json-response 400 {:error "invalid-url"})))
    (json-response 400 {:error "invalid-json"})))

(defn handle-redirect [code]
  (let [[old _] (swap-vals! state (fn [s]
                                    (cond-> s
                                      (get-in s [:links code]) (update-in [:links code :hits] inc))))]
    (if-let [{:keys [url]} (get-in old [:links code])]
      {:status 302 :headers {"Location" url}}
      not-found)))

(defn handle-stats [code]
  (if-let [{:keys [url hits]} (get-in @state [:links code])]
    (json-response 200 {:code code :url url :hits hits})
    not-found))

(defn handler [{:keys [request-method uri] :as request}]
  (cond
    (and (= :post request-method) (= "/shorten" uri)) (handle-shorten request)
    (not= :get request-method) not-found
    :else (if-let [[_ code] (re-matches #"/stats/([0-9a-z]+)" uri)]
            (handle-stats code)
            (if-let [[_ code] (re-matches #"/([0-9a-z]+)" uri)]
              (handle-redirect code)
              not-found))))

(defn -main []
  (let [port (parse-long (or (System/getenv "PORT") "8080"))]
    (http/run-server handler {:port port})
    (println "listening on" port)))
