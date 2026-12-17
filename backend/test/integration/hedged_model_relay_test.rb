require "test_helper"

class HedgedModelRelayTest < RelayTestCase
  BODY = { contents: [ { role: "user", parts: [ { text: "is my battery ok" } ] } ] }.to_json

  def event(text) = "data: #{{ text: }.to_json}\n\n"

  def answer(text)
    @gemini.reply do |out|
      out.head(200)
      out.chunk(event(text))
      out.finish
    end
  end

  def stall(release)
    @gemini.reply do |out|
      release.pop
      out.head(200)
      out.chunk(event("late"))
      out.finish
    end
  end

  test "a model call Gemini is slow to answer is sent again, and the first answer wins" do
    token = register
    release = Thread::Queue.new
    stall(release)
    answer("quick")

    log = capture_log do |io|
      response = relay(Net::HTTP::Post, stream_path(TEXT_MODEL), headers(token), BODY)
      assert_equal "200", response.code
      assert_equal event("quick"), response.body
      assert_match(/hedge;dur=[\d.]+/, response["server-timing"])
      eventually { io.string.include?("gemini_relay") }
    end
    release << :go

    first = @gemini.requests.pop(timeout: 5)
    second = @gemini.requests.pop(timeout: 5)
    assert_equal [ first.target, first.body ], [ second.target, second.body ]
    assert_match(/gemini_relay leg=model .*hedged=true/, log)
    assert_equal 1, Install.authenticate(token).turns_on(Date.current)
  end

  test "a model call Gemini answers in time is sent once" do
    token = register
    answer("quick")

    log = capture_log do |io|
      assert_equal event("quick"), relay(Net::HTTP::Post, stream_path(TEXT_MODEL), headers(token), BODY).body
      eventually { io.string.include?("gemini_relay") }
    end

    @gemini.requests.pop(timeout: 5)
    sleep HedgedStream::AFTER_S + 0.2
    assert_equal 0, @gemini.requests.size
    assert_match(/gemini_relay leg=model .*hedged=false/, log)
  end

  test "speech is never sent twice" do
    token = register
    release = Thread::Queue.new
    stall(release)
    Thread.new { sleep HedgedStream::AFTER_S + 0.3; release << :go }

    response = relay(Net::HTTP::Post, stream_path(SPEECH_MODEL), headers(token), BODY)

    assert_equal event("late"), response.body
    @gemini.requests.pop(timeout: 5)
    assert_equal 0, @gemini.requests.size
  end
end
