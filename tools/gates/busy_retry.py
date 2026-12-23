from __future__ import annotations

import urllib.error

RETRIED_STATUS = {429, 500, 502, 503, 504, 529}
WAITS_S = (2, 4, 8, 16)


def asking_again(send, sleep):
    def patient(url: str, key: str, body: dict):
        for wait in WAITS_S:
            try:
                return send(url, key, body)
            except urllib.error.HTTPError as e:
                if e.code not in RETRIED_STATUS:
                    raise
                sleep(wait)
        return send(url, key, body)

    return patient
