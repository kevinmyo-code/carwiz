import re

VENDOR = re.compile(r"\b(cartesia|anthropic|claude|bedrock|aws|amazon web services|openai|gemini|firebase|crashlytics)\b", re.IGNORECASE)
LISTINGS = {"docs/play/store-listing.md", "docs/app-store/store-listing.md"}
NOTES = "docs/play/whats-new/"
SITE = "site/"
SITE_TEXT = (".html", ".js", ".css", ".svg")


def is_public(path, line):
	if path in LISTINGS:
		return line.startswith(">")
	return path.startswith(NOTES) or (path.startswith(SITE) and path.endswith(SITE_TEXT))


def check_vendor_names(files, read, fail):
	for path in files:
		if not (path in LISTINGS or path.startswith((NOTES, SITE))):
			continue
		for number, line in enumerate((read(path) or "").splitlines(), 1):
			found = VENDOR.search(line)
			if found and is_public(path, line):
				fail(path, number, f"the public text names {found.group()}. Say \"AI service\", as site/README.md asks.")
