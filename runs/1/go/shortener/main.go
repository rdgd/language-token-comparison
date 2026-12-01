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
	next  int64
	links map[string]*link
}

func newStore() *store {
	return &store{next: 1, links: make(map[string]*link)}
}

func (s *store) add(url string) string {
	s.mu.Lock()
	defer s.mu.Unlock()
	code := strconv.FormatInt(s.next, 36)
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

func writeJSON(w http.ResponseWriter, status int, v any) {
	w.Header().Set("Content-Type", "application/json")
	w.WriteHeader(status)
	enc := json.NewEncoder(w)
	enc.SetEscapeHTML(false)
	if err := enc.Encode(v); err != nil {
		log.Printf("write response: %v", err)
	}
}

func writeError(w http.ResponseWriter, status int, code string) {
	writeJSON(w, status, map[string]string{"error": code})
}

func (s *store) handleShorten(w http.ResponseWriter, r *http.Request) {
	body, err := io.ReadAll(http.MaxBytesReader(w, r.Body, 1<<20))
	if err != nil {
		writeError(w, http.StatusBadRequest, "invalid-json")
		return
	}

	var payload any
	if err := json.Unmarshal(body, &payload); err != nil {
		writeError(w, http.StatusBadRequest, "invalid-json")
		return
	}

	obj, _ := payload.(map[string]any)
	url, _ := obj["url"].(string)
	if !strings.HasPrefix(url, "http://") && !strings.HasPrefix(url, "https://") {
		writeError(w, http.StatusBadRequest, "invalid-url")
		return
	}

	code := s.add(url)
	writeJSON(w, http.StatusCreated, map[string]string{"code": code, "url": url})
}

func (s *store) handleRedirect(w http.ResponseWriter, r *http.Request) {
	url, ok := s.hit(r.PathValue("code"))
	if !ok {
		writeError(w, http.StatusNotFound, "not-found")
		return
	}
	w.Header().Set("Location", url)
	w.WriteHeader(http.StatusFound)
}

func (s *store) handleStats(w http.ResponseWriter, r *http.Request) {
	code := r.PathValue("code")
	l, ok := s.get(code)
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

func main() {
	port := os.Getenv("PORT")
	if port == "" {
		log.Fatal("PORT is not set")
	}

	s := newStore()
	mux := http.NewServeMux()
	mux.HandleFunc("POST /shorten", s.handleShorten)
	mux.HandleFunc("GET /stats/{code}", s.handleStats)
	mux.HandleFunc("GET /{code}", s.handleRedirect)
	mux.HandleFunc("/", func(w http.ResponseWriter, r *http.Request) {
		writeError(w, http.StatusNotFound, "not-found")
	})

	log.Fatal(http.ListenAndServe(":"+port, mux))
}
