class AccountsController < ApplicationController
  include SignedIn

  def destroy
    install.forget_account!
    head :no_content
  end
end
