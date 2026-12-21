class AppCheck < ApplicationRecord
  belongs_to :install

  enum :outcome, { passed: "passed", failed: "failed", undecided: "undecided" }, validate: true
end
