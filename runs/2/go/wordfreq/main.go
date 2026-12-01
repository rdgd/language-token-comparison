package main

import (
	"bufio"
	"cmp"
	"fmt"
	"io"
	"log"
	"os"
	"slices"
	"strconv"
	"strings"
)

type wordCount struct {
	word  string
	count int
}

func isLetter(r rune) bool {
	return r >= 'a' && r <= 'z'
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

	input, err := io.ReadAll(os.Stdin)
	if err != nil {
		log.Fatal(err)
	}

	counts := make(map[string]int)
	words := strings.FieldsFunc(strings.ToLower(string(input)), func(r rune) bool {
		return !isLetter(r)
	})
	for _, w := range words {
		if len(w) >= 3 {
			counts[w]++
		}
	}

	ranked := make([]wordCount, 0, len(counts))
	for w, c := range counts {
		ranked = append(ranked, wordCount{w, c})
	}
	slices.SortFunc(ranked, func(a, b wordCount) int {
		return cmp.Or(cmp.Compare(b.count, a.count), cmp.Compare(a.word, b.word))
	})

	out := bufio.NewWriter(os.Stdout)
	defer out.Flush()
	for _, wc := range ranked[:min(n, len(ranked))] {
		fmt.Fprintf(out, "%s %d\n", wc.word, wc.count)
	}
}
