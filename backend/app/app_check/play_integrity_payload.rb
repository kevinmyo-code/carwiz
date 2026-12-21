class PlayIntegrityPayload
  WORD = /\A[A-Z0-9_]{1,60}\z/
  VERSION_CODE = /\A\d{1,20}\z/
  LABELS_KEPT = 10

  def initialize(payload)
    @payload = payload
  end

  def verdict(nonce) = AppCheckVerdict.judged(reasons(nonce), evidence)

  private

  def reasons(nonce)
    request = section("requestDetails")
    [
      ("wrong_package" unless request["requestPackageName"] == PlayIntegrity::PACKAGE),
      ("wrong_nonce" unless nonce?(request["nonce"], nonce)),
      app_reason,
      ("device_not_trusted" unless device_labels.include?("MEETS_DEVICE_INTEGRITY"))
    ].compact
  end

  def app_reason
    app = section("appIntegrity")
    return "app_not_evaluated" if app["appRecognitionVerdict"] == "UNEVALUATED"
    "app_not_recognized" unless app.values_at("appRecognitionVerdict", "packageName") == [ "PLAY_RECOGNIZED", PlayIntegrity::PACKAGE ]
  end

  def nonce?(given, nonce)
    given.is_a?(String) && ActiveSupport::SecurityUtils.secure_compare(Base64.urlsafe_decode64(given), nonce)
  rescue ArgumentError
    false
  end

  def device_labels
    labels = section("deviceIntegrity")["deviceRecognitionVerdict"]
    labels.is_a?(Array) ? labels.filter_map { matching(it, WORD) }.first(LABELS_KEPT) : []
  end

  def evidence
    {
      app_verdict: matching(section("appIntegrity")["appRecognitionVerdict"], WORD),
      device_labels:,
      licensing_verdict: matching(section("accountDetails")["appLicensingVerdict"], WORD),
      version_code: matching(section("appIntegrity")["versionCode"].to_s, VERSION_CODE),
      testing_response: section("testingDetails")["isTestingResponse"] == true
    }.compact
  end

  def matching(value, format) = value.is_a?(String) && value.match?(format) ? value : nil

  def section(name) = @payload[name].is_a?(Hash) ? @payload[name] : {}
end
