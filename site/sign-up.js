const SIGN_UP = ''
const EMAIL_NOTES = {
  Android: 'Use the email you sign in to Google Play with. The invite only works for that one.',
  iPhone: "The iPhone test hasn't started. We'll keep your request until it does.",
}

const form = document.getElementById('sign-up')
const sent = document.getElementById('sent')
const send = form.querySelector('button')

function noteEmail() {
  document.getElementById('email-note').textContent = EMAIL_NOTES[form.elements.phone.value] ?? ''
}

form.addEventListener('change', noteEmail)

async function save(request) {
  const reply = await fetch(SIGN_UP, { method: 'POST', body: JSON.stringify(request) })
  const { saved } = await reply.json()
  if (saved !== true) throw new Error('The sign-up was not saved')
}

form.addEventListener('submit', async (event) => {
  event.preventDefault()
  if (!form.reportValidity()) return
  if (!SIGN_UP) {
    sent.textContent = 'This page is a draft, so nothing was sent.'
    return
  }
  send.disabled = true
  sent.textContent = 'Sending'
  try {
    await save(Object.fromEntries(new FormData(form)))
    form.reset()
    noteEmail()
    sent.textContent = "Got it. This isn't an invite yet. If we pick you, we'll email you."
  } catch {
    sent.textContent = "That didn't send. Check your connection, or try again in an hour."
  }
  send.disabled = false
})
