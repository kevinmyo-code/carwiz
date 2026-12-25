# Otto's website

One static page for Otto, with no build step, no framework, no cookies, and no analytics. It is online at <https://otto.kevinwin.dev>. Kevin approved it on 2026-12-22.

To see it, run `python -m http.server --directory site` and open <http://localhost:8000>.

| File | What it holds |
| --- | --- |
| `index.html` | The page and its words. |
| `site.css` | The Switchboard colours and type from [the UI spec](../docs/design/switchboard.md). |
| `call.js` | The sample call: its lines, its screens and its sound. It shows the line that the page has scrolled to, or the line that is playing. |
| `motion.js` | What scrolling drives. Each section is a scene: the repair, the sample call, and the features stay pinned while they play, the cards stack, the questions light up, and the form opens. With reduced motion on, or without JavaScript, the page shows the same content standing still, except that the sample call needs JavaScript. |
| `sign-up.js` | The form that asks for a place in the test, and `SIGN_UP`, the address it sends to. While `SIGN_UP` is empty, the form says that the page is a draft and sends nothing. |
| `screens/` | App screens, 720 pixels wide. `StoreShotsTest` and `SiteStoryShotsTest` draw them from the app's code. The two engine drawings are 1440 pixels wide, because the page zooms in on them. |
| `_headers` | A rule that Cloudflare Pages reads. `no-transform` stops Cloudflare from adding its Web Analytics script, which is on for all of `kevinwin.dev`. The page and the privacy policy say that there is no analytics. |
| `share.jpg` | The picture that LinkedIn and chat apps show beside a link to the page. It is a screenshot of the opening. |
| `sound/call.mp3` | The sample call. Otto speaks in his Cartesia voice, and the driver is re-voiced in another. |
| `fonts/` | Red Hat Display and Red Hat Text, cut down to Latin letters. `OFL.txt` is their license, and [the notices](../THIRD_PARTY_NOTICES.md) name the source. |

Make the screens again after the app's look changes:

1. Run `./gradlew :androidApp:testDebugUnitTest --tests '*StoreShotsTest' --tests '*SiteStoryShotsTest'`.
2. Run `python tools/release/site_screens.py androidApp/build/screens site/screens`. It adds a plain status bar and shrinks each screen.
3. Take `share.jpg` again at 1200 x 630, because the opening shows the home screen.

The page has no link into the test. Kevin ruled on 2026-12-22 that only people he picks can join, so the form asks for a place, and Kevin invites each tester by email. Its fields and [the privacy policy](../docs/privacy-policy.md#if-you-ask-to-join-the-test-on-our-website) change together.

## Where sign-ups go

Kevin chose Otto's own server on 2026-12-22. The form sends to [`POST /tester_requests`](../backend/README.md#tester-requests), and Kevin reads and deletes the requests in the [control center](../docs/control-center.md). The route works once a release has deployed it.

`SIGN_UP` stays empty in this repository, because the server's address does not belong in it. Set it only in the copy that goes to the host: the server's address, then `/tester_requests`. The server lets only `https://otto.kevinwin.dev` read its answer, so a copy of the page at any other address saves the request and then says that it did not send.

## The web address

Kevin chose `otto.kevinwin.dev` on 2026-12-22. The page is the Cloudflare Pages project `otto-site`, in the same Cloudflare account as `kevinwin.dev`, on the free plan. A merge does not change the live page. To update it:

1. Copy the `site/` folder, set `SIGN_UP` in the copy, and leave out this readme.
2. In Cloudflare, open the Pages project, choose **Create deployment**, and upload the whole copy. An upload replaces every file.
3. Open the page, and check that it loads no script from `cloudflareinsights.com`. Send one request through the form. Then delete that request in the control center.

## What the page may say

The page makes the same claims as [the Play listing](../docs/play/store-listing.md), so change both together. Show only what the app shows: a real screen, a real line from a call, or a feature that works today.

Kevin asked on 2026-12-25 that the page, the store listings, and the release notes name none of the companies behind Otto's voice and answers. Say "AI service" instead, and never claim that Otto uses no outside service. The app's consent sheet and [the privacy policy](../docs/privacy-policy.md) keep the names, because [Apple's guideline 5.1.2(i)](https://developer.apple.com/app-store/review/guidelines/#data-use-and-sharing) asks an app to disclose where personal data goes, and App Review asks it to say who receives the data. `tools/checks/vendor_names.py` checks this.
