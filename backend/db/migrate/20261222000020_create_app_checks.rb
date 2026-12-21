class CreateAppChecks < ActiveRecord::Migration[8.1]
  def change
    create_table :app_checks do |t|
      t.references :install, type: :uuid, null: false, foreign_key: { on_delete: :cascade }, index: { unique: true }
      t.string :platform, null: false, limit: 20
      t.string :outcome, null: false, limit: 20
      t.jsonb :reasons, null: false
      t.jsonb :evidence, null: false
      t.datetime :checked_at, null: false
      t.check_constraint "platform IN ('android', 'ios')", name: "platform_is_known"
      t.check_constraint "outcome IN ('passed', 'failed', 'undecided')", name: "outcome_is_known"
      t.check_constraint "jsonb_typeof(reasons) = 'array'", name: "reasons_are_a_list"
      t.check_constraint "(outcome = 'passed') = (reasons = '[]'::jsonb)", name: "only_a_pass_has_no_reasons"
      t.check_constraint "jsonb_typeof(evidence) = 'object'", name: "evidence_is_an_object"
    end
  end
end
