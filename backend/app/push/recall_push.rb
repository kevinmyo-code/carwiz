module RecallPush
  KIND = "recall"
  CHANNEL = "recalls"
  COLLAPSE_BYTES = 64

  module_function

  def message(car, new_recalls)
    newest = new_recalls.max_by(&:reported_on)
    {
      notification: { title: "Recall for your #{car.model_year} #{car.make} #{car.model}", body: body(newest.component, new_recalls.size) },
      data: { kind: KIND, make: car.make, model: car.model, model_year: car.model_year.to_s },
      android: { priority: "normal", collapse_key: collapse_key(car), notification: { channel_id: CHANNEL, tag: collapse_key(car) } },
      apns: { headers: { "apns-collapse-id" => collapse_key(car) } }
    }
  end

  def body(component, count)
    more = count > 1 ? " and #{count - 1} more" : ""
    "New safety recall: #{component.downcase.capitalize}#{more}. Tap to see what to do."
  end

  def collapse_key(car) = "recall-#{car.model_year}-#{car.make}-#{car.model}".parameterize.byteslice(0, COLLAPSE_BYTES)
end
