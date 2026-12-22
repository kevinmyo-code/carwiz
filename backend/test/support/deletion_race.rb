module DeletionRace
  def deleted_after_authentication(&) = changed_after_authentication(:forget!, &)

  def changed_after_authentication(change)
    authenticate = Install.method(:authenticate)
    Install.define_singleton_method(:authenticate) do |token|
      authenticate.call(token)&.tap { Install.find(it.id).public_send(change) }
    end
    yield
  ensure
    Install.define_singleton_method(:authenticate, authenticate)
  end
end
