require "test_helper"

class LiveSlotsTest < ActiveSupport::TestCase
  class Relay
    attr_reader :reasons

    def initialize = @reasons = []

    def reclaim(reason) = @reasons << reason
  end

  test "a slot claimed before its install is deleted ends its relay as soon as it holds one" do
    slots = LiveSlots.new
    slot = slots.claim("deleted")
    relay = Relay.new

    slots.reclaim_all("deleted")
    slot.hold(relay)

    assert_equal [ :install_deleted ], relay.reasons
  end

  test "reclaiming one install's slots leaves another install's relays alone" do
    slots = LiveSlots.new
    deleted = Relay.new
    kept = Relay.new
    slots.claim("deleted").hold(deleted)
    slots.claim("kept").hold(kept)

    slots.reclaim_all("deleted")

    assert_equal [ :install_deleted ], deleted.reasons
    assert_empty kept.reasons
  end
end
