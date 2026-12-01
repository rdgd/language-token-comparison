import json, random

rng = random.Random(42)
merchants = ["acme", "blue-bottle", "corner-deli", "delta-air", "evergreen",
             "fjord-books", "gamma-gym", "harbor-fuel", "iris-florist", "juniper-tea"]
statuses = ["settled"] * 6 + ["pending", "failed", "refunded"]
payments = []
for i in range(1, 501):
    payments.append({
        "id": f"pay_{i:05d}",
        "merchant": rng.choice(merchants),
        "amount_cents": rng.randint(50, 250000),
        "status": rng.choice(statuses),
        "created_at": f"2026-{rng.randint(1, 11):02d}-{rng.randint(1, 28):02d}T{rng.randint(0, 23):02d}:{rng.randint(0, 59):02d}:00Z",
    })
# two merchants with identical settled totals, to exercise the tie-break
payments += [
    {"id": "pay_90001", "merchant": "zeta-tie", "amount_cents": 99999999, "status": "settled", "created_at": "2026-11-01T00:00:00Z"},
    {"id": "pay_90002", "merchant": "omega-tie", "amount_cents": 99999999, "status": "settled", "created_at": "2026-11-01T00:00:00Z"},
    {"id": "pay_90003", "merchant": "omega-tie", "amount_cents": 5, "status": "failed", "created_at": "2026-11-01T00:00:00Z"},
]
json.dump(payments, open("inputs/payments.json", "w"), indent=2)

tree = {
    "service": "ledger",
    "version": 3,
    "enabled": True,
    "owner": None,
    "regions": [
        {"name": "us_east", "replicas": 3, "zones": ["a", "b", "c"]},
        {"name": "eu_west", "replicas": 2, "zones": [], "flags": {}},
    ],
    "limits": {"daily": {"count": 1000, "amount_cents": 5000000}, "per_txn": {"amount_cents": 250000}},
    "matrix": [[1, 2], [], [[3]]],
    "aliases": {},
    "zz_last": "end",
    "a_first": [True, False, None, "x y z"],
}
json.dump(tree, open("inputs/tree.json", "w"), indent=2)
