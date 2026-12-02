# Task spec

Five small programs. Each one reads its input as described, writes to stdout, and exits 0. Every output line ends with `\n`. Inputs live in `inputs/`.

## 1. payments

Usage: `payments <path-to-json>`

The file is a JSON array of payment objects:

```json
{"id": "pay_00001", "merchant": "acme", "amount_cents": 12345, "status": "settled", "created_at": "2026-03-04T10:15:00Z"}
```

`status` is one of `settled`, `pending`, `failed`, `refunded`. `amount_cents` is a non-negative integer.

Consider only `settled` payments. Group them by merchant and compute, per merchant, the number of payments and the total in cents.

Print the top 5 merchants, ordered by total descending, ties broken by merchant name ascending:

```
<merchant>\t<count>\t<total>
```

Then one summary line over all settled payments:

```
TOTAL\t<count>\t<total>
```

`<total>` is formatted as dollars with exactly two decimal places and no thousands separator: `12345` cents prints as `123.45`, `5` prints as `0.05`, `100000000` prints as `1000000.00`. Totals can exceed 2^31.

## 2. wordfreq

Usage: `wordfreq <n> < text`

Read all of stdin. Lowercase it (ASCII letters only need to be handled). A word is a maximal run of ASCII letters `a`-`z`; every other character, including digits, apostrophes and non-ASCII letters, is a separator. Ignore words shorter than 3 letters.

Print the `n` most frequent words, ordered by count descending, ties broken by word ascending:

```
<word> <count>
```

If there are fewer than `n` distinct words, print them all.

## 3. ledger

Usage: `ledger < commands`

Process commands from stdin, one per line, against an in-memory set of accounts. Split each line on runs of whitespace, ignoring leading and trailing whitespace. Skip blank lines without printing anything. Accounts start with a balance of 0.

Commands:

| command | args | success output |
|---|---|---|
| `open` | `<account>` | `ok` |
| `deposit` | `<account> <amount>` | `ok` |
| `withdraw` | `<account> <amount>` | `ok` |
| `transfer` | `<from> <to> <amount>` | `ok` |
| `balance` | `<account>` | `balance <account> <cents>` |

`<amount>` is valid only if it matches `^[1-9][0-9]{0,11}$`. Balances are integers in cents.

On failure print `error <reason>` and change nothing. When several errors apply, report the first one in this order:

1. `unknown-command`: the command name isn't in the table, or the number of args is wrong
2. `invalid-amount`: the amount doesn't match the pattern above
3. `account-exists`: `open` on an account that already exists
4. `unknown-account`: an account named in the command doesn't exist (for `transfer`, check `<from>` first, then `<to>`)
5. `same-account`: `transfer` where `<from>` equals `<to>`
6. `insufficient-funds`: `withdraw` or `transfer` larger than the balance of the account being debited

A transfer either moves the full amount or changes nothing.

## 4. shortener

An HTTP service sending/receiving JSON. Listen on the port given by the `PORT` environment variable. All responses with a body are `Content-Type: application/json`. State is in memory and must be safe under concurrent requests.

- `POST /shorten` with body `{"url": "<url>"}`
  - Body isn't valid JSON: `400 {"error": "invalid-json"}`
  - Body isn't an object, `url` is missing or not a string, or `url` doesn't start with `http://` or `https://`: `400 {"error": "invalid-url"}`
  - Otherwise: `201 {"code": "<code>", "url": "<url>"}`. Codes come from a counter starting at 1, written in lowercase base 36: `1`, `2`, ... `9`, `a`, `b`, ... `z`, `10`, ... Shortening the same URL twice gives two codes.
- `GET /<code>`: `302` with `Location: <url>` and no particular body; each redirect counts as one hit. Unknown code: `404 {"error": "not-found"}`.
- `GET /stats/<code>`: `200 {"code": "<code>", "url": "<url>", "hits": <n>}`. Unknown code: `404 {"error": "not-found"}`.
- Any other path: `404 {"error": "not-found"}`. Behavior for a wrong method on a known path is unspecified.

## 5. tree

Usage: `tree < json`

Read one JSON document from stdin. The root is an object or an array. Object keys match `[a-z_]+`. Numbers are integers. Strings contain only printable ASCII with no `"` or `\`.

Print one line per leaf:

```
<path> <value>
```

A leaf is a string, number, `true`, `false`, `null`, an empty object or an empty array. `<value>` is the JSON form of the leaf: strings in double quotes, `{}` and `[]` for empty containers.

`<path>` is built from the root down. A key under the root object is written as itself (`service`); a key under any other object is appended with a dot (`limits.daily`); an array index is appended in brackets (`regions[0]`, `matrix[2][0]`). Elements of a root array start with their index (`[0].name`).

Sort the lines by path, comparing paths byte by byte.
