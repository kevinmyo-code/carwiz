class SignInNoncesController < ApplicationController
  include SignInRateLimit

  def create
    nonce = install.issue_sign_in_nonce(Time.current)
    render json: { nonce:, expires_in: SignInNonce::VALID_FOR.to_i }, status: :created
  end
end
