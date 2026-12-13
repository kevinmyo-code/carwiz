namespace :vehicle_knowledge do
  desc "Match the scorecard cars against the live NHTSA API and print how each matched"
  task scorecard: :environment do
    cars = VehicleScorecard.cars(Rails.root.join("lib/vehicle_scorecard_cars.csv"))
    VehicleScorecard.report(VehicleScorecard.new(NhtsaApi.new(NhtsaTransport.new)).rows(cars), $stdout)
  end

  desc "Record the NHTSA answers that the tests replay, without complaint narratives or VIN fragments"
  task record_fixtures: :environment do
    require Rails.root.join("test/support/nhtsa_fixtures").to_s
    NhtsaFixtures.record
  end
end
