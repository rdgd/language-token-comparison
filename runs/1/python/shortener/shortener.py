import json
import os
import threading
from dataclasses import dataclass

from flask import Flask, Response, jsonify, request

app = Flask(__name__)


@dataclass
class Link:
    url: str
    hits: int = 0


links: dict[str, Link] = {}
counter = 0
lock = threading.Lock()


def to_base36(number: int) -> str:
    digits = "0123456789abcdefghijklmnopqrstuvwxyz"
    encoded = ""
    while number:
        number, remainder = divmod(number, 36)
        encoded = digits[remainder] + encoded
    return encoded


def error(reason: str, status: int) -> tuple[Response, int]:
    return jsonify(error=reason), status


@app.post("/shorten")
def shorten() -> tuple[Response, int]:
    global counter
    try:
        body = json.loads(request.get_data())
    except ValueError:
        return error("invalid-json", 400)

    url = body.get("url") if isinstance(body, dict) else None
    if not isinstance(url, str) or not url.startswith(("http://", "https://")):
        return error("invalid-url", 400)

    with lock:
        counter += 1
        code = to_base36(counter)
        links[code] = Link(url)
    return jsonify(code=code, url=url), 201


@app.get("/<code>")
def follow(code: str) -> Response | tuple[Response, int]:
    with lock:
        link = links.get(code)
        if link is None:
            return error("not-found", 404)
        link.hits += 1
    return Response(status=302, headers={"Location": link.url})


@app.get("/stats/<code>")
def stats(code: str) -> tuple[Response, int]:
    with lock:
        link = links.get(code)
        if link is None:
            return error("not-found", 404)
        return jsonify(code=code, url=link.url, hits=link.hits), 200


@app.errorhandler(404)
def not_found(_: Exception) -> tuple[Response, int]:
    return error("not-found", 404)


if __name__ == "__main__":
    app.run(host="0.0.0.0", port=int(os.environ["PORT"]), threaded=True)
