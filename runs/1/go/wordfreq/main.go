package main

import (
	"bufio"
	"bytes"
	"cmp"
	"fmt"
	"io"
	"log"
	"os"
	"slices"
	"strconv"
)

type wordCount struct {
	word  string
	count int
}

func isLetter(c byte) bool {
	return c >= 'a' && c <= 'z'
}

func countWords(text []byte) map[string]int {
	counts := make(map[string]int)
	for i := 0; i < len(text); {
		if !isLetter(text[i]) {
			i++
			continue
		}
		start := i
		for i < len(text) && isLetter(text[i]) {
			i++
		}
		if i-start >= 3 {
			counts[string(text[start:i])]++
		}
	}
	return counts
}

func main() {
	log.SetFlags(0)
	if len(os.Args) != 2 {
		log.Fatal("usage: wordfreq <n>")
	}
	n, err := strconv.Atoi(os.Args[1])
	if err != nil || n < 0 {
		log.Fatalf("invalid n: %q", os.Args[1])
	}

	text, err := io.ReadAll(os.Stdin)
	if err != nil {
		log.Fatal(err)
	}

	counts := countWords(bytes.ToLower(text))
	words := make([]wordCount, 0, len(counts))
	for w, c := range counts {
		words = append(words, wordCount{w, c})
	}
	slices.SortFunc(words, func(a, b wordCount) int {
		return cmp.Or(cmp.Compare(b.count, a.count), cmp.Compare(a.word, b.word))
	})

	out := bufio.NewWriter(os.Stdout)
	defer out.Flush()
	for _, w := range words[:min(n, len(words))] {
		fmt.Fprintf(out, "%s %d\n", w.word, w.count)
	}
}
