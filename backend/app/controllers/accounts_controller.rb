class AccountsController < ApplicationController
  include SignedIn

  def destroy
    queued = install.forget_account!
    AppleRevoker.revoke_now(queued) if queued
    head :no_content
  end
end
