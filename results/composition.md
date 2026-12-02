o200k tokens over all three runs of payments, wordfreq, ledger and tree.

| language | tokens | chars | chars per token | whitespace | brackets | other punctuation | words and identifiers |
|---|---:|---:|---:|---:|---:|---:|---:|
| clojure | 3097 | 11012 | 3.56 | 9% | 25% | 17% | 49% |
| python | 3118 | 12864 | 4.13 | 11% | 10% | 22% | 57% |
| typescript | 5165 | 19159 | 3.71 | 9% | 12% | 27% | 52% |
| java | 5619 | 26477 | 4.71 | 10% | 11% | 20% | 60% |
| go | 6296 | 20406 | 3.24 | 14% | 13% | 19% | 54% |
| ruby | 2649 | 9294 | 3.51 | 13% | 10% | 27% | 50% |

Examples:

- `(defn merchant-totals [payments]` → ['(def', 'n', ' merchant', '-t', 'ot', 'als', ' [', 'payments', ']']
- `def merchant_totals(payments):` → ['def', ' merchant', '_tot', 'als', '(pay', 'ments', '):']
- `(let [{:keys [merchant total]} row]` → ['(let', ' [{', ':', 'keys', ' [', 'merchant', ' total', ']}', ' row', ']']
- `merchant-totals` → ['merchant', '-t', 'ot', 'als']
- `merchant_totals` → ['merchant', '_tot', 'als']
