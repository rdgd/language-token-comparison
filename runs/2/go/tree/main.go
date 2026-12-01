package main

import (
	"bufio"
	"encoding/json"
	"fmt"
	"log"
	"os"
	"slices"
	"strconv"
	"strings"
)

type leaf struct {
	path  string
	value string
}

func collect(path string, v any, leaves []leaf) []leaf {
	switch v := v.(type) {
	case map[string]any:
		if len(v) == 0 {
			return append(leaves, leaf{path, "{}"})
		}
		for k, child := range v {
			childPath := k
			if path != "" {
				childPath = path + "." + k
			}
			leaves = collect(childPath, child, leaves)
		}
		return leaves
	case []any:
		if len(v) == 0 {
			return append(leaves, leaf{path, "[]"})
		}
		for i, child := range v {
			leaves = collect(path+"["+strconv.Itoa(i)+"]", child, leaves)
		}
		return leaves
	case string:
		return append(leaves, leaf{path, `"` + v + `"`})
	case json.Number:
		return append(leaves, leaf{path, v.String()})
	case bool:
		return append(leaves, leaf{path, strconv.FormatBool(v)})
	case nil:
		return append(leaves, leaf{path, "null"})
	default:
		panic(fmt.Sprintf("unexpected JSON value of type %T", v))
	}
}

func main() {
	log.SetFlags(0)
	dec := json.NewDecoder(os.Stdin)
	dec.UseNumber()

	var root any
	if err := dec.Decode(&root); err != nil {
		log.Fatalf("parse input: %v", err)
	}

	leaves := collect("", root, nil)
	slices.SortFunc(leaves, func(a, b leaf) int {
		return strings.Compare(a.path, b.path)
	})

	out := bufio.NewWriter(os.Stdout)
	defer out.Flush()
	for _, l := range leaves {
		fmt.Fprintf(out, "%s %s\n", l.path, l.value)
	}
}
