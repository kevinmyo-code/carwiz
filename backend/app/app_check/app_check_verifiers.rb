module AppCheckVerifiers
  BY_PLATFORM = { "android" => PlayIntegrity, "ios" => AppAttest }.freeze

  module_function

  def set_up = BY_PLATFORM.transform_values { !it.configured.nil? }

  def judge(claim, nonce:)
    return AppCheckVerdict.undecided("phone_#{claim.proof.why}") if claim.proof.is_a?(AppCheckClaim::Unproven)
    verifier = BY_PLATFORM.fetch(claim.platform).configured
    verifier ? verifier.judge(claim.proof, nonce:) : AppCheckVerdict.undecided("not_set_up")
  end
end
