class LiveSlots
  PER_INSTALL = 2

  class Slot
    def initialize(slots, install_id)
      @slots = slots
      @install_id = install_id
      @lock = Mutex.new
    end

    def hold(relay)
      reclaimed = @lock.synchronize do
        @relay = relay
        @reclaimed
      end
      relay.reclaim(:newer_socket) if reclaimed
    end

    def reclaim
      relay = @lock.synchronize do
        @reclaimed = true
        @relay
      end
      relay&.reclaim(:newer_socket)
    end

    def release = @slots.free(@install_id, self)
  end

  def initialize
    @lock = Mutex.new
    @open = Hash.new { |open, install_id| open[install_id] = [] }
  end

  def claim(install_id)
    slot = Slot.new(self, install_id)
    oldest = @lock.synchronize do
      held = @open[install_id]
      held << slot
      held.shift if held.size > PER_INSTALL
    end
    Thread.new { oldest.reclaim } if oldest
    slot
  end

  def free(install_id, slot)
    @lock.synchronize do
      @open[install_id].delete(slot)
      @open.delete(install_id) if @open[install_id].empty?
    end
  end

  SHARED = new
end
