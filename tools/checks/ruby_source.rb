require "json"
require "ripper"

class RubyTree < Ripper::SexpBuilderPP
  attr_reader :error_line

  def on_parse_error(message)
    @error_line ||= lineno
    super
  end

  def compile_error(message)
    @error_line ||= lineno
    super
  end
end

LAYOUT_TOKENS = %i[on_sp on_nl on_ignored_nl on_comment on_embdoc_beg on_embdoc on_embdoc_end].freeze
COMMENT_STARTS = %i[on_comment on_embdoc_beg].freeze
DECLARATIONS = %i[class module].freeze

def comments(source)
  after_code = false
  Ripper.lex(source).filter_map do |(line, _column), type, text|
    found = { line:, text: text.chomp, after_code: } if COMMENT_STARTS.include?(type)
    after_code ||= !LAYOUT_TOKENS.include?(type)
    found
  end
end

def constants(node, found)
  return found unless node.is_a?(Array)
  return found << { line: node[2][0], name: node[1] } if node[0] == :@const

  node.each { |child| constants(child, found) }
  found
end

def declared_names(node, found = [])
  return found unless node.is_a?(Array)

  constants(node[1], found) if DECLARATIONS.include?(node[0])
  node.each { |child| declared_names(child, found) }
  found
end

def invalid_line(source)
  index = source.each_line.find_index { |line| !line.valid_encoding? }
  index && index + 1
end

def reading(path)
  source = File.read(path, encoding: "UTF-8")
  invalid = invalid_line(source)
  return { path:, error: "not valid UTF-8", error_line: invalid } if invalid

  tree = RubyTree.new(source, path)
  parsed = tree.parse
  return { path:, error: tree.error, error_line: tree.error_line } if tree.error?

  { path:, comments: comments(source), names: declared_names(parsed) }
end

def record(path)
  JSON.generate(reading(path), ascii_only: true)
rescue StandardError => error
  JSON.generate({ path:, error: "#{error.class}: #{error.message}", error_line: nil }, ascii_only: true)
end

$stdin.each_line(chomp: true) do |path|
  puts record(path) unless path.empty?
end
