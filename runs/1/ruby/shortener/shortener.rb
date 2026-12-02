require "json"
require "sinatra"

set :port, ENV.fetch("PORT")
set :environment, :production
set :server, :puma

STORE_LOCK = Mutex.new
LINKS = {}
counter = 0

helpers do
  def json_response(status_code, body)
    content_type :json
    halt status_code, JSON.generate(body)
  end

  def find_link(code)
    STORE_LOCK.synchronize { yield LINKS[code] if LINKS.key?(code) }
  end
end

post "/shorten" do
  request.body.rewind
  payload = begin
    JSON.parse(request.body.read)
  rescue JSON::ParserError
    json_response 400, error: "invalid-json"
  end

  url = payload["url"] if payload.is_a?(Hash)
  json_response 400, error: "invalid-url" unless url.is_a?(String) && url.start_with?("http://", "https://")

  code = STORE_LOCK.synchronize do
    counter += 1
    counter.to_s(36).tap { |new_code| LINKS[new_code] = { url: url, hits: 0 } }
  end

  json_response 201, code: code, url: url
end

get "/stats/:code" do
  link = find_link(params[:code]) { |entry| entry.dup }
  json_response 404, error: "not-found" unless link

  json_response 200, code: params[:code], url: link[:url], hits: link[:hits]
end

get "/:code" do
  url = find_link(params[:code]) do |entry|
    entry[:hits] += 1
    entry[:url]
  end
  json_response 404, error: "not-found" unless url

  redirect url, 302
end

not_found do
  content_type :json
  JSON.generate(error: "not-found")
end
