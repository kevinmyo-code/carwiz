"""Print NHTSA manufacturer communications by id: the maker's number, the date, the cars, and the text of each document.

    python tools/playbooks/read_bulletin.py 10170691 604971

It asks api.nhtsa.gov for the communication, which names each document's address, so nobody has to guess the PDF's
file name. A communication with no document prints its summary only. It needs pdftotext for the text.
"""

from __future__ import annotations

import argparse
import json
import subprocess
import sys
import urllib.request

LOOKUP = "https://api.nhtsa.gov/safetyIssues/byNhtsaId?filter=manufacturerCommunications&nhtsaId={}"
TIMEOUT_S = 60


def fetched(url):
    with urllib.request.urlopen(url, timeout=TIMEOUT_S) as answer:
        return answer.read()


def communications(nhtsa_id):
    results = json.loads(fetched(LOOKUP.format(nhtsa_id)))["results"]
    return [entry for result in results for entry in result["manufacturerCommunications"]]


def cars(entry):
    return sorted({f"{car['productYear']} {car['productMake']} {car['productModel']}" for car in entry["associatedProducts"]})


def text_of(pdf):
    return subprocess.run(["pdftotext", "-layout", "-", "-"], input=pdf, capture_output=True, check=True).stdout.decode()


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("ids", nargs="+", type=int)
    for nhtsa_id in parser.parse_args().ids:
        found = communications(nhtsa_id)
        if not found:
            print(f"{nhtsa_id}: NHTSA has no manufacturer communication with this id", file=sys.stderr)
        for entry in found:
            print(f"== {nhtsa_id}  {entry['manufacturerCommunicationNumber']}  {(entry['communicationDate'] or 'no date')[:10]}")
            print("; ".join(cars(entry)))
            print(" ".join((entry["summary"] or "").split()))
            for document in entry["associatedDocuments"]:
                print(f"-- {document['url']}")
                print(text_of(fetched(document["url"])))
    return 0


if __name__ == "__main__":
    sys.exit(main())
