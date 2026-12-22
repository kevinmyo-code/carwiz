const story = document.getElementById('story')
const steps = [...story.querySelectorAll('li')]
const dials = document.querySelectorAll('.big')
const still = matchMedia('(prefers-reduced-motion: reduce)')
const root = document.documentElement
const last = steps.length - 1
const ENGINE = steps.findIndex((step) => step.querySelector('img').src.includes('story-cylinder'))

const ramp = (at, from, to) => {
  const share = Math.min(1, Math.max(0, (at - from) / (to - from)))
  return share * share * (3 - 2 * share)
}

function draw(at) {
  const { hold, phone } = sizes
  const room = Math.min(2.2, Math.max(1, hold / phone))
  const near = ramp(at, ENGINE - 0.4, ENGINE - 0.05) - ramp(at, last - 0.8, last - 0.4)
  story.style.setProperty('--zoom', 1 + (room - 1) * near)
  story.classList.toggle('fixed', at > last - 0.5)
  steps.forEach((step, index) => {
    const arrives = index === 0 ? 1 : ramp(at, index - 0.52, index - 0.3)
    const leaves = index === last ? 0 : ramp(at, index + 0.28, index + 0.48)
    step.style.setProperty('--words', arrives - leaves)
    step.style.setProperty('--rise', `${(1 - arrives) * 48 - leaves * 48}px`)
    step.style.setProperty('--hidden', `${index === 0 ? 0 : 100 - 100 * ramp(at, index - 0.7, index - 0.35)}%`)
  })
}

let sizes = { hold: 1, phone: 1 }
let shown = 0
let moving = false

const target = () => {
  const box = story.getBoundingClientRect()
  return last * Math.min(1, Math.max(0, -box.top / (box.height - innerHeight)))
}

function step() {
  const goal = target()
  shown = Math.abs(goal - shown) < 0.002 ? goal : shown + (goal - shown) * 0.2
  draw(shown)
  for (const dial of dials) dial.style.setProperty('--dial', `${dial.parentElement.getBoundingClientRect().top * -0.12}deg`)
  moving = shown !== goal
  if (moving) requestAnimationFrame(step)
}

function wake() {
  if (moving || !root.classList.contains('moves')) return
  moving = true
  requestAnimationFrame(step)
}

function measure() {
  sizes = { hold: story.querySelector('.hold').clientWidth, phone: story.querySelector('.phone').offsetWidth }
  wake()
}

const watcher = new IntersectionObserver((entries) => {
  for (const { target: part, isIntersecting, boundingClientRect } of entries) {
    if (!isIntersecting && boundingClientRect.top > 0) continue
    part.classList.add('seen')
    watcher.unobserve(part)
  }
}, { rootMargin: '0px 0px -8% 0px' })

for (const group of document.querySelectorAll('.call, .does, .need, .ask, .join')) {
  const parts = group.querySelectorAll('h2, .phone, dl > div, li, details, form, .join p, #play')
  for (const part of parts) {
    part.classList.add('rise')
    const place = [...part.parentElement.children].indexOf(part)
    if (part.matches('dl > div, li')) part.style.setProperty('--wait', `${(place % 3) * 0.09}s`)
    watcher.observe(part)
  }
}

const choose = () => {
  root.classList.toggle('moves', !still.matches)
  shown = target()
  measure()
}
still.addEventListener('change', choose)
addEventListener('scroll', wake, { passive: true })
addEventListener('resize', measure)
choose()
