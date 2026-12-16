# language-token-comparison

How many tokens does the same small program take in Clojure, Go, Java, Python, Ruby and TypeScript?

Five tasks, three independent implementations per language. Each was checked against the same expected output, then run through a tokenizer.

## Results

Median o200k tokens per task over three runs (min–max in brackets). The full tables, including cl100k tokens, lines and characters, are in [results/counts.md](results/counts.md). Every per-file measurement is in [results/measurements.csv](results/measurements.csv), and [results/composition.md](results/composition.md) breaks the tokens down by kind (brackets, punctuation, words).

| task | Clojure | Go | Java | Python | Ruby | TypeScript |
|---|---:|---:|---:|---:|---:|---:|
| payments | 261 (255–273) | 457 (451–457) | 447 (443–486) | 228 (228–239) | 183 (182–198) | 441 (408–489) |
| wordfreq | 114 (106–115) | 355 (279–400) | 312 (249–350) | 109 (108–121) | 72 (65–72) | 224 (209–246) |
| ledger | 500 (469–505) | 848 (837–874) | 811 (788–819) | 518 (506–524) | 482 (470–536) | 817 (618–855) |
| shortener | 694 (662–699) | 860 (849–894) | 902 (887–939) | 486 (486–609) | 436 (411–445) | 399 (390–421) |
| tree | 167 (163–169) | 443 (440–455) | 298 (279–337) | 178 (178–181) | 164 (156–171) | 285 (284–289) |
| total | 1735 | 2941 | 2790 | 1522 | 1334 | 2155 |
| total vs smallest | 1.30x | 2.20x | 2.09x | 1.14x | 1.00x | 1.62x |
| without shortener vs smallest | 1.12x | 2.27x | 2.06x | 1.12x | 1.00x | 1.90x |

## Methodology 

[SPEC.md](SPEC.md) defines the five tasks with exact input and output, and [inputs/](inputs/) holds the test inputs (`payments.json` and `tree.json` come from `tools/gen_inputs.py`).

The implementations in `runs/<n>/<language>/<task>/` were written by AI coding agents (Claude), one agent per language per run, eighteen in all. Each agent got the same brief: write it the way an experienced developer in that language would for a codebase colleagues review, idiomatic, no comments, no code golf, one source file per task. The agents weren't told the code would be measured, and none of them saw another agent's code. Language-specific rules:

- Clojure: data.json or cheshire for JSON, a lightweight HTTP stack of the agent's choice.
- Go: standard library only.
- Java 21: standard library plus Jackson for JSON, a lightweight HTTP option of the agent's choice.
- Python: standard library plus Flask for the HTTP service, type hints on function signatures.
- Ruby (written for 3.3, checked on 4.0): standard library plus a lightweight HTTP library of the agent's choice, gems installed with Bundler.
- TypeScript: must pass `tsc --noEmit --strict`, Node standard library plus a lightweight HTTP library of the agent's choice.

`tools/check.sh` and `tools/check_shortener.py` run every implementation and compare its output with the others. All eighteen produce the same output on every task; [results/checks.txt](results/checks.txt) is the log. `tools/count.py` counts tokens with [tiktoken](https://github.com/openai/tiktoken) and writes the results files. Only the task's source file is counted, not build files or run scripts.

## Caveats

- The tokenizers are OpenAI's. Not all tokenizers are created equal. 
- AI agents wrote the code. It's what a model considers idiomatic, not a sample of human-written code.
- The shortener result depends on library choice. Python (Flask), Ruby (Sinatra) and TypeScript (Hono) used libraries with routing built in. Clojure (http-kit), Go (net/http) and Java (com.sun.net.httpserver) did their own routing.
- Five small tasks don't cover much of what real programs do.

## Running it

Needs the `clojure` CLI, Go 1.26, Java 21, Python 3.13 with `uv`, Ruby 4.0 with Bundler and Node 24. With [Nix](https://nixos.org), `nix develop` opens a shell with all of them.

```sh
tools/setup.sh   # npm packages, Jackson jars, Clojure deps, Ruby gems
tools/check.sh runs/1
python3 tools/check_shortener.py runs/1
uv run --with tiktoken python tools/count.py > results/counts.md
uv run --with tiktoken python tools/composition.py > results/composition.md
```
