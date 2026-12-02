require "json"
require "webrick"

class LinkStore
  Link = Struct.new(:url, :hits)

  def initialize
    @links = {}
    @counter = 0
    @lock = Mutex.new
  end

  def shorten(url)
    @lock.synchronize do
      @counter += 1
      code = @counter.to_s(36)
      @links[code] = Link.new(url, 0)
      code
    end
  end

  def visit(code)
    @lock.synchronize do
      link = @links[code] or return
      link.hits += 1
      link.url
    end
  end

  def stats(code)
    @lock.synchronize do
      link = @links[code] or return
      { code: code, url: link.url, hits: link.hits }
    end
  end
end

class Shortener
  def initialize(store)
    @store = store
  end

  def call(request, response)
    case [request.request_method, request.path]
    in ["POST", "/shorten"]
      shorten(request.body.to_s, response)
    in ["GET", %r{\A/stats/([^/]+)\z}]
      stats(Regexp.last_match(1), response)
    in ["GET", %r{\A/([^/]+)\z}]
      redirect(Regexp.last_match(1), response)
    else
      respond(response, 404, error: "not-found")
    end
  end

  private

  def shorten(body, response)
    payload = JSON.parse(body)
    url = payload["url"] if payload.is_a?(Hash)
    return respond(response, 400, error: "invalid-url") unless url.is_a?(String) && url.start_with?("http://", "https://")

    respond(response, 201, code: @store.shorten(url), url: url)
  rescue JSON::ParserError
    respond(response, 400, error: "invalid-json")
  end

  def stats(code, response)
    stats = @store.stats(code)
    stats ? respond(response, 200, stats) : respond(response, 404, error: "not-found")
  end

  def redirect(code, response)
    url = @store.visit(code)
    return respond(response, 404, error: "not-found") unless url

    response.status = 302
    response["Location"] = url
  end

  def respond(response, status, body)
    response.status = status
    response.content_type = "application/json"
    response.body = JSON.generate(body)
  end
end

server = WEBrick::HTTPServer.new(
  Port: Integer(ENV.fetch("PORT")),
  Logger: WEBrick::Log.new($stderr, WEBrick::Log::WARN),
  AccessLog: []
)
server.mount_proc("/", Shortener.new(LinkStore.new))
%w[INT TERM].each { |signal| trap(signal) { server.shutdown } }
server.start
