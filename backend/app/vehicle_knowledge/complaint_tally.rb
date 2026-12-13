module ComplaintTally
  Count = Data.define(:component, :complaints, :crashes, :fires, :injuries, :deaths, :newest_filed_on)

  def self.by_component(complaints)
    filed_by_component = complaints.flat_map { |complaint| complaint.components.uniq.map { [ it, complaint ] } }.group_by(&:first)
    counts = filed_by_component.map { |component, pairs| count(component, pairs.map(&:last)) }
    counts.sort_by { [ -it.complaints, it.component ] }
  end

  def self.count(component, filed)
    Count.new(
      component:,
      complaints: filed.length,
      crashes: filed.count(&:crash),
      fires: filed.count(&:fire),
      injuries: filed.sum(&:injuries),
      deaths: filed.sum(&:deaths),
      newest_filed_on: filed.map(&:filed_on).max
    )
  end
end
