module RecallWatch
  EVERY = 1.hour

  extend SurvivingRun

  module_function

  def start(sender, every: EVERY)
    Thread.new do
      loop do
        Rails.application.executor.wrap { run("recall_watch") { run_once(sender, VehicleKnowledgeLookup.new(NhtsaApi.shared)) } }
        sleep every
      end
    end
  end

  def run_once(sender, lookup, now: Time.current)
    WatchedCar.joins(:push_registration).where(push_registrations: { recall_alerts: true }).includes(:push_registration)
      .group_by { [ it.make, it.model, it.model_year ] }
      .each { |(make, model, model_year), cars| run("recall_watch") { watch(sender, lookup.call(make:, model:, model_year:), cars, now) } }
  end

  def watch(sender, answer, cars, now)
    case answer
    in VehicleKnowledgeLookup::Found(pack:) then cars.each { |car| run("recall_watch") { check(sender, car, pack.recalls.to_a, now) } }
    else Rails.logger.info("recall_watch skipped answer=#{answer.class.name.demodulize}")
    end
  end

  def check(sender, car, recalls, now)
    campaigns = recalls.map(&:campaign_number)
    return car.update!(known_campaigns: campaigns, baselined_at: now) if car.baselined_at.nil?
    fresh = recalls.reject { car.known_campaigns.include?(it.campaign_number) }
    return if fresh.empty? || !PushWindow.open?(car.push_registration, RecallPush::KIND, now)
    announce(sender, car, fresh, now)
  rescue FcmSender::Unavailable => error
    Rails.logger.warn("recall_watch send_failed error=#{error.message}")
  end

  def announce(sender, car, fresh, now)
    case sender.deliver(car.push_registration.token, RecallPush.message(car, fresh))
    in :sent
      WatchedCar.transaction do
        car.update!(known_campaigns: car.known_campaigns | fresh.map(&:campaign_number))
        PushSend.create!(install_id: car.install_id, kind: RecallPush::KIND, sent_at: now)
      end
    in :token_gone
      PushRegistration.forget(car.install_id)
    end
  end
end
