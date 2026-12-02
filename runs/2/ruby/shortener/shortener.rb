require "json"
require "sinatra/base"

class LinkStore
  Link = Struct.new(:code, :url, :hits)

  def initialize
    @links = {}
    @counter = 0
    @mutex = Mutex.new
  end

  def add(url)
    @mutex.synchronize do
      @counter += 1
      code = @counter.to_s(36)
      @links[code] = Link.new(code, url, 0)
      @links[code].to_h
    end
  end

  def hit(code)
    @mutex.synchronize do
      link = @links[code] or return
      link.hits += 1
      link.url
    end
  end

  def find(code)
    @mutex.synchronize { @links[code]&.to_h }
  end
end

class Shortener < Sinatra::Base
  set :environment, :production
  set :server, :puma
  set :bind, "0.0.0.0"
  set :port, ENV.fetch("PORT", 8080).to_i
  set :store, LinkStore.new

  before { content_type :json }

  helpers do
    def store = settings.store

    def fail_with(status, error)
      halt status, JSON.generate(error: error)
    end
  end

  post "/shorten" do
    body = begin
      request.body.rewind
      JSON.parse(request.body.read)
    rescue JSON::ParserError
      fail_with 400, "invalid-json"
    end

    url = body["url"] if body.is_a?(Hash)
    fail_with 400, "invalid-url" unless url.is_a?(String) && url.start_with?("http://", "https://")

    status 201
    JSON.generate(store.add(url).slice(:code, :url))
  end

  get "/stats/:code" do
    link = store.find(params[:code]) or fail_with 404, "not-found"
    JSON.generate(link)
  end

  get "/:code" do
    url = store.hit(params[:code]) or fail_with 404, "not-found"
    redirect url, 302
  end

  not_found do
    JSON.generate(error: "not-found")
  end

  run! if app_file == $PROGRAM_NAME
end
