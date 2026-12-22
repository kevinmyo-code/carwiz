const LINES = [
  { at: 0, you: true, say: "My check engine light came on. What's going on with the Jeep?", screen: 'call-code' },
  { at: 3.25, say: 'Your check engine light is on with code P0171. System too lean, bank 1.', screen: 'call-code' },
  { at: 10.17, say: 'When the code set, the engine was idling at 688 revolutions per minute.', screen: 'call-freeze-frame' },
  { at: 15.08, say: 'Listen for a faint hiss around the fuel rail, the intake hoses, and the crankcase vent hose.', screen: 'call-leak-map' },
  { at: 20.13, say: 'A rough range is $20 to $900, depending on what it is.', screen: 'call-code' },
  { at: 24.49, when: 'After the repair', say: 'Should I clear it?', screen: 'call-code' },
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

const rows = LINES.map((line) => {
  const row = document.createElement('li')
  if (line.you) row.className = 'you'
  if (line.when) row.dataset.when = line.when
  const who = document.createElement('b')
  who.textContent = line.you ? 'You' : 'Otto'
  row.append(who, line.say)
  list.append(row)
  return row
})

const screens = Object.fromEntries(Object.entries(SCREENS).map(([name, alt]) => {
  const image = Object.assign(new Image(720, 1605), { src: `screens/${name}.webp`, alt })
  byId('screens').append(image)
  return [name, image]
}))

let onScreen
let layer = 0
let scrolledTo = 0
let heardTo = -1

const scrollTold = () => document.documentElement.classList.contains('moves')

function showScreen(name) {
  if (name === onScreen) return
  onScreen = name
  for (const [each, image] of Object.entries(screens)) image.ariaHidden = String(each !== name)
  screens[name].style.zIndex = ++layer
  screens[name].getAnimations().forEach((running) => running.cancel())
  if (layer > 1 && scrollTold()) screens[name].animate({ clipPath: ['inset(100% 0 0)', 'inset(0)'] }, { duration: 520, easing: 'cubic-bezier(.3,.7,.2,1)' })
}

function show() {
  const now = sound.paused ? Math.max(scrolledTo, heardTo) : heardTo
  const last = Math.max(scrolledTo, heardTo)
  rows.forEach((row, index) => {
    row.classList.toggle('said', index <= last)
    row.classList.toggle('now', index === now && (scrollTold() || heardTo >= 0))
  })
  showScreen(LINES[now].screen)
  const space = list.parentElement.clientHeight
  const bottom = rows[now].offsetTop + rows[now].offsetHeight + 8
  list.style.setProperty('--up', `${Math.min(0, space - bottom)}px`)
}

function scrollCall(index) {
  if (index === scrolledTo) return
  if (index < scrolledTo && sound.paused) heardTo = -1
  scrolledTo = index
  show()
}

function follow() {
  if (sound.paused) return
  const line = LINES.findLastIndex((each) => each.at <= sound.currentTime)
  if (line !== heardTo) {
    heardTo = line
    show()
  }
  requestAnimationFrame(follow)
}

sound.addEventListener('playing', () => { play.textContent = 'Pause'; follow() })
sound.addEventListener('pause', () => { play.textContent = 'Play the call' })
sound.addEventListener('ended', () => { play.textContent = 'Play it again' })
sound.addEventListener('error', () => { play.textContent = 'The sound did not load' })

for (const button of document.querySelectorAll('[data-play]')) {
  button.addEventListener('click', () => {
    if (button !== play) byId('call').scrollIntoView()
    if (sound.paused) sound.play().catch(() => { play.textContent = 'Tap to play the call' })
    else if (button === play) sound.pause()
  })
}

byId('call').addEventListener('scrolledto', (event) => scrollCall(event.detail))
addEventListener('resize', show)
show()
