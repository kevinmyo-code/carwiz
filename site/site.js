const JOIN = 'https://play.google.com/apps/testing/com.kevinmyo.otto'
const LINES = [
  { at: 0, you: true, say: "My check engine light came on. What's going on with the Jeep?", screen: 'call-code' },
  { at: 3.25, say: 'Your check engine light is on with code P0171. System too lean, bank 1.', screen: 'call-code' },
  { at: 10.17, say: 'When the code set, the engine was idling at 688 revolutions per minute.', screen: 'call-freeze-frame' },
  { at: 15.08, say: 'Listen for a faint hiss around the fuel rail, the intake hoses, and the crankcase vent hose.', screen: 'call-leak-map' },
  { at: 20.13, say: 'A rough range is $20 to $900, depending on what it is.', screen: 'call-code' },
  { when: 'After the repair' },
  { at: 24.49, say: 'Should I clear it?', screen: 'call-code' },
  { at: 25.4, you: true, say: 'Yeah, clear it.', screen: 'call-code' },
  { at: 26.6, say: 'Done. The car reads no stored codes now.', screen: 'home-clear' },
]
const SCREENS = {
  'call-code': "Otto's call screen with the code P0171, system too lean, bank 1.",
  'call-freeze-frame': 'The freeze frame card: engine speed 688 rpm, long term fuel trim 16.4 percent.',
  'call-leak-map': 'A drawing of the engine with six numbered places to look for a leak.',
  'home-clear': "Otto's home screen: All clear.",
}

const byId = (id) => document.getElementById(id)
const sound = byId('sound')
const list = byId('lines')
const play = byId('play')
const screen = byId('screen')

for (const link of document.querySelectorAll('[data-join]')) link.href = JOIN

for (const line of LINES) {
  const row = document.createElement('li')
  if (line.when) {
    row.className = 'when'
    row.textContent = line.when
  } else {
    if (line.you) row.className = 'you'
    const who = document.createElement('b')
    who.textContent = line.you ? 'You' : 'Otto'
    row.append(who, line.say)
  }
  line.row = row
  list.append(row)
}
const spoken = LINES.filter((line) => line.say)

function show(line) {
  for (const each of spoken) each.row.classList.toggle('now', each === line)
  const name = (line ?? spoken[0]).screen
  if (screen.src.endsWith(`/${name}.webp`)) return
  screen.src = `screens/${name}.webp`
  screen.alt = SCREENS[name]
}

function follow() {
  if (sound.paused) return
  show(spoken.findLast((line) => line.at <= sound.currentTime))
  requestAnimationFrame(follow)
}

sound.addEventListener('playing', () => { play.textContent = 'Pause'; follow() })
sound.addEventListener('pause', () => { play.textContent = 'Play the call' })
sound.addEventListener('ended', () => { play.textContent = 'Play it again'; for (const line of spoken) line.row.classList.remove('now') })
sound.addEventListener('error', () => { play.textContent = 'The sound did not load' })

for (const button of document.querySelectorAll('[data-play]')) {
  button.addEventListener('click', () => {
    if (button !== play) byId('call').scrollIntoView()
    if (sound.paused) {
      for (const name in SCREENS) new Image().src = `screens/${name}.webp`
      sound.play().catch(() => { play.textContent = 'Tap to play the call' })
    } else if (button === play) sound.pause()
  })
}

const IDLE = [19.5, 21.1, 18.7, 21.9, 20.3]
const HOLD = [3.2, 3.9, 2.4, 4.7]
const trims = Array.from({ length: 41 }, (_, second) => {
  const held = HOLD[second % HOLD.length]
  const idle = IDLE[second % IDLE.length]
  const share = Math.min(1, Math.max(0, (second - 16) / 4))
  return idle + (held - idle) * share
})
const chart = byId('trim')

function draw() {
  const wide = chart.clientWidth
  const high = chart.clientHeight
  const left = 48
  const x = (second) => left + (wide - left) * second / 40
  const y = (percent) => 14 + (high - 44) * (25 - percent) / 37
  const path = trims.map((percent, second) => `${second ? 'L' : 'M'}${x(second).toFixed(1)} ${y(percent).toFixed(1)}`).join('')
  const tick = (percent) => `<text x="0" y="${y(percent) + 5}" fill="currentColor">${percent > 0 ? '+' : ''}${percent}%</text>`
  chart.innerHTML = `
    <rect x="${left}" y="${y(10)}" width="${wide - left}" height="${y(-10) - y(10)}" rx="12" fill="currentColor" opacity=".12"/>
    ${tick(20)}${tick(10)}${tick(0)}${tick(-10)}
    <text x="${left + 14}" y="${y(-10) - 12}" fill="currentColor">Normal</text>
    <path d="${path}" fill="none" stroke="currentColor" stroke-width="5" stroke-linejoin="round" stroke-linecap="round"/>
    <text x="${wide}" y="${y(7.5)}" text-anchor="end" fill="currentColor">Holding 2,500 rpm</text>
    <text x="${left}" y="${high}" fill="currentColor">Idling</text>
    <text x="${wide}" y="${high}" text-anchor="end" fill="currentColor">40 seconds</text>`
}
new ResizeObserver(draw).observe(chart)
