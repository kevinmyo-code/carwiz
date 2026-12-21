# Otto's website

One static page for Otto, with no build step, no framework, no cookies, and no analytics. It is a draft. Kevin decides when it goes on the public web and where it is hosted.

To see it, run `python -m http.server --directory site` and open <http://localhost:8000>.

| File | What it holds |
| --- | --- |
| `index.html` | The page and its words. |
| `site.css` | The Switchboard colours and type from [the UI spec](../docs/design/switchboard.md). |
| `site.js` | The sample call and `JOIN`, the link behind "Join the Android test". |
| `screens/` | App screens, made by `StoreShotsTest`, 720 pixels wide. |
| `sound/call.mp3` | The sample call. Otto speaks in his Cartesia voice, and the driver is re-voiced in another. |
| `fonts/` | Red Hat Display and Red Hat Text, cut down to Latin letters. `OFL.txt` is their license, and [the notices](../THIRD_PARTY_NOTICES.md) name the source. |

The join link works only for people on the closed test's tester list. The page makes the same claims as [the Play listing](../docs/play/store-listing.md), so change both together. Show only what the app shows: a real screen, a real line from a call, or a feature that works today.
