package main

import (
	"encoding/json"
	"io"
	"log"
	"net/http"
	"os"
	"strconv"
	"strings"
	"sync"
)

type link struct {
	url  string
	hits int
}

type store struct {
	mu    sync.Mutex
	next  uint64
	links map[string]*link
}

func newStore() *store {
	return &store{next: 1, links: make(map[string]*link)}
}

func (s *store) add(url string) string {
	s.mu.Lock()
	defer s.mu.Unlock()
	code := strconv.FormatUint(s.next, 36)
	s.next++
	s.links[code] = &link{url: url}
	return code
}

func (s *store) hit(code string) (string, bool) {
	s.mu.Lock()
	defer s.mu.Unlock()
	l, ok := s.links[code]
	if !ok {
		return "", false
	}
	l.hits++
	return l.url, true
}

func (s *store) get(code string) (link, bool) {
	s.mu.Lock()
	defer s.mu.Unlock()
	l, ok := s.links[code]
	if !ok {
		return link{}, false
	}
	return *l, true
}

type server struct {
	store *store
}

func (srv *server) routes() http.Handler {
	mux := http.NewServeMux()
	mux.HandleFunc("POST /shorten", srv.handleShorten)
	mux.HandleFunc("GET /stats/{code}", srv.handleStats)
	mux.HandleFunc("GET /{code}", srv.handleRedirect)
	mux.HandleFunc("/", func(w http.ResponseWriter, r *http.Request) {
		writeError(w, http.StatusNotFound, "not-found")
	})
	return mux
}

func (srv *server) handleShorten(w http.ResponseWriter, r *http.Request) {
	data, err := io.ReadAll(http.MaxBytesReader(w, r.Body, 1<<20))
	if err != nil {
		writeError(w, http.StatusBadRequest, "invalid-json")
		return
	}

	var body any
	if err := json.Unmarshal(data, &body); err != nil {
		writeError(w, http.StatusBadRequest, "invalid-json")
		return
	}

	obj, _ := body.(map[string]any)
	url, _ := obj["url"].(string)
	if !strings.HasPrefix(url, "http://") && !strings.HasPrefix(url, "https://") {
		writeError(w, http.StatusBadRequest, "invalid-url")
		return
	}

	code := srv.store.add(url)
	writeJSON(w, http.StatusCreated, map[string]string{"code": code, "url": url})
}

func (srv *server) handleRedirect(w http.ResponseWriter, r *http.Request) {
	url, ok := srv.store.hit(r.PathValue("code"))
	if !ok {
		writeError(w, http.StatusNotFound, "not-found")
		return
	}
	w.Header().Set("Location", url)
	w.WriteHeader(http.StatusFound)
}

func (srv *server) handleStats(w http.ResponseWriter, r *http.Request) {
	code := r.PathValue("code")
	l, ok := srv.store.get(code)
	if !ok {
		writeError(w, http.StatusNotFound, "not-found")
		return
	}
	writeJSON(w, http.StatusOK, struct {
		Code string `json:"code"`
		URL  string `json:"url"`
		Hits int    `json:"hits"`
	}{code, l.url, l.hits})
}

func writeError(w http.ResponseWriter, status int, msg string) {
	writeJSON(w, status, map[string]string{"error": msg})
}

func writeJSON(w http.ResponseWriter, status int, v any) {
	w.Header().Set("Content-Type", "application/json")
	w.WriteHeader(status)
	enc := json.NewEncoder(w)
	enc.SetEscapeHTML(false)
	if err := enc.Encode(v); err != nil {
		log.Printf("writing response: %v", err)
	}
}

func main() {
	port := os.Getenv("PORT")
	if port == "" {
		log.Fatal("PORT must be set")
	}

	srv := &server{store: newStore()}
	log.Fatal(http.ListenAndServe(":"+port, srv.routes()))
}
