require_relative "../lib/puma_error_title"
require_relative "../lib/request_body_limit"

# CONSTRAINT: Puma has no hook to format its error lines, which carry the client address and echo request headers, so this replaces its private ErrorLogger#title.
Puma::ErrorLogger.prepend(PumaErrorTitle)

threads_count = ENV.fetch("RAILS_MAX_THREADS", 3)
threads threads_count, threads_count

port ENV.fetch("PORT", 3000)

# CONSTRAINT: Puma resets the connection of a sender that it cuts off, and the phones send a call again after a reset but not after a 413, so this stays above any call a phone can hold.
http_content_length_limit RequestBodyLimit::CUT_OFF_BYTES

plugin :tmp_restart

pidfile ENV["PIDFILE"] if ENV["PIDFILE"]
