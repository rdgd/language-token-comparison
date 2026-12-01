package main

import (
	"bytes"
	"cmp"
	"fmt"
	"io"
	"log"
	"maps"
	"os"
	"slices"
	"strconv"
)

func main() {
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

	words := bytes.FieldsFunc(bytes.ToLower(text), func(r rune) bool {
		return r < 'a' || r > 'z'
	})

	counts := make(map[string]int)
	for _, w := range words {
		if len(w) >= 3 {
			counts[string(w)]++
		}
	}

	sorted := slices.SortedFunc(maps.Keys(counts), func(a, b string) int {
		if c := cmp.Compare(counts[b], counts[a]); c != 0 {
			return c
		}
		return cmp.Compare(a, b)
	})

	for _, w := range sorted[:min(n, len(sorted))] {
		fmt.Printf("%s %d\n", w, counts[w])
	}
}
