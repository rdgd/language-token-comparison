package main

import (
	"bufio"
	"cmp"
	"encoding/json"
	"fmt"
	"log"
	"os"
	"slices"
	"strconv"
)

type leaf struct {
	path  string
	value string
}

func flatten(path string, v any, root bool, leaves []leaf) []leaf {
	switch v := v.(type) {
	case map[string]any:
		if len(v) == 0 && !root {
			return append(leaves, leaf{path, "{}"})
		}
		for key, child := range v {
			childPath := key
			if !root {
				childPath = path + "." + key
			}
			leaves = flatten(childPath, child, false, leaves)
		}
		return leaves
	case []any:
		if len(v) == 0 && !root {
			return append(leaves, leaf{path, "[]"})
		}
		for i, child := range v {
			leaves = flatten(path+"["+strconv.Itoa(i)+"]", child, false, leaves)
		}
		return leaves
	case string:
		return append(leaves, leaf{path, strconv.Quote(v)})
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
	var doc any
	if err := dec.Decode(&doc); err != nil {
		log.Fatalf("parse input: %v", err)
	}

	leaves := flatten("", doc, true, nil)
	slices.SortFunc(leaves, func(a, b leaf) int {
		return cmp.Compare(a.path, b.path)
	})

	out := bufio.NewWriter(os.Stdout)
	defer out.Flush()
	for _, l := range leaves {
		fmt.Fprintf(out, "%s %s\n", l.path, l.value)
	}
}
