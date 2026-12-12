require "json"
require "ripper"
require "set"

DECLARATIONS = %i[class module].freeze
SHEBANG = "#!".freeze
MAGIC_COMMENT_KEYS = %w[frozen_string_literal shareable_constant_value warn_indent].freeze

class RubyTree < Ripper::SexpBuilderPP
  attr_reader :error_line, :comments, :encoding_lines

  def initialize(source, path)
    super
    @comments = []
    @magic = {}
    @warned = Set.new
    @encoding_lines = Set.new
    @last_encoding = source.encoding
  end

  def on_parse_error(message)
    @error_line ||= lineno
    super
  end

  def compile_error(message)
    @error_line ||= lineno
    super
  end

  def warn(*) = @warned << lineno

  def warning(*) = @warned << lineno

  def on_magic_comment(key, value)
    @magic[lineno] = key.downcase
    super
  end

  def on_comment(text)
    @comments << { line: lineno, text: text.chomp }
    @encoding_lines << lineno unless encoding == @last_encoding
    @last_encoding = encoding
    super
  end

  def on_embdoc_beg(text)
    @comments << { line: lineno, text: text.chomp }
    super
  end

  def honoured_magic?(line)
    MAGIC_COMMENT_KEYS.include?(@magic[line]) && !@warned.include?(line)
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

def encoding_lines(source, tree)
  binary = RubyTree.new(source.b, "")
  binary.parse
  tree.encoding_lines | binary.encoding_lines
end

def directive?(line, source, tree, encoded)
  (line == 1 && source.start_with?(SHEBANG)) || encoded.include?(line) || tree.honoured_magic?(line)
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

  encoded = encoding_lines(source, tree)
  comments = tree.comments.map { |c| c.merge(directive: directive?(c[:line], source, tree, encoded)) }
  { path:, comments:, names: declared_names(parsed) }
end

def record(path)
  JSON.generate(reading(path), ascii_only: true)
rescue StandardError, ScriptError, SecurityError, SystemStackError, NoMemoryError => error
  JSON.generate({ path:, error: "#{error.class}: #{error.message}", error_line: nil }, ascii_only: true)
end

$stdin.each_line(chomp: true) do |path|
  puts record(path) unless path.empty?
end
