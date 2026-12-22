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

  def user_deleted_before_the_link
    signed_in_as = User.method(:signed_in_as)
    raced = false
    User.define_singleton_method(:signed_in_as) do |*args, **fields|
      signed_in_as.call(*args, **fields).tap do |found|
        next if raced
        raced = true
        Install.where(user_id: found.user.id).delete_all
        User.where(id: found.user.id).delete_all
      end
    end
    yield
  ensure
    User.define_singleton_method(:signed_in_as, signed_in_as)
  end
end
