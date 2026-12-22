# Otto's website

One static page for Otto, with no build step, no framework, no cookies, and no analytics. It is a draft. Kevin decides when it goes on the public web and where it is hosted.

To see it, run `python -m http.server --directory site` and open <http://localhost:8000>.

| File | What it holds |
| --- | --- |
| `index.html` | The page and its words. |
| `site.css` | The Switchboard colours and type from [the UI spec](../docs/design/switchboard.md). |
| `site.js` | The sample call. |
| `motion.js` | What moves on scroll: the repair story that stays pinned while the phone changes, the turning dial, and the parts that rise into view. With reduced motion on, or without JavaScript, the page shows the same content standing still. |
| `sign-up.js` | The form that asks for a place in the test, and `SIGN_UP`, the address it sends to. While `SIGN_UP` is empty, the form says that the page is a draft and sends nothing. |
| `screens/` | App screens, 720 pixels wide. `StoreShotsTest` makes them, and `SiteStoryShotsTest` makes the `story-` ones. The two engine drawings are 1440 pixels wide, because the page zooms in on them. |
| `sound/call.mp3` | The sample call. Otto speaks in his Cartesia voice, and the driver is re-voiced in another. |
| `fonts/` | Red Hat Display and Red Hat Text, cut down to Latin letters. `OFL.txt` is their license, and [the notices](../THIRD_PARTY_NOTICES.md) name the source. |

The page has no link into the test. Kevin ruled on 2026-12-22 that only people he picks can join, so the form asks for a place, and Kevin invites each tester by email. Its fields and [the privacy policy](../docs/privacy-policy.md#if-you-ask-to-join-the-test-on-our-website) change together.

## Where sign-ups go

This is a proposal until Kevin approves it. The form sends to a Google Sheet that only Kevin can open. [`tools/site/sign_up_sheet.gs`](../tools/site/sign_up_sheet.gs) is the script that checks each request and adds it as a row.

1. Make a private Google Sheet. Put `Asked`, `Name`, `Email`, `Phone`, `Make`, `Year`, and `Reason` in its first row.
2. Open Extensions, then Apps Script. Paste in the script.
3. Deploy it as a web app that runs as you and that anyone can reach. They can only add a row.
4. Put the web app's address in `SIGN_UP`, and send one request to see its row arrive.

## The web address

Kevin chose `otto.kevinwin.dev` on 2026-12-22. Nothing is online until Kevin says go. Cloudflare already runs the DNS of `kevinwin.dev`, so the proposal is to host the page there too, on Cloudflare Pages.

1. In Cloudflare, make a Pages project named `otto` and upload the `site/` folder.
2. Under Custom domains, add `otto.kevinwin.dev`. When the domain is in the same Cloudflare account, Cloudflare adds the DNS record. Otherwise add a `CNAME` record from `otto` to the project's `pages.dev` address.
3. Open the page, and send one request through the form.

## What the page may say

The page makes the same claims as [the Play listing](../docs/play/store-listing.md), so change both together. Show only what the app shows: a real screen, a real line from a call, or a feature that works today.
