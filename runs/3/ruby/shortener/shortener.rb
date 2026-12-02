require "sinatra/base"
require "json"

class Shortener < Sinatra::Base
  set :port, ENV.fetch("PORT", 4567).to_i
  set :bind, "0.0.0.0"
  set :server, :puma
  set :show_exceptions, false

  LINKS = {}
  LOCK = Mutex.new

  before { content_type :json }

  helpers do
    def not_found_error
      halt 404, { error: "not-found" }.to_json
    end
  end

  post "/shorten" do
    payload = begin
      request.body.rewind
      JSON.parse(request.body.read)
    rescue JSON::ParserError
      halt 400, { error: "invalid-json" }.to_json
    end

    url = payload["url"] if payload.is_a?(Hash)
    halt 400, { error: "invalid-url" }.to_json unless url.is_a?(String) && url.start_with?("http://", "https://")

    code = LOCK.synchronize do
      (LINKS.size + 1).to_s(36).tap { |c| LINKS[c] = { url: url, hits: 0 } }
    end

    status 201
    { code: code, url: url }.to_json
  end

  get "/stats/:code" do |code|
    link = LOCK.synchronize { LINKS[code]&.dup } or not_found_error
    { code: code, url: link[:url], hits: link[:hits] }.to_json
  end

  get "/:code" do |code|
    url = LOCK.synchronize do
      link = LINKS[code]
      link[:hits] += 1 if link
      link&.fetch(:url)
    end
    not_found_error unless url
    redirect url, 302
  end

  not_found do
    { error: "not-found" }.to_json
  end

  run! if app_file == $PROGRAM_NAME
end
