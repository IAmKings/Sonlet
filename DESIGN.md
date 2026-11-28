# Design System: Amber Roundel (iOS)

## 1. Visual Theme & Atmosphere

Amber Roundel is a pitch-black stage with amber discs punched into it. The whole screen is one near-black sheet (`#0D0D0D`) running edge to edge — no cards, no panels, no grouped-inset boxes, no blur. Content sits directly on the black and is organised by only three things: very heavy white capitals, 1pt hairlines (`#232323`), and small square pictures that carry every hue the interface itself refuses to use. The mood is a record sleeve or a fight poster at night: loud type, flat colour blocks, zero decoration.

The one unmistakable signature is the **amber roundel**: a solid circle of hot amber (`#FFA200`) holding a white glyph. It appears at exactly three sizes — a 24pt status disc at the right end of a row (done, starred, saved), one 56pt floating action disc bottom-right over a list, and one 70pt primary disc at the centre of a control row. Amber is the *only* chromatic colour in the chrome. Besides roundels it is allowed on the selected filter capsule, on small all-caps links (`VIEW ALL`), on small all-caps eyebrow/delta lines, on the active tab, and on the "done so far" part of a bar chart. Never on a paragraph, never on a big title, never as a background wash.

The second signature is typographic: a geometric grotesque (**Avenir Next**) used at the extremes. Page titles, section heads, hero titles and hero numbers are **Heavy, ALL CAPS, negatively tracked** — a hero number can be 58–104pt tall and almost touch its neighbours. Against that, list rows invert the usual hierarchy: a *Regular grey* line (who / when / what kind) sits **above** a *Bold white* title. Square flat-colour pictures (52pt in rows, 124–318pt as heroes) are the third voice — saturated poster-like blocks that make the black feel blacker. Data is drawn as clusters of round-capped vertical bars, mirrored around their centre like a sound wave, amber for "counted", grey (`#3A3A3A`) for "not yet".

**Key Characteristics:**
- Near-black canvas `#0D0D0D` edge to edge; no cards, no surfaces, no shadows on content — hairlines `#232323` only
- One accent: amber `#FFA200`, always with white on top; no second accent, no semantic green/red in the chrome
- Amber roundels are the only state marker: 24pt disc + white glyph at the right of a row
- At most one big amber disc per screen (56pt floating, or 70pt in a control row) for the one main action — optional, never two
- Avenir Next: Heavy ALL-CAPS titles and numbers with negative tracking; Bold 15pt row titles; Regular grey 14pt line *above* the title
- Tiny all-caps labels (Bold 10–11pt, +0.5pt tracking) in grey or amber do all the captioning
- Square pictures with nearly sharp corners (2pt radius small, 4pt large) supply all other colour; a "set" is shown by two thin slabs stacked above its picture
- 72pt rows: 52pt picture · two text lines · optional roundel · three white dots stacked vertically
- Filter capsules: 32pt, amber-filled when selected, otherwise a 1pt `#3A3A3A` outline with a white label
- Horizontal lists page sideways and always show the next item cut off by the right screen edge
- Data viz = mirrored round-capped bars, amber vs `#3A3A3A`; big figures separated by hairlines, never boxed
- Flat black tab bar with a top hairline; active tab is amber icon + amber caps label

## 2. Color Palette & Roles

### Primary (Interactive)
- **Amber** (`#FFA200`): The only accent — roundels, the floating/primary action disc, selected capsule fill, caps links, eyebrow and delta lines, active tab, the "elapsed/counted" bars of a chart.
- **Amber Pressed** (`#E08E00`): Pressed state of any amber fill.
- **On Amber** (`#FFFFFF`): Glyphs and labels on amber are always white — never black, never the canvas colour.

### Canvas & Surfaces (Dark — the native appearance)
- **Stage Black** (`#0D0D0D`): The one background for every screen, the header and the tab bar. NOT pure `#000000`.
- **Pressed Row** (`#1A1A1A`): A row or control brightens to this while pressed. It is never a resting surface.
- **Hairline** (`#232323`): 1pt rules between rows, under pushed headers, above the tab bar, around figure strips.
- **Keyline** (`#3A3A3A`): 1pt outline of unselected capsules and empty check rings; fill of "not yet / zero" chart bars.
- **Slab Back** (`#2A2A2A`) / **Slab Front** (`#444444`): The two thin slabs stacked above a picture to mean "a set of several".

### Text
- **White** (`#FFFFFF`): Titles, hero figures, row titles, capsule labels, icons, inactive tab icons.
- **Grey** (`#B4B4B4`): The line above a row title, bylines, units in a sentence, caps captions, inactive tab labels.
- **Meta** (`#6F6F6F`): The quietest level — unit suffixes after a figure (`/MIN`, `KM`, `×`), "of N" denominators, separators (`·`), captions under a chart, the outline of inline tags.

### Picture Palette (pictures only — never chrome)
Pictures are where colour lives. When the product has real images (covers, photos, artwork), use them, cropped square. When it has none, draw flat geometric posters: one saturated field plus two or three bold shapes (disc, half disc, concentric rings, slanted bars, dot grid, wavy bands, checker, rays, zigzag), no gradients, no outlines, no text.

| Role | Values |
|------|--------|
| Fields | pink `#FF5C8A`, navy `#1B1F4B`, red `#C8102E`, cobalt `#2643E9`, teal `#0E5E6F`, green `#0B8F5A`, violet `#5B2A86`, yolk `#F6C02C`, vermilion `#FF4D2E`, sea blue `#18A7C9`, coal `#1C1C1C` |
| Paper shapes | cream `#F7F2E8`, bone `#F3E9D2` / `#E8E2D6` |
| Ink shapes | `#15090B`, `#15130F` |
| Spark shapes | coral `#FF6B4A`, lime `#C6F432`, sun `#FFD23F`, blush `#FFC2D1` |

Every picture in a list should use a different field colour so a column of rows reads as a strip of posters. Do not use amber `#FFA200` itself inside a picture — it must stay unique to the chrome; a yellow field (yolk) is fine but use it at most once per screen and never beside a roundel-heavy row.

### Semantic
- **Done / Saved / Starred**: an amber roundel with a white glyph. There is no success green.
- **Not done**: an empty 24pt ring, 1pt `#3A3A3A` — or simply nothing at all.
- **Rest / zero / disabled**: `#3A3A3A` shapes and `#6F6F6F` caps text.
- **Destructive** (rare, confirmation only): white text; do not introduce a red.

### Light Appearance (derived, secondary)
The style is native dark. If a light appearance is required: paper `#FAFAFA`, pressed `#EFEFEF`, hairline `#E6E6E6`, keyline `#CFCFCF`, text `#111111` / `#5C5C5C` / `#9A9A9A`; amber and white-on-amber unchanged.

## 3. Typography Rules

### Font Family
- **Latin**: `Avenir Next` (ships with iOS) — use the PostScript names `AvenirNext-Regular`, `AvenirNext-Medium`, `AvenirNext-DemiBold`, `AvenirNext-Bold`, `AvenirNext-Heavy`. In SwiftUI: `.custom("AvenirNext-Heavy", fixedSize: 21)`. The wide round geometric shapes at Heavy weight are the look; SF Pro Black is a poor substitute — use it only if Avenir Next is unavailable.
- **Substitutes elsewhere**: Poppins or Montserrat (800/700/400).
- **Chinese**: Avenir Next has no Chinese glyphs. Set Chinese in `PingFang SC`: Semibold where the Latin spec says Heavy or Bold, Regular where it says Regular, Medium for caps-label roles. Chinese has no capitals — keep the size, add +0.5pt tracking on label roles and drop negative tracking.
- **Numerals**: Avenir Next Heavy for all figures; add `.monospacedDigit()` on running timers only.
- **Icons**: SF Symbols, filled variants, weight `.bold`/`.heavy`/`.black` — never thin or outline-light icons.

### Hierarchy

| Role | Weight | Size | Tracking | Case / Color | Notes |
|------|--------|------|----------|--------------|-------|
| Hero Figure XL | Heavy | 104pt | -5pt | white | One per screen at most; the headline number of a summary screen. Up to 3 characters (`86`, `128`, `9.4`); with 4–5 characters use 84pt, -4pt |
| Hero Figure | Heavy | 58pt | -2pt | white | Paired figures (left-aligned and right-aligned) on a focus screen |
| Hero Title | Heavy | 29–31pt | -0.9pt | CAPS, white | Title of the one featured item; may wrap to 2 lines with ~0.95 line height |
| Strip Figure | Heavy | 28pt | -0.8pt | white | Three-up figure strip |
| Row Figure | Heavy | 24pt | -0.6pt | white | A count at the right end of a row |
| Page Title | Heavy | 21pt | -0.3pt | CAPS, white | Root screens, after the page mark |
| Pushed Title | Heavy | 19pt | -0.2pt | CAPS, white | Screens with a back chevron |
| Figure Denominator | Heavy | 20pt | -0.4pt | `#6F6F6F` | "/ 6" after a hero figure |
| Byline | Regular | 16pt / 14pt | 0 | `#B4B4B4` | 16pt when it sits *above* a one-line Hero Title on a focus screen; 14pt when it sits *below* the title in a Featured Block |
| Row Title | Bold | 15pt | 0 | white, Title Case | Lower line of every row; tile titles |
| Chart Value | Heavy | 15pt | 0 | white | Number above a bar cluster |
| Section Head | Heavy | 14pt | -0.1pt | CAPS, white | Left of every section |
| Row Overline | Regular | 14pt | 0 | `#B4B4B4` | Upper line of every row: who / when / which |
| Tile Sub | Regular | 13pt | 0 | `#B4B4B4` | Under a tile title: "6 items · 23 min" |
| Inline Stat | Bold 13 + Regular 13 | 13pt | 0 | white value + grey unit | "18:00 work · 5:00 rest" |
| Capsule Label | Bold (selected) / DemiBold | 13pt | 0 | white, Sentence case | Filter capsules |
| Compact Header | Heavy | 13pt | -0.1pt | CAPS, white | Second line of a centred two-line header |
| Row Meta | Medium | 12pt | 0 | `#6F6F6F` | Optional duration at the right of a row |
| Scale Ends | Bold | 12pt | 0 | amber (elapsed) / grey (total) | Under a progress strip |
| Caps Link / Eyebrow / Delta | Bold | 11pt | +0.2 to +0.4pt | CAPS, amber | `VIEW ALL`, `SET · 6 ITEMS`, `+12 ON LAST WEEK` |
| Figure Unit | Heavy | 11pt | +0.2pt | CAPS, `#6F6F6F` | `H`, `/MIN`, `DAYS` right after a Strip Figure |
| Caps Caption | Bold | 10–11pt | +0.5pt | CAPS, `#B4B4B4` | Labels above/below figures, weekday labels |
| Tab Label | Bold | 9pt | +0.5pt | CAPS | Tab bar |

### Principles
- **Heavy and capital at the top, plain at the bottom.** Every title, head and number is Heavy; every piece of running information is Regular or Bold in normal case. There is no Light, no italic, and no Medium-weight titles.
- **Inverted rows.** In a row the *grey Regular 14pt* line comes first and the *white Bold 15pt* title second, 1pt apart. Do not flip it back to title-then-subtitle.
- **Caps come in two sizes only**: big Heavy caps (14pt and up) for names of things, tiny Bold caps (9–11pt, positive tracking) for labels. Nothing is set in caps at 12–13pt Regular.
- **Negative tracking grows with size**: about −1.5% at 21pt, −3% at 30pt, −3.5% at 58pt, −5% at 104pt. Tiny caps go the other way (+0.2 to +0.6pt).
- **A figure and its unit are welded**: the unit sits on the figure's baseline, 2–3pt away, Heavy 11–20pt in `#6F6F6F`. The caps caption sits tight against the figure (figure line height ≈ 0.9; pull the caption 6–8pt into the figure's line box).
- **Every text is a single line**, with one exception: a Hero Title may break into two lines (set as two stacked single lines, ~0.95 line height; it may then stand a few points taller than the picture beside it). Titles are short; rows never wrap. Fixed sizes — the layout is a poster, not a document.
- **Line boxes**: leave Avenir Next's natural line height on 9–16pt text and control spacing with the gaps given here (the two lines of a row are 1pt apart). Tighten only Heavy text of 28pt and up (line height ≈ 0.9–0.95).

## 4. Component Stylings

### Buttons

**Primary Action Disc (the one main action of a screen)**
- Shape: circle. 56pt when floating over a list; 70pt when it is the centre of a control row
- Fill: `#FFA200`; glyph: white SF Symbol, weight `.black`, 21pt (in 56) / 28pt (in 70)
- Floating position: bottom-right, 16pt above the tab bar, 44pt from the right edge so the row's three-dot column stays visible. It may cover the empty middle of the row beneath it, but must never touch that row's roundel, ring, meta or figure — if the row under the disc has trailing content, end the list earlier (let the next section head or a cut row sit under the disc) or leave that row's trailing slot empty. In a list where every row carries a ring or roundel, keep the disc and give the list a 72pt bottom inset so the disc rests over the gap after a group or over the next section head — do not drop the disc just because the list is dense. **Exception**: if the screen already has a visible add entry point (a quick-add strip of category tiles, an inline `+` tile), skip the floating disc — the main action is already on screen, and a second one only costs rows
- Shadow (floating only): black 60%, SwiftUI `.shadow(color: .black.opacity(0.6), radius: 10, y: 6)` — the only shadow in the system
- Pressed: `#E08E00`, scale 0.96
- At most one per screen, and only when the screen has one obvious main action (play, start, add, shuffle); a screen without one simply has no disc. Its label is a glyph, never text

**Secondary Control Glyphs (around a 70pt disc)**
- Nearest pair: white, 26pt, weight `.bold`; outer pair: `#B4B4B4`, 19pt, weight `.heavy`
- Five items spread evenly across a 318pt-wide row; no circles, no backgrounds

**Caps Link (text button)**
- Avenir Next Bold 11pt, ALL CAPS, +0.2pt, `#FFA200`, no underline, no chevron, no background
- Lives on the right of a section head or at the right end of a strip; pressed: opacity 0.6

**Labelled Capsule Button (only when an action truly needs words)**
- 44pt tall capsule, fill `#FFA200`, label Avenir Next Bold 14pt white, 22pt horizontal padding; hugging its label, never full-width
- Prefer the disc; a screen has either the disc or this capsule, not both

**Icon Button (header glyphs)**
- White SF Symbol 17–19pt, weight `.heavy`, 44pt hit area, 14pt between neighbours; no circle behind it
- Pressed: opacity 0.5

### Core Atoms

**Roundel (status disc)**
- 24pt circle, fill `#FFA200`, white glyph at 46% of the diameter (≈11pt), weight `.black` — `checkmark`, `star.fill`, `arrow.down`, `heart.fill`
- Sits at the right of a row, 14pt before the three dots (a Row Meta, if present, sits 14pt before the roundel); 30pt version sits to the right of a Hero Title
- It is a state, not a button colour: a row without the state simply has no roundel
- Checkable lists: unchecked = 24pt ring, 1pt `#3A3A3A`, no fill, no glyph; checked = roundel with white `checkmark`. Checked rows keep full-strength text — no strike-through, no dimming

**Three Dots (row overflow)**
- Three white 3.6pt dots stacked vertically, 3.2pt apart, centred in a 16×24pt frame whose right edge sits on the 20pt margin, at the far right of every row

**Filter Capsule**
- Height 32pt, 15pt horizontal padding, full capsule
- Selected: fill `#FFA200`, label Bold 13pt white, no border
- Unselected: transparent, 1pt `#3A3A3A` border, label DemiBold 13pt white
- Row of capsules: 8pt gaps, starts at the 20pt margin, and may run off the right edge (last capsule cut by the screen)

**Inline Tag**
- 12×12pt square, 2pt radius, 1pt `#6F6F6F` border, one Bold 8pt `#B4B4B4` letter; 6pt after a row title

**Picture**
- Always square. 52pt in rows and 40pt in strips (2pt radius), 124–168pt tiles and up to 318pt hero (4pt radius); 28pt circle only for the user's avatar (a photo, or a small poster)
- No border, no shadow, no overlay text, no gradient scrim

**Set Slabs**
- Above a picture that stands for a collection: two 4pt-high bars, 2pt radius, 2pt apart, centred — back bar `#2A2A2A` at picture width −28pt, front bar `#444444` at picture width −14pt, then 2pt gap, then the picture
- Use them whenever the picture stands for something made of several parts — a collection, a plan, a week, a multi-step session, an album. They are a signature of the style: a screen that features such a thing should show them

**Page Mark**
- Root screens start their title with a tiny amber mark: two forward chevrons `»` drawn with 4pt square-capped strokes in a 24×20pt box, 8pt before the title. It is the only amber in the header

### Navigation

**Root Header**
- 40pt tall row, directly on the canvas, starting 62pt from the top of the screen (below the status bar); no bar background, no divider
- Leading: Page Mark + Page Title (Heavy 21pt CAPS); trailing: up to two white icon buttons and a 28pt avatar

**Pushed Header**
- Same 40pt row: white `chevron.left` (18pt heavy) + 14pt + title Heavy 19pt CAPS, left-aligned (not centred); one trailing white glyph
- A hairline `#232323` sits 8pt below it, inset 20pt each side

**Focus Header (full-screen single item)**
- `chevron.down` left, three dots right, centred two-line label: Caps Caption 10pt grey over Compact Header Heavy 13pt CAPS white

**Tab Bar**
- 84pt tall including the home-indicator zone, background `#0D0D0D` (opaque, no blur, no floating pill), 1pt `#232323` hairline on top
- 3–5 equal items (five in the reference app; use as many as the product has); icon SF Symbol 19pt `.bold` (the `.fill` variant where one exists, otherwise the plain symbol at bold weight) in a 22pt box, 9pt from the top; label Bold 9pt CAPS +0.5pt, 5pt below the icon
- Active: icon and label `#FFA200`. Inactive: icon white, label `#B4B4B4`

**Section Head**
- Left: Heavy 14pt CAPS white. Right (optional): a Caps Link in amber (`VIEW ALL`), or a short amber caps count in the same style (`3 OF 4 DONE`), sharing the baseline
- 24pt above the head; rows start 6pt below it, tiles 16pt below it. No rule under the head

### Input Fields

**Search Field**
- 44pt tall capsule, transparent, 1pt `#3A3A3A` border, leading white `magnifyingglass` 17pt heavy, text Avenir Next DemiBold 15pt white, placeholder `#6F6F6F`
- Focus: border becomes 1pt `#FFA200`; cursor amber

**Toggle / Selection**
- Use the roundel language: on = amber disc with white check; off = `#3A3A3A` ring. No green system switches

### Distinctive Components

**List Row (the workhorse)**
- Height 72pt, full content width, no background
- 52pt square picture · 12pt · text block (Row Overline Regular 14 grey, then Row Title Bold 15 white, 1pt apart, optional Inline Tag) · flexible space · optional Row Meta or Row Figure · optional Roundel (14pt before the dots) · Three Dots
- 1pt `#232323` hairline along the bottom, spanning from the picture's left edge to the dots' right edge; no hairline after the last row of a group
- A Row Figure variant ends with a Heavy 24pt number + Heavy 13pt `#6F6F6F` unit (`9 ×`), 16pt before the dots. Keep it to 1–3 characters (money amounts may run to 5–6 characters, e.g. `126.8`, `¥31.50` — use Heavy 20pt with the currency sign as a Heavy 12pt `#6F6F6F` prefix) and do not combine it with a roundel in the same row; longer values (`17.0 km`) go in the Row Meta slot or the overline
- The overline and title must fit: shorten the copy rather than let it truncate with an ellipsis

**Paging Row List**
- A vertical stack of four rows is one "page", 318pt wide; the next page starts 18pt to its right, so the left ~46pt of its pictures (and its hairlines) are visible at the right screen edge. Rows on the visible page end at the three dots

**Tile Shelf**
- Horizontal run of square tiles: Set Slabs + 168pt picture (4pt radius), then Row Title Bold 15 at 10pt, Tile Sub Regular 13 grey 1pt below; 14pt between tiles; the third tile is cut by the right edge

**Featured Block (top of a detail or "today" section)**
- Picture 124pt (4pt radius, with Set Slabs if it is a collection) on the left, 16pt gap, text column top-aligned 12pt lower: amber Eyebrow (Bold 11 CAPS +0.4) → Hero Title Heavy 31 CAPS, one or two tight lines → Byline Regular 14 grey → Inline Stat line
- No container, no background; below it, 20pt, a row of Filter Capsules with one white 19pt glyph at the far right (this capsule row fits inside the margins instead of bleeding)

**Hero Figure Block**
- One Heavy 104pt number, left-aligned at the margin, in a ~112pt-tall band. Set the figure's line height to ~0.9× its size and give the band an explicit height that contains it: the figure's top must sit **at least 16pt below the bottom of the header row above** — never let it rise into, or overlap, the page title (check this on screen; fallback fonts run taller than Avenir Next); 12pt to its right a two-line label block whose *bottom edge* sits 18pt above the number's baseline (so it hangs in the lower half of the number): Section-Head-style label (Heavy 14 CAPS white) over an amber Delta line (Bold 11 CAPS). Keep both lines to ~16 characters so they fit beside the number
- Paired variant: two Heavy 58pt figures on one baseline, left one left-aligned and right one right-aligned, each with a grey Caps Caption directly above; the left may carry a `#6F6F6F` Heavy 20pt denominator

**Beat Bars (the chart language)**
- Bars are capsules (fully round ends), vertically centred on a shared midline so they mirror up and down
- *Per-category clusters* (e.g. seven days): each category is a cluster of 5 bars, 5pt wide, 3pt apart, heights = value/max × 112pt × [0.46, 0.78, 1, 0.70, 0.40]; amber. A zero category — nothing happened, or it has not happened yet — is five 5×6pt dots in `#3A3A3A`. Above each cluster the value (Heavy 15 white; a zero category shows a Bold 10 `#6F6F6F` caps word such as `REST` or `OFF`); below, a Caps Caption (Bold 10), today's in white, others grey. No axes, no grid, no legend
- *Progress strip*: ~58 bars, 3.2pt wide, 2.3pt apart, 5–54pt tall, irregular like a waveform, 318pt wide; elapsed bars amber, remaining bars `#3A3A3A`. Below: elapsed (Bold 12 amber) left, a `#6F6F6F` caps caption centre, total (Bold 12 grey) right
- Never use rings, pies, area fills, gradients or square-ended bars

**Figure Strip**
- A 72pt band between two full-width hairlines; three equal columns separated by 1×44pt vertical hairlines; each column left-aligned: Strip Figure Heavy 28 + Figure Unit, with a grey Caps Caption directly beneath. Second and third columns are inset 18pt from their divider

**Next-Up Strip**
- Hairline, then a 62pt row: 40pt picture, 12pt, Caps Caption (Bold 10 grey) over Row Title (Bold 15), and a Caps Link at the right

## 5. Layout Principles

### Spacing System
- Base unit: 2pt; common steps 2, 4, 6, 8, 10, 12, 14, 16, 18, 20, 24, 42
- Screen side margin: 20pt everywhere; focus screens centre a 318pt column (42pt margins)
- Top: content starts 62pt from the top edge; header row 40pt; filter capsules 10pt below the header
- Section head: 24pt above, 6pt (rows) or 16pt (tiles) below
- Row height 72pt; picture-to-text 12pt; roundel-to-dots 14pt
- Tab bar 84pt at the very bottom

### Grid & Container
- Designed on a 402pt-wide artboard; one column; everything left-aligned to the 20pt margin
- There are no containers. Groups are made by a section head above and hairlines between
- Horizontal groups (capsules, paging lists, tile shelves) always bleed off the right edge with a visibly cut item; they never bleed off the left
- A root screen typically stacks: header → capsules → section → rows → section → tiles/figures → tab bar, and fills the screen height — no large empty black area above the tab bar. Capsules appear only where there is something to filter or a scope to switch (categories, week/month/year); otherwise the first block follows the header directly
- Screens scroll under the opaque tab bar: if the content is taller than the screen, let the last section be cut by the tab bar (a section head or half a row peeking is right) rather than shrinking type. If a summary screen must fit without scrolling, shrink the beat-bar height first (112 → 84pt), then drop a row — never the hero figure or the row height
- Browse and home screens should include at least one group that bleeds off the right edge (capsules, a tile shelf, or a paging list) — the sideways cut is part of the look

### Whitespace Philosophy
- **Black is the whitespace.** Density is high — a screen holds two or three full sections — but nothing is boxed, so it stays calm
- **Left edge is law**: mark, title, capsules, heads, pictures and hairlines all start at 20pt
- **Colour is rationed**: amber in small hits (one filled capsule, one or two caps lines, a few discs), everything else black/white/grey, and the pictures explode with colour inside their squares
- **Type contrast replaces spacing**: a 104pt figure next to an 11pt caps line is the hierarchy; gaps stay small

### Border Radius Scale
- Hairline (0pt): rules, bands, the tab bar
- Sharp (2pt): 40–52pt pictures, inline tags, set slabs
- Soft-sharp (4pt): pictures 124pt and larger
- Capsule (999pt): filter capsules, chart bars, search field, labelled button
- Circle (50%): roundels, action discs, avatar, dots
- Nothing in between — no 8/12/16pt rounded rectangles anywhere

## 6. Depth & Elevation

The style is flat. Things are separated by hairlines and by colour, not by lift.

| Level | Treatment | Use |
|-------|-----------|-----|
| Flat (Level 0) | No shadow, no surface colour | Everything: rows, heads, figures, pictures, header, tab bar |
| Action Disc | `rgba(0,0,0,0.6)` blur 10, y 6 | The single floating 56pt amber disc |
| Sheet | `#0D0D0D` sheet with 1pt `#232323` top hairline, scrim `rgba(0,0,0,0.6)` | Overflow menus and pickers (rows inside follow the same row spec) |

**Shadow Philosophy**: a shadow means "this floats over the list". Only the action disc does. Pictures, capsules and the tab bar never cast one; no glows, no blurs, no translucent materials, no gradients in the chrome.

### Motion
- **Press**: rows flash to `#1A1A1A` instantly and fade back over 150ms; discs scale to 0.96
- **Roundel on/off**: the disc scales 0.6 → 1 with a 180ms spring and a light haptic; the ring cross-fades out
- **Capsule select**: amber fill cross-fades over 120ms; no sliding indicator
- **Beat bars**: grow from the midline outward over 300ms ease-out, staggered 15ms per bar, once
- **Navigation**: native push; focus screens rise from the bottom over 300ms
- Nothing loops, nothing bounces for decoration

## 7. Do's and Don'ts

### Do
- Paint every screen `#0D0D0D` edge to edge, header and tab bar included
- Keep amber `#FFA200` to: roundels, one action disc, the selected capsule, caps links/eyebrows/deltas, the active tab, counted chart bars
- Put white — only white — on amber
- Set titles, section heads and figures in Avenir Next Heavy, ALL CAPS, tracked negative
- Write rows as grey Regular 14 on top, white Bold 15 below, with a 52pt square picture on the left and three vertical dots on the right
- Mark state with a 24pt roundel at the right of the row
- Stack two thin slabs above any picture that stands for a set, plan or multi-part item
- Give every listed thing a square picture, each a different saturated colour
- Separate with 1pt `#232323` hairlines and caps section heads
- Let horizontal lists run off the right edge with a cut item
- Draw data as mirrored round-capped bars; make the headline number huge (58–104pt Heavy)
- Label figures with tiny caps (Bold 10–11, +0.5pt) in grey; weld units to figures in `#6F6F6F`

### Don't
- Don't put rows, figures or sections in cards, tiles or rounded panels — no fills lighter than the canvas at rest
- Don't add a second accent or semantic colours (no green checks, no red badges, no blue links)
- Don't set paragraphs, titles or big figures in amber; amber text is 12pt or smaller and capitalised
- Don't use black or dark glyphs on amber
- Don't use thin, light or medium-weight titles, or sentence-case page titles
- Don't round pictures beyond 4pt or crop them to circles (avatar excepted)
- Don't place two big amber discs on one screen, or pair the disc with an amber capsule button
- Don't use gradients, glows, blur materials, or shadows other than the one under the floating disc
- Don't draw rings, donuts, area charts or grid lines; don't square off bar ends
- Don't centre-align list content or section heads; only the focus header and the control row are centred
- Don't strike through or dim finished rows — the roundel says it
- Don't let the chrome borrow a hue from the pictures, and don't use amber inside a picture

## 8. Responsive Behavior

### Device Sizes
| Device | Width | Key Changes |
|--------|-------|-------------|
| iPhone SE | 375pt | Margins stay 20pt; tiles 156pt; hero figure XL 92pt; paging list page 292pt |
| iPhone 16/17 Pro | 393–402pt | Reference layout (all sizes in this document) |
| iPhone Pro Max | 430–440pt | Scale the whole layout uniformly by width/402 — bigger type, same composition |
| iPad | 768pt+ | Content column max 560pt, left-aligned to a 40pt margin; tile shelf shows more tiles; rows do not stretch pictures |

### Dynamic Type
- Row Overline, Row Title, Tile Sub and Byline may scale one or two steps
- Heavy caps titles, figures, caps labels, capsule labels and tab labels are FIXED — the composition depends on them

### Orientation
- Portrait only on iPhone

### Touch Targets
- Row: full 72pt row
- Roundel / check ring: 24pt disc, 44pt hit area
- Three dots: 16×24pt frame, 44pt hit area
- Filter capsule: 32pt tall, 44pt hit height
- Action disc: 56pt / 70pt
- Header glyph: 17–19pt glyph, 44pt hit area

### Safe Area Handling
- Top: the canvas runs under the status bar; first row of content at 62pt
- Bottom: the tab bar's 84pt includes the home indicator; on screens without a tab bar leave 30pt
- The floating disc sits 16pt above the tab bar
- Horizontal lists ignore the right safe margin on purpose (they bleed), never the left

## 9. Agent Prompt Guide

### Quick Color Reference
- Canvas: `#0D0D0D`
- Pressed row: `#1A1A1A`
- Hairline: `#232323`
- Keyline / empty bars / empty ring: `#3A3A3A`
- Set slabs: `#2A2A2A` (back), `#444444` (front)
- Text: `#FFFFFF` / `#B4B4B4` / `#6F6F6F`
- Amber: `#FFA200` (pressed `#E08E00`), content on amber `#FFFFFF`
- Picture fields: `#FF5C8A` `#1B1F4B` `#C8102E` `#2643E9` `#0E5E6F` `#0B8F5A` `#5B2A86` `#F6C02C` `#FF4D2E` `#18A7C9`; shapes `#F7F2E8` `#15090B` `#FF6B4A` `#C6F432` `#FFD23F`

### Example Component Prompts
- "Build a root screen in SwiftUI on `#0D0D0D`, 20pt side margins, content starting 62pt from the top. Header row 40pt: a 24×20pt amber `#FFA200` double-chevron mark (4pt square-cap strokes), 8pt, then the page title in AvenirNext-Heavy 21pt ALL CAPS white, tracking −0.3; trailing two white 19pt heavy SF Symbols and a 28pt circular avatar, 14pt apart. 10pt below: a row of 32pt filter capsules, 8pt gaps — the first filled `#FFA200` with AvenirNext-Bold 13 white, the rest transparent with a 1pt `#3A3A3A` border and AvenirNext-DemiBold 13 white; let the last one be cut by the right edge."

- "Create the list row: 72pt tall, no background. Leading 52pt square picture, 2pt radius (a flat poster: one saturated field + 2–3 bold shapes, drawn with Canvas). 12pt gap. Two lines 1pt apart: AvenirNext-Regular 14 `#B4B4B4` on top, AvenirNext-Bold 15 white below. Trailing: optional 24pt `#FFA200` roundel with a white 11pt `.black` checkmark, 14pt gap, then three white 3.6pt dots stacked vertically. 1pt `#232323` hairline at the bottom from the picture's left edge to the dots; omit it on the last row. For a checkable list, unchecked rows show a 24pt 1pt `#3A3A3A` ring instead of the roundel."

- "Build a section head: AvenirNext-Heavy 14 ALL CAPS white, tracking −0.1, on the left; on the same baseline at the right, `VIEW ALL` in AvenirNext-Bold 11 `#FFA200`, tracking +0.2. 24pt space above, rows begin 6pt below. No divider, no background."

- "Build the hero figure block: one number in AvenirNext-Heavy 104, tracking −5, white, left at the 20pt margin in a 112pt band. To its right (12pt), sitting 18pt above the number's baseline, two lines: AvenirNext-Heavy 14 ALL CAPS white, then AvenirNext-Bold 11 ALL CAPS `#FFA200` (the change vs. last period). Below it, a seven-cluster beat chart: each cluster 5 capsule bars 5pt wide, 3pt apart, vertically centred, heights value/max × 112 × [0.46, 0.78, 1, 0.7, 0.4], `#FFA200`; a zero day is five 5×6pt `#3A3A3A` dots. Value above each cluster in Heavy 15 white, day name below in Bold 10 caps `#B4B4B4` (+0.5), today in white."

- "Build the figure strip: a 72pt band between two 1pt `#232323` hairlines inset 20pt. Three equal columns split by 1×44pt hairlines. Each: AvenirNext-Heavy 28 white (tracking −0.8) with a Heavy 11 caps `#6F6F6F` unit 3pt after it on the baseline, and directly beneath a Bold 10 caps `#B4B4B4` label (+0.5)."

- "Build the featured block: left a 124pt square picture (4pt radius) with two set slabs above it (4pt bars, `#2A2A2A` 96pt wide then `#444444` 110pt wide, 2pt gaps). Right, 16pt away, starting 12pt lower: eyebrow AvenirNext-Bold 11 caps `#FFA200` (+0.4); title AvenirNext-Heavy 31 ALL CAPS white, tracking −0.9, two tight lines; byline Regular 14 `#B4B4B4`; stat line with Bold 13 white values and Regular 13 grey units separated by a `#6F6F6F` dot. No card behind any of it."

- "Add the floating action disc: 56pt circle `#FFA200`, white SF Symbol 21pt `.black`, shadow black 60% blur 10 y 6, bottom-right, 44pt from the right edge and 16pt above the tab bar. Tab bar: 84pt, `#0D0D0D`, 1pt `#232323` top line, five items with 19pt bold filled icons and Bold 9 caps labels (+0.5); active item all `#FFA200`, others white icon + `#B4B4B4` label."

### Iteration Guide
1. Canvas is `#0D0D0D` everywhere and nothing sits on a lighter panel — if you drew a card, delete its background and use a hairline instead
2. Amber `#FFA200` is the only accent and always carries white; count the amber on screen: one capsule, a few tiny caps lines, the roundels, one big disc, one tab
3. Titles, heads and figures are Avenir Next Heavy ALL CAPS with negative tracking; if a title looks polite, it is too light
4. Rows read grey Regular 14 above white Bold 15, with a 52pt square picture left and three vertical dots right, 72pt tall, hairline below
5. State lives in a 24pt amber roundel with a white glyph at the row's right; unchecked is a `#3A3A3A` ring
6. Every item has a square, sharp-cornered, saturated picture — the pictures are the only place other colours appear
7. At most one large amber disc per screen for the main action, and it never touches a row's roundel or ring; text actions are tiny amber caps links
8. Horizontal groups bleed off the right edge with a cut item; everything else hugs the 20pt left margin
9. Sets and plans wear two slabs above their picture. Numbers are heroes: 58–104pt Heavy with tiny grey caps labels and `#6F6F6F` units; data is mirrored round-capped bars, amber vs `#3A3A3A`
10. No gradients, blur, glow, rounded rectangles between 4pt and capsule, or shadows except under the floating disc
