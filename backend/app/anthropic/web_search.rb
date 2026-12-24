module WebSearch
  MOST_SEARCHES = 2
  TOOL = { type: "web_search_20260318", name: "web_search", max_uses: MOST_SEARCHES, allowed_callers: [ "direct" ] }.freeze
  WITHOUT = "You cannot search the web this time. Answer from the facts and the talk, claim no published case, and do not mention the search."
  RESULT = "web_search_tool_result"
  CITED_PAGE = "web_search_result_location"
  MOST_SOURCES = 3
  TITLE_CHARACTERS = 120

  module_function

  def off?(status, reply)
    error = reply["error"] if reply.is_a?(Hash)
    status == 400 && error.is_a?(Hash) && error["message"].to_s.match?(/web.?search/i)
  end

  def searches(usage)
    counted = usage["server_tool_use"]
    counted.is_a?(Hash) ? counted["web_search_requests"].to_i : 0
  end

  def after_last_search(blocks) = blocks.drop((blocks.rindex { it["type"] == RESULT } || -1) + 1)

  def sources(blocks)
    cited = blocks.flat_map { it["citations"].is_a?(Array) ? it["citations"].grep(Hash) : [] }
    cited.select { it["type"] == CITED_PAGE }.filter_map { source(it) }.uniq { it[:url] }.first(MOST_SOURCES)
  end

  def source(citation)
    page = URI.parse(citation["url"].to_s)
    return unless page.is_a?(URI::HTTPS) && page.host.present?
    title = citation["title"].to_s.delete("\0").squish.truncate(TITLE_CHARACTERS, separator: " ", omission: "…")
    { title: title.presence || page.host, url: citation["url"] }
  rescue URI::InvalidURIError
    nil
  end
end
