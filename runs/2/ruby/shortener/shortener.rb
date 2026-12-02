require "json"
require "sinatra"

set :port, Integer(ENV.fetch("PORT", 4567))

class LinkStore
  Link = Struct.new(:code, :url, :hits)

  def initialize
    @links = {}
    @counter = 0
    @lock = Mutex.new
  end

  def create(url)
    @lock.synchronize do
      @counter += 1
      code = @counter.to_s(36)
      @links[code] = Link.new(code, url, 0)
      @links[code].to_h.slice(:code, :url)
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
    @lock.synchronize { @links[code]&.to_h }
  end
end

STORE = LinkStore.new

helpers do
  def json_response(status_code, body)
    content_type :json
    halt status_code, JSON.generate(body)
  end
end

post "/shorten" do
  request.body.rewind
  payload =
    begin
      JSON.parse(request.body.read)
    rescue JSON::ParserError
      json_response 400, error: "invalid-json"
    end

  url = payload["url"] if payload.is_a?(Hash)
  unless url.is_a?(String) && url.start_with?("http://", "https://")
    json_response 400, error: "invalid-url"
  end

  json_response 201, STORE.create(url)
end

get "/stats/:code" do
  link = STORE.stats(params[:code]) or json_response(404, error: "not-found")
  json_response 200, link
end

get "/:code" do
  url = STORE.visit(params[:code]) or json_response(404, error: "not-found")
  redirect url, 302
end

not_found do
  content_type :json
  JSON.generate(error: "not-found")
end
