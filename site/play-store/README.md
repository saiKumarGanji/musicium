# Play Console — developer page assets

## Fields

| Field | Value |
|---|---|
| Developer name | `Musicium` |
| Developer icon | `developer-icon-512.png` — 512×512, RGB PNG, no alpha, 65 KB |
| Header image | `developer-header-4096x2304.jpg` — 4096×2304, JPEG q92, 699 KB |
| Website | `https://musicium.readback.in` |
| Support email | `musicium@readback.in` (forwards to Gmail) |
| Promotional text (135/140) | `Musicium plays the audio already on your phone — songs, recordings, tones — sorted properly, with no account, no ads, nothing uploaded.` |

Alternate promotional text (122/140):
`Your music and recordings, sorted the way you think. Offline, private, no account, no ads. Everything stays on your phone.`

## Rebuild

Icon: crop of `../assets/icon.png` (mark bbox 532,188–1480,1144) to a 1228px square, Lanczos to 512.

Header: `header.html`, rendered with
`"/Applications/Google Chrome.app/Contents/MacOS/Google Chrome" --headless=new --disable-gpu --hide-scrollbars --force-device-scale-factor=1 --window-size=4096,2304 --virtual-time-budget=8000 --screenshot=header-raw.png header.html`
then JPEG q92 to stay under 1 MB.
