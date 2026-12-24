class AccountStopsController < ApplicationController
  def create
    notice = AccountStopNotice.asked_for(request_body)
    raise ActionController::BadRequest, "the body is not one known service and reason" unless notice
    return refuse(:test_device, "this install is a Google Play test device, so its reports are not filed") if install.test_lab?
    return refuse(:app_check, "this install has not passed the app check, so its reports are not filed") unless AppCheckPolicy.for(install).allowed?

    AccountStopFiling.report(notice)
    head :no_content
  end

  private

  def refuse(why, error)
    Rails.logger.info("account_stop refused why=#{why}")
    render json: { error:, why: }, status: :forbidden
  end
end
