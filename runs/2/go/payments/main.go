package main

import (
	"cmp"
	"encoding/json"
	"fmt"
	"log"
	"os"
	"slices"
)

type payment struct {
	Merchant    string `json:"merchant"`
	AmountCents int64  `json:"amount_cents"`
	Status      string `json:"status"`
}

type merchantTotal struct {
	name  string
	count int
	total int64
}

func formatCents(cents int64) string {
	return fmt.Sprintf("%d.%02d", cents/100, cents%100)
}

func main() {
	log.SetFlags(0)
	if len(os.Args) != 2 {
		log.Fatal("usage: payments <path-to-json>")
	}

	data, err := os.ReadFile(os.Args[1])
	if err != nil {
		log.Fatal(err)
	}

	var payments []payment
	if err := json.Unmarshal(data, &payments); err != nil {
		log.Fatalf("parse %s: %v", os.Args[1], err)
	}

	byMerchant := make(map[string]*merchantTotal)
	var all merchantTotal
	for _, p := range payments {
		if p.Status != "settled" {
			continue
		}
		m, ok := byMerchant[p.Merchant]
		if !ok {
			m = &merchantTotal{name: p.Merchant}
			byMerchant[p.Merchant] = m
		}
		m.count++
		m.total += p.AmountCents
		all.count++
		all.total += p.AmountCents
	}

	merchants := make([]*merchantTotal, 0, len(byMerchant))
	for _, m := range byMerchant {
		merchants = append(merchants, m)
	}
	slices.SortFunc(merchants, func(a, b *merchantTotal) int {
		return cmp.Or(cmp.Compare(b.total, a.total), cmp.Compare(a.name, b.name))
	})

	for _, m := range merchants[:min(5, len(merchants))] {
		fmt.Printf("%s\t%d\t%s\n", m.name, m.count, formatCents(m.total))
	}
	fmt.Printf("TOTAL\t%d\t%s\n", all.count, formatCents(all.total))
}
