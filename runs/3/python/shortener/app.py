import json
import os
import string
import threading
from dataclasses import dataclass

from flask import Flask, Response, jsonify, request

DIGITS = string.digits + string.ascii_lowercase


@dataclass
class Link:
    url: str
    hits: int = 0


def to_base36(number: int) -> str:
    code = ""
    while number:
        number, remainder = divmod(number, 36)
        code = DIGITS[remainder] + code
    return code


class Store:
    def __init__(self) -> None:
        self.lock = threading.Lock()
        self.counter = 0
        self.links: dict[str, Link] = {}

    def add(self, url: str) -> str:
        with self.lock:
            self.counter += 1
            code = to_base36(self.counter)
            self.links[code] = Link(url)
            return code

    def hit(self, code: str) -> str | None:
        with self.lock:
            link = self.links.get(code)
            if link is None:
                return None
            link.hits += 1
            return link.url

    def stats(self, code: str) -> Link | None:
        with self.lock:
            link = self.links.get(code)
            return None if link is None else Link(link.url, link.hits)


app = Flask(__name__)
store = Store()


def error(reason: str, status: int) -> tuple[Response, int]:
    return jsonify(error=reason), status


@app.post("/shorten")
def shorten() -> tuple[Response, int]:
    try:
        body = json.loads(request.get_data())
    except ValueError:
        return error("invalid-json", 400)

    url = body.get("url") if isinstance(body, dict) else None
    if not isinstance(url, str) or not url.startswith(("http://", "https://")):
        return error("invalid-url", 400)

    return jsonify(code=store.add(url), url=url), 201


@app.get("/stats/<code>")
def stats(code: str) -> Response | tuple[Response, int]:
    link = store.stats(code)
    if link is None:
        return error("not-found", 404)
    return jsonify(code=code, url=link.url, hits=link.hits)


@app.get("/<code>")
def follow(code: str) -> Response | tuple[Response, int]:
    url = store.hit(code)
    if url is None:
        return error("not-found", 404)
    return Response(status=302, headers={"Location": url})


@app.errorhandler(404)
def not_found(_: Exception) -> tuple[Response, int]:
    return error("not-found", 404)


if __name__ == "__main__":
    app.run(host="0.0.0.0", port=int(os.environ["PORT"]), threaded=True)
