# How MEJV Player's Looks and themes work

This is a map of the theming system inherited from Prism, and the places to extend it.

## The model

A **Look** is a named snapshot of every appearance setting:

- `data/looks/Looks.kt` – the `Look` data class: a `Map<String, String>` of tagged values, an icon style
  (`LookIcons`), an optional font asset hash, and background photo hashes.
- `data/prefs/Settings.kt` – `lookSpec` is the whitelist of preference keys a Look may set, each with its value
  kind (`b` boolean, `i` int, `f` float, `s` string). `notLook` lists settings that are behaviour, not appearance.
  A shared Look can only ever set keys from `lookSpec`, with the right kind of value.
- `data/looks/LookStore.kt` – saving, applying, importing and exporting Looks on the phone.
- `data/looks/LookCode.kt` (in `Looks.kt`) – the sharing format: `PRISMLOOK1:` plus the deflated Look in URL-safe
  Base64. A `.prismlook` file is a zip of that code and its `assets/<sha1>` photos/font (max 8 MB).
- `data/looks/LookGallery.kt` – the community gallery. It reads `themes/index.json` from GitHub only when the list
  is opened, and a Look's file only when it is used.
- `themes/` – the gallery content: `index.json` (id, name, author, note, code, optional file) and `.prismlook`
  files. The upstream README explains how people submit one.

## Where the visual variety comes from

- **Colour and light**: `ui/theme/Spectrum.kt` (split-light presets), `ColorMath.kt`, `Tokens.kt`, `Theme.kt`.
- **Backgrounds**: `ui/theme/Backdrops.kt` has the `Backdrop` list (colour fields, blends, line patterns) and
  `ui/theme/Designs.kt` draws the detailed illustrations (constellation, contours, mosaic, bokeh, silk, horizon).
  `ui/theme/SeasonalDesigns.kt` adds Harvest and Holiday.
- **Icons**: `design/icons/*.svg` are the source drawings. `app/build.gradle.kts` generates `PrismIconData` and
  some drawables from them; `ui/theme/PrismIcons.kt` renders them. The launcher icon family is separate
  (`AppIcons.kt`, the `mipmap-anydpi/ic_launcher_*` files and their foreground/background drawables).
- **Glass, blur, shapes, type**: `Glass.kt`, `Blur.kt`, `CoverShapes.kt`, `ArtistType.kt`.
- **Seasonal and scheduled Looks**: `data/looks/Seasons.kt` (a Look only offered in its month) and
  `data/looks/SunClock.kt` (light by day, dark by night, from sunrise/sunset).

## Adding more themes later

From the least to the most code:

1. **Create a Look and share it.** No code: save a Look in the app, export its code, add an entry to
   `themes/index.json`. To run your own gallery, fork `themes/` and point `LookGallery.RAW` at your repository.
   Keep the `PRISMLOOK1:` code format so old Looks keep working.
2. **Add a built-in Look.** Append a `Look(...)` to `BuiltInLooks.all` (`Looks.kt`) with a name and note string,
   and (for a seasonal one) a `Season` entry. It appears in Appearance → Looks automatically.
3. **Add a background design.** Add a `BackdropKind`, a `Backdrop` entry with dark/light palettes, a drawing branch
   in `Design()` (`Designs.kt`) or `SeasonalDesigns.kt`, and its name string. The picker groups it by
   `BackdropGroup`.
4. **Add an icon pack.** Draw SVGs in `design/icons`, extend the generator if a new pack is more than a colour or
   geometry variation, and add any new pack name to `LookIcons.pack` handling. The launcher icon variants are a
   separate set of drawables and manifest aliases (`AppIcons.kt`).
5. **Add a seasonal or automatic theme.** Extend `Season` (month, backdrop, light preset) or the schedule in
   `SunClock`, then offer the Look in `LooksPage`.

## Things to watch

- **Stored names are forever.** `Backdrop` names, `spectrum_preset` keys, Look ids and preference keys are written
  into phone storage and into shared codes. Renaming one silently resets people's Looks; add an alias/migration
  instead.
- **The share format is user data.** `PRISMLOOK1:` and the `.prismlook` extension are in files people already
  have. If you rename the brand, keep accepting the old prefix and extension (or migrate them on import).
- **The tests are the contract.** `LookTest` fails when a setting is in neither `lookSpec` nor `notLook`,
  `ThemeGalleryTest` checks `themes/index.json`, `TranslationsTest` checks placeholders in every language, and
  `LookStoreTest`/`LooksPageTest` cover import, export and the picker.
- **Community content is upstream's for now.** The gallery URL points at this fork's `themes/` folder, which starts
  with Prism's community Looks (credited by author in `themes/index.json`). New Looks can be added there without
  touching the app; keep accepting the old `PRISMLOOK1:` prefix so shared Looks keep working.
