# Icon task for Sabijon — Musicium app icon

## Chosen name: **Musicium** (owner pick; was "Alag Music").
"Alag" = separate/distinct. The product story: songs and recordings kept
separate, no ads, nothing mixed. (Runners-up, in case you hate it: Saaf Music,
Seedha Player, Dhun, Ektara — one-line rename, no code impact beyond
`android:label` + top bar.)

## Concept
A vinyl record — calm, musical, unmistakable at 48dp. Solid shapes only:
no gradients, no photos, no text inside the icon.

## Palette (locked to the app theme)
- Deep vinyl green `#2E6B4F` — background
- Warm paper cream `#FAF7F0` — disc + label
- Dark-mode surface `#141310` (icon itself stays the same in both modes)

## Spec
- Android **adaptive icon**: 108dp viewport, artwork inside the 72dp safe
  circle. Background = flat `#2E6B4F`.
- Deliver: foreground SVG (any editor) + background color value.
  `monochrome` layer = same foreground (themed icons).
- Current placeholder in repo (`res/drawable/ic_vinyl.xml`, cream disc +
  green groove + cream label + green hole) already follows this spec —
  replace the artwork, keep the structure.

## Acceptance
- Recognizable at 48dp launcher size, no fine detail lost.
- Passes on dark wallpaper and light wallpaper.
- One accent color max besides the two above; nothing neon.

## Reference
App theme: [app/src/main/java/com/simplemusic/ui/Theme.kt](app/src/main/java/com/simplemusic/ui/Theme.kt) ·
Manifest: [app/src/main/AndroidManifest.xml](app/src/main/AndroidManifest.xml)
