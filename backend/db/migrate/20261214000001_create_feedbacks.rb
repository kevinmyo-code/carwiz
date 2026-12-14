class CreateFeedbacks < ActiveRecord::Migration[8.1]
  def change
    create_table :feedbacks do |t|
      t.references :install, type: :uuid, null: false, foreign_key: true
      t.string :kind, null: false, limit: 20
      t.text :summary, null: false
      t.jsonb :user_words, null: false
      t.jsonb :turn_marks
      t.string :app_version, null: false, limit: 40
      t.string :platform, null: false, limit: 20
      t.timestamps
      t.check_constraint "kind IN ('suggestion', 'problem')", name: "kind_is_known"
      t.check_constraint "(kind = 'problem') = (turn_marks IS NOT NULL)", name: "only_a_problem_has_turn_marks"
    end
    add_index :feedbacks, :created_at
  end
end
