package main

import (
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

func main() {
	dec := json.NewDecoder(os.Stdin)
	dec.UseNumber()

	var root any
	if err := dec.Decode(&root); err != nil {
		log.Fatal(err)
	}

	var leaves []leaf
	walk(root, "", true, &leaves)

	slices.SortFunc(leaves, func(a, b leaf) int {
		return strings.Compare(a.path, b.path)
	})

	for _, l := range leaves {
		fmt.Printf("%s %s\n", l.path, l.value)
	}
}

func walk(node any, path string, isRoot bool, leaves *[]leaf) {
	switch v := node.(type) {
	case map[string]any:
		if len(v) == 0 {
			*leaves = append(*leaves, leaf{path, "{}"})
			return
		}
		for key, child := range v {
			childPath := key
			if !isRoot {
				childPath = path + "." + key
			}
			walk(child, childPath, false, leaves)
		}
	case []any:
		if len(v) == 0 {
			*leaves = append(*leaves, leaf{path, "[]"})
			return
		}
		for i, child := range v {
			walk(child, path+"["+strconv.Itoa(i)+"]", false, leaves)
		}
	case string:
		*leaves = append(*leaves, leaf{path, strconv.Quote(v)})
	case json.Number:
		*leaves = append(*leaves, leaf{path, v.String()})
	case bool:
		*leaves = append(*leaves, leaf{path, strconv.FormatBool(v)})
	case nil:
		*leaves = append(*leaves, leaf{path, "null"})
	default:
		panic(fmt.Sprintf("unexpected JSON value of type %T", v))
	}
}
