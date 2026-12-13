module DeletionRace
  def deleted_after_authentication
    authenticate = Install.method(:authenticate)
    Install.define_singleton_method(:authenticate) do |token|
      authenticate.call(token)&.tap { Install.find(it.id).forget! }
    end
    yield
  ensure
    Install.define_singleton_method(:authenticate, authenticate)
  end
end
