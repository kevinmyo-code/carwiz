const FIELDS = {
  name: /^.{1,80}$/,
  email: /^[^\s@]{1,64}@[^\s@]+\.[^\s@]+$/,
  phone: /^(Android|iPhone)$/,
  make: /^.{1,40}$/,
  year: /^(19|20)\d{2}$/,
  reason: /^(Car owner|Mechanic|Recruiter)?$/,
}
const MOST_ROWS = 2000

function doPost(event) {
  return ContentService.createTextOutput(JSON.stringify({ saved: keep(event.postData.contents) }))
    .setMimeType(ContentService.MimeType.JSON)
}

function keep(body) {
  if (body.length > 2000) return false
  const request = JSON.parse(body)
  if (request.company) return false
  const answers = Object.keys(FIELDS).map((field) => String(request[field] ?? '').trim())
  if (!Object.values(FIELDS).every((rule, at) => rule.test(answers[at]))) return false

  const lock = LockService.getScriptLock()
  lock.waitLock(10000)
  try {
    const sheet = SpreadsheetApp.getActiveSpreadsheet().getSheets()[0]
    if (sheet.getLastRow() >= MOST_ROWS) return false
    sheet.appendRow([new Date(), ...answers.map(asText)])
    SpreadsheetApp.flush()
    return true
  } finally {
    lock.releaseLock()
  }
}

function asText(answer) {
  return /^[=+\-@]/.test(answer) ? `'${answer}` : answer
}
