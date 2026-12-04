# allblue website · launch checklist

Live address: https://allbluehealth.com

## What is in this folder

| File | What it does |
| --- | --- |
| `index.html` | The whole website: all pages and the Telugu and Hindi translations. |
| `assets/photos/` | The eight photos (same set as the brochure and the app). |
| `assets/app/` | Real screens from the allblue app: four for the family app, four for the parents' app. |
| `assets/audio/allblue-music.mp3` | Background music for the home page. Off until a visitor taps "Tap for sound". |
| `assets/brand/allblue-horizontal.svg` | The logo, as a vector. |
| `app/` | The interactive allblue app (the same one as the client's demo site). "Open the app" goes here. Only the core screens open; everything else shows a "Book a demo" panel. |
| `app/allblue-gate.js`, `app/allblue-gate.css` | Our small add-on to the app: which screens are open, the Book a demo button, and passing the website language into the app. To open or close a screen, edit the `ALLOW` list at the top of `allblue-gate.js`. |
| `_redirects` | Lets app pages load directly (for example a refreshed /app/care page). |
| `404.html` | Branded "page not found" page. Netlify shows it automatically for broken links. |
| `robots.txt` | Lets search engines crawl the site and points them to the sitemap. |
| `sitemap.xml` | Tells Google which address to index. |
| `og-image.jpg` | The preview picture shown when the link is shared on WhatsApp, LinkedIn, X, Facebook or iMessage. |
| `favicon.ico`, `favicon-32.png` | Browser tab icon. |
| `apple-touch-icon.png`, `icon-192.png`, `icon-512.png`, `icon-maskable-512.png`, `site.webmanifest` | Icon when someone saves the site to their phone's home screen. |
| `_headers` | Security and caching rules that Netlify applies to every page. |
| `LAUNCH-CHECKLIST.md` | This file. Safe to leave in or delete; it is not linked from the site. |

## 1. Before you deploy: fill in the legal details

The Privacy, Terms and Refunds pages still show yellow `[placeholders]` and a "Draft, pending legal review" banner.
Open `index.html`, search for `const LEGAL=`, and fill in each line:

- `entity`: legal company name and registered address
- `grievance`: grievance officer's name and contact (required under India's DPDP Act)
- `retention`: how long demo requests are kept
- `customerNotice`: where customers get the privacy notice for the app and care
- `coverage`: which cities you cover
- `payment`: currency, instalments, taxes
- `liability`: liability wording
- `jurisdiction`: governing law and courts
- `cancel`, `refunds`, `missed`: cancellation, refund and missed-visit rules

When every line is filled in, the draft banner disappears by itself. Have a lawyer read the three pages before or soon after launch.

## 2. Deploy on Netlify

1. Netlify → your site → **Deploys** → drag the whole `allblue-site` folder (not just `index.html`) onto the deploy area.
2. **Forms** → **Enable form detection**, then deploy once more.
3. **Forms → Submission notifications** → add **Email** → `hello@allbluehealth.com` → form `book-demo`.
4. **Project configuration → General → Powered by Netlify badge** → off.
5. **Domain management**: check `allbluehealth.com` is the primary domain, `www` redirects to it, and HTTPS shows "Certificate active".

## 3. After deploy: 10-minute check

- [ ] Open https://allbluehealth.com on your phone and laptop. Scroll the full globe story.
- [ ] Switch EN / తె / हि and look through each page.
- [ ] Click "Open the app". Pick Priya, look around (Home, Health, Medicines, Journal), then go back and pick Kamala (Home, Medicines, Photos, Emergency). Tap "The year" or a person: a "Book a demo" panel should appear. The Book a demo button stays at the top right.
- [ ] On the home page, tap "Tap for sound" in the top bar. Music should fade in; tap again to stop.
- [ ] Book a demo with your own details. Confirm it appears under **Forms** and the email reaches hello@allbluehealth.com (check spam; add formresponses@netlify.com to contacts).
- [ ] Open https://allbluehealth.com/robots.txt and https://allbluehealth.com/sitemap.xml. Both should load.
- [ ] Open https://allbluehealth.com/anything-wrong. You should see the branded 404 page.
- [ ] Paste the link into WhatsApp to yourself. The preview picture and title should show. (Facebook's Sharing Debugger can refresh an old cached preview.)

## 4. Get found on Google

1. Google Search Console → add property `allbluehealth.com` (domain verification via DNS).
2. Sitemaps → submit `https://allbluehealth.com/sitemap.xml`.
3. URL inspection → `https://allbluehealth.com/` → Request indexing.

## Notes for whoever maintains the site

- **Security rules (`_headers`)**: the site only loads Google Fonts and the Photon place search. If you add analytics, a chat widget, a YouTube video or any other outside script later, add its domain to the `Content-Security-Policy` line, or it will be blocked.
- **No tracking or cookies** are used, so no cookie banner is needed today. The site stores only the chosen language in the visitor's browser. If you add analytics, revisit this.
- **Search engines see one page.** The inner pages (How often, The year, Open the app, Book a demo, legal pages) are inside `index.html`, so Google indexes them as part of the home page.
- **Translations** (Telugu and Hindi) were machine-assisted. Have a native speaker of each read the site.
- **Footer contact** is hello@allbluehealth.com (it was harsha@ before).

- **Previewing on your computer**: double-clicking `index.html` works for the website, but "Open the app" needs a web address, so it only works once deployed (a Netlify deploy preview is fine) or through a local server: in Terminal, `cd` into the `allblue-site` folder and run `python3 -m http.server 8000`, then open http://localhost:8000.
