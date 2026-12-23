class CreateCarBuildDays < ActiveRecord::Migration[8.1]
  def change
    create_table :car_build_days, id: false do |t|
      t.date :day, null: false, primary_key: true
      t.integer :started, null: false
      t.check_constraint "started > 0", name: "started_is_positive"
    end
    up_only { execute "INSERT INTO car_build_days (day, started) SELECT created_at::date, count(*) FROM car_builds GROUP BY 1" }
  end
end
