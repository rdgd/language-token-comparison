require "json"
require "webrick"

class Store
  Link = Struct.new(:url, :hits)

  def initialize
    @links = {}
    @next_id = 1
    @mutex = Mutex.new
  end

  def add(url)
    @mutex.synchronize do
      code = @next_id.to_s(36)
      @next_id += 1
      @links[code] = Link.new(url, 0)
      code
    end
  end

  def visit(code)
    @mutex.synchronize do
      link = @links[code]
      link&.hits += 1
      link&.url
    end
  end

  def stats(code)
    @mutex.synchronize { @links[code]&.dup }
  end
end

class Shortener
  def initialize(store)
    @store = store
  end

  def call(request, response)
    case [request.request_method, request.path]
    in ["POST", "/shorten"] then shorten(request, response)
    in ["GET", %r{\A/stats/([0-9a-z]+)\z}] then stats(response, $1)
    in ["GET", %r{\A/([0-9a-z]+)\z}] then redirect(response, $1)
    else json(response, 404, error: "not-found")
    end
  end

  private

  def shorten(request, response)
    body = JSON.parse(request.body.to_s)
    url = body["url"] if body.is_a?(Hash)
    return json(response, 400, error: "invalid-url") unless url.is_a?(String) && url.start_with?("http://", "https://")

    json(response, 201, code: @store.add(url), url: url)
  rescue JSON::ParserError
    json(response, 400, error: "invalid-json")
  end

  def redirect(response, code)
    url = @store.visit(code)
    return json(response, 404, error: "not-found") unless url

    response.status = 302
    response["Location"] = url
  end

  def stats(response, code)
    link = @store.stats(code)
    return json(response, 404, error: "not-found") unless link

    json(response, 200, code: code, url: link.url, hits: link.hits)
  end

  def json(response, status, payload)
    response.status = status
    response.content_type = "application/json"
    response.body = JSON.generate(payload)
  end
end

server = WEBrick::HTTPServer.new(
  Port: Integer(ENV.fetch("PORT")),
  Logger: WEBrick::Log.new($stderr, WEBrick::Log::WARN),
  AccessLog: []
)
app = Shortener.new(Store.new)
server.mount_proc("/") { |request, response| app.call(request, response) }

%w[INT TERM].each { |signal| trap(signal) { server.shutdown } }
server.start
