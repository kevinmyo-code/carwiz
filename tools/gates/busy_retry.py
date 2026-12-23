"""Ask Bedrock again while it is busy. It answers 429 or 5xx then, which it does not bill, so the run has no reply yet."""

from __future__ import annotations

import urllib.error

WAITS_S = (2, 4, 8, 16)


def asking_again(send, sleep):
    """send, asked again after each wait in turn, until the last try's answer or error stands."""
    def patient(url: str, key: str, body: dict):
        for wait in WAITS_S:
            try:
                return send(url, key, body)
            except urllib.error.HTTPError as e:
                if e.code != 429 and e.code < 500:
                    raise
                sleep(wait)
        return send(url, key, body)

    return patient
