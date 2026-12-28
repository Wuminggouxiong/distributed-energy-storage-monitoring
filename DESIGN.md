---
name: "dess-lms — Neutral Instrument"
description: "Precise, restrained industrial monitoring software built from graphite, porcelain, fog grey, calibrated typography, and semantic signals"
colors:
  canvas: "#e3e5e4"
  canvas-subtle: "#e8eae9"
  surface: "#f0f1f0"
  surface-raised: "#f7f8f7"
  overlay: "#ffffff"
  graphite: "#202323"
  graphite-deep: "#1e2121"
  ink: "#232625"
  ink-secondary: "#4d5552"
  ink-muted: "#59615e"
  border: "#d3d7d5"
  border-strong: "#c2c8c5"
  action: "#505855"
  action-hover: "#3b423f"
  state-normal: "#59615e"
  state-offline: "#6f7874"
  state-unknown: "#8b938f"
  critical: "#b9413d"
  warning: "#a86917"
  estimate: "#bd6a36"
typography:
  display:
    fontFamily: '"Barlow Semi Condensed", "Manrope", "Microsoft YaHei UI", "Microsoft YaHei", sans-serif'
    fontSize: "1.75rem"
    fontWeight: 620
    lineHeight: 1.2
    letterSpacing: "0em"
  headline:
    fontFamily: '"Barlow Semi Condensed", "Manrope", "Microsoft YaHei UI", "Microsoft YaHei", sans-serif'
    fontSize: "1.5rem"
    fontWeight: 620
    lineHeight: 1.3
    letterSpacing: "0em"
  title:
    fontFamily: '"Manrope", "Microsoft YaHei UI", "Microsoft YaHei", "PingFang SC", sans-serif'
    fontSize: "0.9375rem"
    fontWeight: 650
    lineHeight: 1.4
    letterSpacing: "0em"
  body:
    fontFamily: '"Manrope", "Microsoft YaHei UI", "Microsoft YaHei", "PingFang SC", sans-serif'
    fontSize: "0.875rem"
    fontWeight: 400
    lineHeight: 1.5
    letterSpacing: "0em"
  label:
    fontFamily: '"Manrope", "Microsoft YaHei UI", "Microsoft YaHei", sans-serif'
    fontSize: "0.75rem"
    fontWeight: 600
    lineHeight: 1.4
    letterSpacing: "0em"
  metric:
    fontFamily: '"Barlow Semi Condensed", "Manrope", "Microsoft YaHei UI", sans-serif'
    fontSize: "2.5625rem"
    fontWeight: 600
    lineHeight: 1.05
    letterSpacing: "0em"
    fontFeature: "tnum"
  mono:
    fontFamily: '"IBM Plex Mono", "Cascadia Mono", Consolas, monospace'
    fontSize: "0.6875rem"
    fontWeight: 400
    lineHeight: 1.5
    letterSpacing: "0em"
    fontFeature: "tnum"
rounded:
  xs: "4px"
  sm: "6px"
  md: "8px"
  lg: "10px"
  xl: "12px"
  pill: "999px"
spacing:
  1: "4px"
  2: "8px"
  3: "12px"
  4: "16px"
  5: "20px"
  6: "24px"
  7: "28px"
  8: "32px"
  9: "36px"
  10: "40px"
  12: "48px"
components:
  button-primary:
    backgroundColor: "{colors.action}"
    textColor: "{colors.overlay}"
    typography: "{typography.label}"
    rounded: "{rounded.sm}"
    padding: "0 14px"
    height: "32px"
  button-primary-hover:
    backgroundColor: "{colors.action-hover}"
    textColor: "{colors.overlay}"
    typography: "{typography.label}"
    rounded: "{rounded.sm}"
    padding: "0 14px"
    height: "32px"
  input-field:
    backgroundColor: "{colors.overlay}"
    textColor: "{colors.ink}"
    typography: "{typography.body}"
    rounded: "{rounded.sm}"
    padding: "4px 11px"
    height: "32px"
  work-surface:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.ink}"
    typography: "{typography.body}"
    rounded: "{rounded.md}"
    padding: "18px"
  instrument-surface:
    backgroundColor: "{colors.graphite-deep}"
    textColor: "{colors.surface-raised}"
    typography: "{typography.metric}"
    rounded: "{rounded.xl}"
    padding: "18px"
  data-row:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.ink}"
    typography: "{typography.body}"
    rounded: "{rounded.md}"
    height: "54px"
  status-chip:
    backgroundColor: "{colors.surface-raised}"
    textColor: "{colors.ink-secondary}"
    typography: "{typography.label}"
    rounded: "{rounded.xs}"
    height: "24px"
  sidebar-active:
    backgroundColor: "{colors.graphite}"
    textColor: "{colors.overlay}"
    typography: "{typography.label}"
    rounded: "{rounded.md}"
    padding: "0 10px"
    height: "40px"
---

# Design System: dess-lms — Neutral Instrument

## Overview

**Creative North Star: "Neutral Instrument".**

dess-lms is an industrial monitoring and battery-life assessment console. Its visual identity comes from precision, restraint, calibrated data presentation, and tonal continuity, not from green energy branding or generic SaaS decoration.

The formal palette is built from neutral graphite, deep instrument black, fog grey, porcelain, and white overlay. Graphite creates structure; porcelain and fog grey create working surfaces; semantic colour is reserved for meaning. A screen should feel like a well-calibrated instrument: quiet at rest, explicit under attention, and trustworthy when data changes.

This system replaces the incumbent pine-and-evergreen identity. Legacy prototype files remain as design evidence only and are not production authority. The production source of truth is `frontend/src/styles/tokens.css`, followed by `frontend/src/styles/index.css`.

The system is applied across all production routes. Shared tokens and components establish one language; individual pages retain task-specific information organization rather than sharing one rigid template.

**Key Characteristics**

- 216px graphite navigation rail and 64px topbar
- Fog-grey canvas `#e3e5e4`, work surface `#f0f1f0`, raised surface `#f7f8f7`, white overlay `#ffffff`
- Neutral graphite action and active states; no green or blue brand colour
- Red only for critical risk, amber only for warnings, copper only for estimates and predictions
- Manrope for UI, Barlow Semi Condensed for instrument numerals, IBM Plex Mono for identifiers and time
- Border-first grouping, minimal depth, no decorative gradients, glow, glass, or surface shadows
- WCAG AA text contrast with tabular numerals and non-colour status labels

## Colors

### Neutral Foundation

- **Canvas** `#e3e5e4`: application background and the field behind open telemetry.
- **Subtle Canvas** `#e8eae9`: topbar, table headers, inset groups, and quiet tonal separation.
- **Work Surface** `#f0f1f0`: panels, data regions, instruments on light ground, and primary work areas.
- **Raised Surface** `#f7f8f7`: metric tiles, mobile records, and secondary information inside a work surface.
- **Overlay** `#ffffff`: dialogs, drawers, dropdowns, inputs, tooltips, and floating layers.
- **Graphite Rail** `#202323`: navigation shell and avatar/action structure.
- **Instrument Surface** `#1e2121`: dark telemetry/scope regions.
- **Raised Graphite** `#292d2c`: controls and brand marks on dark structure.

### Text and Lines

- **Primary Ink** `#232625`: headings, primary data, table titles, and action labels.
- **Secondary Ink** `#4d5552`: form labels, body copy in dense areas, and secondary values.
- **Muted Ink** `#59615e`: metadata, descriptions, and timestamps.
- **Faint Ink** `#77807c`: low-priority annotations that still carry readable text.
- **Disabled Ink** `#7f8884`: disabled controls only; never used for active information.
- **Border** `#d3d7d5`: default one-pixel enclosure and dividers.
- **Strong Border** `#c2c8c5`: emphasized structure and compact controls.
- **Dark Border** `#394240`: outline around dark instrument surfaces.

### Interaction

- **Action** `#505855`: primary button, active pagination, and the neutral default operation colour.
- **Action Hover** `#3b423f`; **Action Active** `#303735`.
- **Action Soft** `#e2e5e3`: selected tonal backgrounds where a neutral fill is required.
- **Hover Surface** `#e5e8e6`; **Selected Surface** `#dfe4e1`.
- **Disabled Surface** `#e4e7e5`; **Disabled Border** `#cfd4d1`.
- **Focus** `#505855` on light surfaces, `#d4d9d6` on dark surfaces; focus uses a 2px outline with 2px offset.
- **Mask** `rgb(24 27 26 / 46%)`: modal and drawer backdrop.

### Semantic Signals

- **Critical Red** `#b9413d`, soft `#f1dfdd`, ink `#98312e`: fault, severe alarm, destructive action, and critical threshold.
- **Warning Amber** `#a86917`, soft `#f1e7d4`, ink `#7b5015`: warning, pending, maintenance, and degraded attention.
- **Estimate Copper** `#bd6a36`, soft `#efe2d7`, ink `#8f4d25`: RUL, fitted trend, prediction, model estimate, and uncertainty.

No other decorative accent colour is part of the system.

### State Rules

**The Neutral Structure Rule.** Green and blue are not brand colours, primary action colours, or default normal-state colours. Structure and ordinary interaction are graphite, fog grey, porcelain, and white.

**The Risk-Only Chromatic Rule.** Chromatic colour is reserved for meaning: red for critical risk, amber for warnings, copper for estimates. A normal state must not borrow a risk colour.

**The Non-Colour Status Rule.** Online/normal, offline, unknown, processing, resolved, and ignored states always pair tone with a visible text label and/or icon or pattern. Similar neutral tones are never the only distinction.

### Chart Encoding

- On dark instrument surfaces: SOC uses a high-luminance porcelain solid line; monitored SOH uses a mid-grey dashed line with a hollow/dotted endpoint.
- In light chart environments: primary series use graphite, secondary series use neutral grey, and the same neutral roles remain stable.
- Threshold lines remain critical red dashed. Threshold labels may use a dark/light neutral halo for contrast, never a glow.
- Estimation and fitted RUL remain copper dashed; measured curves remain neutral graphite.
- Series identity always includes legend text, line style, or marker shape in addition to tone.

## Typography

### Roles

- **UI — Manrope** with Microsoft YaHei UI, PingFang SC, and Noto Sans SC fallbacks: navigation, headings, body, forms, buttons, and prose.
- **Instrument Data — Barlow Semi Condensed**: KPI values, SOC/SOH readings, power, capacity, percentages, and large table metrics.
- **Engineering Identifiers — IBM Plex Mono**: device codes, times, sample coordinates, model equations, and compact technical labels.

Fonts are self-hosted in `frontend/src/assets/fonts/`. Do not substitute a new display face without a compatibility or licensing reason.

### Hierarchy

- **Page Heading** 24px Barlow Semi Condensed 620, line-height 1.35.
- **Topbar Title** 22px Barlow Semi Condensed 620.
- **Panel / Section Title** 15px Manrope 650.
- **Body** 14px Manrope 400, line-height 1.5.
- **Supporting Copy** 13px; **Metadata/Label** 12px; **Compact technical label** 11px minimum.
- **Primary Instrument Reading** 41px; **Secondary reading** 31px; **Tertiary reading** 25px; **Compact metric tile** 24px.
- Keep letter-spacing at zero. Use size, weight, tone, and spacing for hierarchy rather than heavy bold everywhere.

**The Quiet Numerals Rule.** Every changing value, unit, table number, coordinate, and timestamp uses `tabular-nums lining-nums` and explicit `tnum`/`lnum` feature settings. Units sit beside the value with a 4–6px gap and one readable size step lower.

## Layout

### Shell

- Fixed sidebar: 216px, graphite `#202323`, 64px brand area.
- Sticky topbar: 64px, canvas background with a one-pixel bottom border; no backdrop blur.
- Main shell width: `calc(100% - 216px)`.
- Page content: 20px top, 28px horizontal, 34px bottom; content max width 1600px.
- At 900px the sidebar is replaced by the existing mobile drawer; topbar compact status and 44px controls remain visible.
- At 640px page gutters become 12px and primary controls reach a 44px touch height.

### Spacing Scale

Use 4px base steps: `4, 8, 12, 16, 20, 24, 28, 32, 36, 40, 48`.

- Related controls: 8–12px.
- Panel body cadence: 16–20px.
- Between panels: 16–24px.
- Page intro to content: 20px.
- More space above a heading than below it; do not scatter arbitrary local gaps.

### Content Width and Density

- Keep dense tables at a maximum readable content width of 1600px.
- Table header and controls use 12px labels; body rows use 13–14px copy and a 54px standard row rhythm.
- Avoid forcing every business page into the same card grid. Shared tokens and components do not prescribe one page template.

## Elevation & Depth

**The Surface-Contrast Rule.** Hierarchy comes from canvas, work surface, raised surface, and overlay contrast plus one-pixel borders. Ordinary panels use no shadow.

### Shadow Vocabulary

- **Surface** `none`: all panels, cards, tables, metric tiles, and login infrastructure.
- **Dropdown** `0 10px 28px rgb(24 27 26 / 14%)`: menus, select popovers, and transient pickers.
- **Overlay** `0 16px 40px rgb(24 27 26 / 16%), 0 2px 8px rgb(24 27 26 / 8%)`: dialog, drawer, message box.

No glow, coloured halo, glass blur, inner ambient shadow, or gradient depth is allowed.

## Shapes

- **4px**: tags, small utility buttons, compact indicators.
- **6px**: inputs, selects, buttons, pagination items.
- **8px**: panels, tables, dialogs, mobile records, metric tiles.
- **10px**: large modal/drawer containers where the component library supports it.
- **12px**: reserved for future hero instrument surfaces or exceptional large work surfaces.
- **999px**: pills, switches, progress tracks, and circular markers.
- Borders are 1px. Do not add thick decorative side rails to cards. A semantic rule may be full-width and purposeful, such as a chart threshold.

## Components

### App Shell and Navigation

Graphite rail with neutral outlined icons, 40px rows, 8px radius. Hover uses a white tonal wash; active uses a slightly stronger tonal surface and inset neutral outline. No filled green active item.

### Buttons

Primary buttons use neutral action `#505855` with white text. Secondary/plain buttons use overlay with neutral border. Warning, danger, and estimate colours never serve as general-purpose button styles. Disabled controls use disabled surface, border, and ink without lowering opacity to unreadable levels.

### Inputs, Selects, Text Areas

32px default height on desktop, 44px on mobile. Overlay background, one-pixel border, 6px radius. Hover changes the border, focus uses a neutral ring, and disabled uses the disabled surface tokens. Placeholders remain readable and never replace persistent labels.

### Tables and Pagination

Tables sit directly on the work surface with a subtle `#e8eae9` header, one-pixel neutral rules, and transparent body rows. Row hover is `#edf0ee`; selected/current row is `#dfe4e1`. Numbers use instrument or mono roles. Pagination uses neutral active surface; no green active page.

### Tags and Status

Tags always include text. Primary/success/info tags are neutral families; warning tags use amber; danger tags use critical red. Online status is neutral with the text “在线”; offline uses “离线” and a hollow/quieter indicator where a dot is present; unknown uses “未知” and an explicit neutral unknown marker. Colour alone is insufficient.

### Dialogs, Drawers, Menus and Messages

Overlay surfaces are white with neutral 1px borders and the overlay shadow. Headers and footers use neutral dividers. Drawers reuse overlay surface except the mobile navigation drawer, which uses graphite and porcelain text. Masks use the neutral dark mask token.

### Query, Error, Empty, Loading and Stale States

- Retain existing `useQueryState` request sequencing and stale-data preservation.
- `QueryStateBanner` uses a full critical border, critical-soft background, neutral text, and a retry action; no decorative side rail.
- `DetailErrorState` uses a neutral critical icon well and retry action.
- Loading keeps `v-loading`, explicit labels, and `aria-busy`.
- Empty states remain on a work surface with muted text and a real next action where available.

### Charts

`LineChart` accepts the incumbent ECharts option API and passes it through `withNeutralChartTheme` in `frontend/src/utils/chartTheme.js`. Dashboard, Monitoring, History and Assessment share neutral axes, grids, legends, tooltip styling and engineering fonts. SOC/primary measurements use graphite or porcelain; monitored SOH uses lower-luminance dashed encoding; threshold lines remain critical red; fitted RUL remains copper dashed. Visual encodings never alter the underlying metric meaning.

### Business Page Applications

- **Dashboard:** role-aware brief and metric order; fault/pending risk cards are semantic only when their values are greater than zero; recent alarms occupy the first-view primary grid; healthy ranking uses an 80–100 local scale.
- **Monitoring:** instrument readings use Barlow Semi Condensed; six readings form a 3×2 grid at standard desktop widths; active devices and SOC tracks are neutral; device/status/error logic remains unchanged.
- **Alarms:** summary cards are neutral until a real pending/warning/critical count exists; severity tags remain red/amber; detail and handling callouts use full semantic borders.
- **Devices:** neutral status families; normal/offline/fault/maintenance remain explicit through text; responsive record cards preserve operational actions.
- **History:** neutral filter strip and mono metadata; chart and data tables use the shared neutral theme and tabular numerals.
- **Assessment:** capacity-assessed SOH is graphite; RUL and fitted trend are copper; threshold and critical risk are red; prediction card stays visually separate from measured health data.
- **Orders:** priority/status semantics remain; record form and order header use neutral raised surfaces with full borders.
- **Users:** role tags are neutral classification labels, not risk colours; destructive actions remain red.
- **Login:** graphite instrument panel and porcelain form surface; no legacy pine/copper decoration or gradient grid.

### Icons

Use Element Plus Icons only. Default UI size is 16–18px; topbar/navigation icons use consistent outline scale. Colour follows text/interaction tokens. No emoji, Unicode pictograms, or mixed icon families.

## Do's and Don'ts

### Do

- **Do** use `frontend/src/styles/tokens.css` for all new production styling.
- **Do** build hierarchy with surface tone, spacing, typography, alignment, and one-pixel structure.
- **Do** use neutral graphite for primary actions, active navigation, pagination, and ordinary focus.
- **Do** reserve red, amber, and copper for risk, warning, and prediction respectively.
- **Do** show a text label with every status and threshold.
- **Do** use tabular instrument numerals for changing measurements and mono for identifiers/times.
- **Do** keep touch targets and form controls at 44px on mobile.
- **Do** preserve stale-data messaging and retry behaviour during failures.

### Don't

- **Don't** introduce green or blue as a brand, action, or normal-state colour.
- **Don't** use gradients, glows, neon, glassmorphism, decorative blur, or shadowed white cards.
- **Don't** add decorative chromatic decoration to normal states.
- **Don't** put every region inside the same rounded white card.
- **Don't** use `!important` to fight component-library styles; override through Element Plus variables and scoped selectors.
- **Don't** encode SOC, SOH, normal, offline, or unknown status through hue alone.
- **Don't** change business data, API contracts, permissions, or calculation logic for visual consistency.
- **Don't** use display-scale typography inside dense operational panels.
- **Don't** treat prototype files as production CSS; they document direction only.
