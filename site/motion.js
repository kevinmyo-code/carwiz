const page = document.documentElement
const calm = matchMedia('(prefers-reduced-motion: reduce)')
const part = (selector) => document.querySelector(selector)
const parts = (selector) => [...document.querySelectorAll(selector)]

const tale = part('.tale')
const steps = parts('.tale li')
const call = part('.call')
const does = part('.does')
const reel = part('.reel')
const cards = parts('.need li')
const questions = parts('.ask > div > div')
const join = part('.join')
const chips = part('.chips')

const LAST = steps.length - 1
const ENGINE = steps.findIndex((step) => step.querySelector('img').src.includes('story-cylinder'))
const CALL_LINES = parts('#lines li').length

const clamp = (share) => Math.min(1, Math.max(0, share))
const ramp = (at, from, to) => {
  const share = clamp((at - from) / (to - from))
  return share * share * (3 - 2 * share)
}
const put = (element, name, value) => element.style.setProperty(name, value)
const topOf = (element) => element.getBoundingClientRect().top + scrollY

let sizes
let shown = scrollY
let moving = false

function measure() {
  const stage = part('.tale .stage')
  const high = stage.clientHeight
  const hold = steps[0].querySelector('.hold')
  const phone = hold.querySelector('.phone')
  const phoneTop = hold.offsetTop + (hold.clientHeight - phone.offsetHeight) * (phone.offsetTop > hold.offsetTop ? 0.5 : 0)
  const stacked = hold.clientWidth > innerWidth * 0.7
  const travel = reel.scrollWidth - innerWidth
  put(does, '--travel', `${travel}px`)
  put(stage, '--x', `${hold.offsetLeft + hold.clientWidth / 2}px`)
  put(stage, '--y', `${phoneTop + phone.offsetHeight * 0.45}px`)
  const cardGap = parseFloat(getComputedStyle(cards[1]).marginTop)
  sizes = {
    high,
    wide: innerWidth,
    travel,
    zoom: Math.min(2.2, Math.max(1, hold.clientWidth / phone.offsetWidth)),
    drop: stacked ? part('.say').offsetTop + part('.say').offsetHeight + 12 - phoneTop : high * 0.13,
    reach: Math.hypot(innerWidth, high),
    tale: [topOf(tale), tale.offsetHeight],
    call: [topOf(call), call.offsetHeight],
    does: [topOf(does), does.offsetHeight],
    cards: topOf(part('.need ul')),
    cardStep: cards[0].offsetHeight + cardGap,
    cardGap,
    questions: questions.map(topOf),
    join: topOf(join),
  }
  wake()
}

const through = ([top, height]) => clamp((shown - top) / (height - sizes.high))

function drawTale() {
  const at = through(sizes.tale) * (LAST + 1) - 1
  const hero = 1 - ramp(at, -0.98, -0.35)
  const near = ramp(at, ENGINE - 0.4, ENGINE - 0.05) - ramp(at, LAST - 0.8, LAST - 0.4)
  put(tale, '--here', 1 - ramp(at, -0.95, -0.6))
  part('.hero').style.visibility = at > -0.6 ? 'hidden' : 'visible'
  put(tale, '--lit', `${sizes.reach * ramp(at, -0.7, -0.15)}px`)
  put(tale, '--done', `${sizes.reach * ramp(at, LAST - 0.62, LAST - 0.15)}px`)
  put(tale, '--dial', `${(at + 1) * 50}deg`)
  put(tale, '--swell', 1.12 - 0.12 * hero)
  put(tale, '--zoom', 1 + (sizes.zoom - 1) * near)
  put(steps[0], '--zoom', 1 + 0.12 * hero)
  put(steps[0], '--drop', `${sizes.drop * hero}px`)
  steps.forEach((step, index) => {
    const arrives = ramp(at, index - 0.45, index - 0.2)
    const leaves = index === LAST ? 0 : ramp(at, index + 0.28, index + 0.48)
    put(step, '--words', arrives - leaves)
    put(step, '--rise', `${(1 - arrives - leaves) * 56}px`)
    put(step, '--hidden', `${100 - 100 * ramp(at, index - 0.7, index - 0.35)}%`)
  })
}

function drawCall() {
  const line = Math.min(CALL_LINES - 1, Math.floor(through(sizes.call) * CALL_LINES))
  call.dispatchEvent(new CustomEvent('scrolledto', { detail: line }))
}

function drawReel() {
  const along = through(sizes.does) * sizes.travel
  put(does, '--along', `${-along}px`)
  put(does, '--roll', `${along / sizes.high * -76}deg`)
}

function drawCards() {
  cards.forEach((card, index) => {
    const covered = cards.slice(index + 1).reduce((sum, _, after) => {
      const arrives = sizes.cards + (index + 1 + after) * sizes.cardStep - shown
      return sum + ramp(-arrives, -sizes.high * 0.8, -sizes.high * 0.2)
    }, 0)
    put(card, '--back', covered)
    put(card, '--spin', `${(shown - sizes.cards) * 0.12}deg`)
  })
}

function drawRest() {
  questions.forEach((question, index) => {
    put(question, '--read', ramp(shown - sizes.questions[index], -sizes.high * 0.88, -sizes.high * 0.58))
  })
  const opened = ramp(shown - sizes.join, -sizes.high * 0.95, -sizes.high * 0.3)
  join.style.clipPath = opened === 1 ? 'none' : ''
  put(join, '--open', `${opened ** 1.7 * Math.hypot(sizes.wide / 2, join.offsetHeight)}px`)
  put(join, '--dial', `${(shown - sizes.join) * 0.1}deg`)
  chips.classList.toggle('out', shown > sizes.high * 0.7 && shown < sizes.join - sizes.high * 0.4)
}

function frame() {
  const gap = scrollY - shown
  shown = Math.abs(gap) < 0.5 ? scrollY : shown + gap * 0.2
  drawTale()
  drawCall()
  drawReel()
  drawCards()
  drawRest()
  moving = shown !== scrollY
  if (moving) requestAnimationFrame(frame)
}

function wake() {
  if (moving || !page.classList.contains('moves')) return
  moving = true
  requestAnimationFrame(frame)
}

const arrivals = new IntersectionObserver((entries) => {
  for (const { target, isIntersecting, boundingClientRect } of entries) {
    if (!isIntersecting && boundingClientRect.top > 0) continue
    target.classList.add('seen')
    arrivals.unobserve(target)
  }
}, { rootMargin: '0px 0px -8% 0px' })

for (const arrival of parts('.need > h2, .ask > h2, .join > div, form')) {
  arrival.classList.add('rise')
  arrivals.observe(arrival)
}

function choose() {
  page.classList.toggle('moves', !calm.matches)
  shown = scrollY
  measure()
}
calm.addEventListener('change', choose)
addEventListener('scroll', wake, { passive: true })
addEventListener('resize', measure)
new ResizeObserver(measure).observe(document.body)
choose()
