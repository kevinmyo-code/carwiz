require_relative "../lib/puma_error_title"

# CONSTRAINT: Puma has no hook to format its error lines, which carry the client address and echo request headers, so this replaces its private ErrorLogger#title.
Puma::ErrorLogger.prepend(PumaErrorTitle)

threads_count = ENV.fetch("RAILS_MAX_THREADS", 3)
threads threads_count, threads_count

port ENV.fetch("PORT", 3000)

plugin :tmp_restart

pidfile ENV["PIDFILE"] if ENV["PIDFILE"]
