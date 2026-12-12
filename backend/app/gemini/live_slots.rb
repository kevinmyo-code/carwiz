class LiveSlots
  PER_INSTALL = 2

  class Slot
    def initialize(slots, install_id)
      @slots = slots
      @install_id = install_id
      @released = false
      @lock = Mutex.new
    end

    def release
      first = @lock.synchronize { !@released.tap { @released = true } }
      @slots.free(@install_id) if first
    end
  end

  def initialize
    @lock = Mutex.new
    @open = Hash.new(0)
  end

  def claim(install_id)
    @lock.synchronize do
      return if @open[install_id] >= PER_INSTALL
      @open[install_id] += 1
    end
    Slot.new(self, install_id)
  end

  def free(install_id)
    @lock.synchronize do
      @open[install_id] -= 1
      @open.delete(install_id) if @open[install_id] <= 0
    end
  end

  SHARED = new
end
