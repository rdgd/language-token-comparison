"""Usage: check_shortener.py [runs/N]. Starts each shortener, sends the same request script, and compares (status, location, parsed body)."""
import json, os, subprocess, sys, time, urllib.request, urllib.error
from concurrent.futures import ThreadPoolExecutor

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RUN_DIR = os.path.join(ROOT, sys.argv[1] if len(sys.argv) > 1 else "runs/1")
LANGS = ["clojure", "python", "typescript", "java", "go", "ruby"]

class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *a, **k):
        return None

opener = urllib.request.build_opener(NoRedirect)

def req(port, method, path, body=None):
    data = body.encode() if isinstance(body, str) else None
    r = urllib.request.Request(f"http://127.0.0.1:{port}{path}", data=data, method=method,
                               headers={"Content-Type": "application/json"} if data else {})
    try:
        resp = opener.open(r, timeout=5)
    except urllib.error.HTTPError as e:
        resp = e
    raw = resp.read()
    ctype = resp.headers.get("Content-Type", "")
    parsed = json.loads(raw) if raw and resp.status != 302 else None
    if parsed is not None and "application/json" not in ctype:
        parsed = ("WRONG CONTENT-TYPE", ctype, parsed)
    return resp.status, resp.headers.get("Location"), parsed

SCRIPT = [
    ("POST", "/shorten", '{"url": "https://example.com/a"}'),
    ("POST", "/shorten", '{"url": "http://example.com/b"}'),
    ("POST", "/shorten", '{"url": "https://example.com/a"}'),
    ("POST", "/shorten", "{not json"),
    ("POST", "/shorten", '["https://example.com"]'),
    ("POST", "/shorten", "{}"),
    ("POST", "/shorten", '{"url": 42}'),
    ("POST", "/shorten", '{"url": "ftp://example.com"}'),
    ("GET", "/1", None),
    ("GET", "/1", None),
    ("GET", "/2", None),
    ("GET", "/zz", None),
    ("GET", "/stats/1", None),
    ("GET", "/stats/2", None),
    ("GET", "/stats/3", None),
    ("GET", "/stats/zz", None),
    ("GET", "/nope/deeper", None),
]

def exercise(port):
    results = [req(port, *step) for step in SCRIPT]
    # 40 more shortens in parallel: codes must be unique and cover 4..2b (base 36)
    with ThreadPoolExecutor(8) as ex:
        codes = list(ex.map(lambda i: req(port, "POST", "/shorten", f'{{"url": "https://x.test/{i}"}}')[2]["code"], range(40)))
    results.append(("parallel codes", sorted(codes, key=lambda c: int(c, 36))))
    with ThreadPoolExecutor(8) as ex:
        list(ex.map(lambda _: req(port, "GET", "/a"), range(50)))
    status, _, body = req(port, "GET", "/stats/a")
    results.append((status, body["code"], body["hits"]))
    return results

def main():
    outcomes = {}
    for i, lang in enumerate(LANGS):
        port = 8300 + i
        proc = subprocess.Popen([f"{RUN_DIR}/{lang}/shortener/run.sh"], env={**os.environ, "PORT": str(port)},
                                stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, start_new_session=True)
        try:
            for _ in range(120):
                try:
                    req(port, "GET", "/stats/none"); break
                except Exception:
                    time.sleep(0.5)
            outcomes[lang] = exercise(port)
        except Exception as e:
            outcomes[lang] = f"failed: {e!r}"
        finally:
            os.killpg(proc.pid, 15)
            proc.wait()
    ref = outcomes[LANGS[0]]
    ok = True
    for lang in LANGS[1:]:
        if outcomes[lang] != ref:
            ok = False
            print(f"MISMATCH shortener: {LANGS[0]} vs {lang}")
            if isinstance(outcomes[lang], str) or isinstance(ref, str):
                print("  ", ref if isinstance(ref, str) else "", outcomes[lang] if isinstance(outcomes[lang], str) else "")
                continue
            for a, b, step in zip(ref, outcomes[lang], SCRIPT + [("parallel",), ("hits",)]):
                if a != b:
                    print(f"  {step[:2]}: {a} != {b}")
    print("shortener: all match" if ok else "shortener: mismatches above")
    print(json.dumps(ref, indent=None)[:2000])
    sys.exit(0 if ok else 1)

main()
