# language-token-comparison

How many tokens does the same small program take in Clojure, Python, TypeScript, Java, Go and Ruby?

Five tasks, three independent implementations per language. Each was checked against the same expected output, then run through a tokenizer.

## Results

Median o200k tokens per task over three runs (min–max in brackets). The full tables, including cl100k tokens, lines and characters, are in [results/counts.md](results/counts.md). Every per-file measurement is in [results/measurements.csv](results/measurements.csv), and [results/composition.md](results/composition.md) breaks the tokens down by kind (brackets, punctuation, words).

| task | Clojure | Python | TypeScript | Java | Go | Ruby |
|---|---:|---:|---:|---:|---:|---:|
| payments | 261 (255–273) | 228 (228–239) | 441 (408–489) | 447 (443–486) | 457 (451–457) | 179 (179–181) |
| wordfreq | 114 (106–115) | 109 (108–121) | 224 (209–246) | 312 (249–350) | 355 (279–400) | 65 (64–72) |
| ledger | 500 (469–505) | 518 (506–524) | 817 (618–855) | 811 (788–819) | 848 (837–874) | 469 (468–476) |
| shortener | 694 (662–699) | 486 (486–609) | 399 (390–421) | 902 (887–939) | 860 (849–894) | 634 (503–638) |
| tree | 167 (163–169) | 178 (178–181) | 285 (284–289) | 298 (279–337) | 443 (440–455) | 164 (163–169) |
| total | 1735 | 1522 | 2155 | 2790 | 2941 | 1518 |
| total vs Clojure | 1.00x | 0.88x | 1.24x | 1.61x | 1.70x | 0.87x |
| without shortener | 1.00x | 1.00x | 1.69x | 1.84x | 2.02x | 0.85x |

## Methodology 

[SPEC.md](SPEC.md) defines the five tasks with exact input and output, and [inputs/](inputs/) holds the test inputs (`payments.json` and `tree.json` come from `tools/gen_inputs.py`).

The implementations in `runs/<n>/<language>/<task>/` were written by AI coding agents (Claude), one agent per language per run, eighteen in all. Each agent got the same brief: write it the way an experienced developer in that language would for a codebase colleagues review, idiomatic, no comments, no code golf, one source file per task. The agents weren't told the code would be measured, and none of them saw another agent's code. Language-specific rules:

- Python: standard library plus Flask for the HTTP service, type hints on function signatures.
- TypeScript: must pass `tsc --noEmit --strict`, Node standard library plus a lightweight HTTP library of the agent's choice.
- Java 21: standard library plus Jackson for JSON, a lightweight HTTP option of the agent's choice.
- Go: standard library only.
- Clojure: data.json or cheshire for JSON, a lightweight HTTP stack of the agent's choice.
- Ruby 3.3: standard library plus a lightweight HTTP library of the agent's choice, installed with Bundler.

`tools/check.sh` and `tools/check_shortener.py` run every implementation and compare its output with the others. All eighteen produce the same output on every task; [results/checks.txt](results/checks.txt) is the log. `tools/count.py` counts tokens with [tiktoken](https://github.com/openai/tiktoken) and writes the results files. Only the task's source file is counted, not build files or run scripts.

## Caveats

- The tokenizers are OpenAI's. Not all tokenizers are created equal. 
- AI agents wrote the code. It's what a model considers idiomatic, not a sample of human-written code.
- The shortener result depends on library choice. Every Clojure agent picked http-kit and wrote its own routing; every Python and TypeScript agent picked a library with routing built in. Two Ruby agents picked WEBrick and routed by hand; the one that picked Sinatra wrote the shortest Ruby shortener (503 tokens).
- Five small tasks don't cover much of what real programs do.

## Running it

Needs the `clojure` CLI, Python 3.13 with `uv`, Node 24, Java 21, Go 1.26 and Ruby 3.4 with Bundler. With [Nix](https://nixos.org), `nix develop` opens a shell with all of them.

```sh
tools/setup.sh   # npm packages, Jackson jars, Clojure deps, Ruby gems
tools/check.sh runs/1
python3 tools/check_shortener.py runs/1
uv run --with tiktoken python tools/count.py > results/counts.md
```
