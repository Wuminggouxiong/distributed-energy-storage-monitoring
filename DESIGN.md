---
name: "分布式储能电站运行监测与寿命评估管理系统"
description: "Calm, instrument-led operations console for distributed energy-storage monitoring and life assessment"
colors:
  canvas-mineral: "#f2f4f1"
  surface-white: "#ffffff"
  surface-soft: "#f8faf8"
  ink-forest: "#172420"
  ink-regular: "#42524c"
  ink-muted: "#66756f"
  border-mist: "#dde5df"
  border-strong: "#c9d5cc"
  primary-evergreen: "#247a64"
  primary-deep: "#185545"
  primary-soft: "#e7f2ee"
  accent-copper: "#d0742d"
  accent-copper-soft: "#fbefe5"
  danger-signal: "#c4423a"
  danger-soft: "#fbeceb"
  warning-amber: "#bd7a16"
  warning-soft: "#fbf2e2"
  success-verdant: "#27865d"
  sidebar-pine: "#16362f"
  sidebar-active: "#2b6356"
typography:
  display:
    fontFamily: '"Microsoft YaHei", "PingFang SC", "Noto Sans SC", system-ui, -apple-system, sans-serif'
    fontSize: "2.5rem"
    fontWeight: 700
    lineHeight: 1.25
    letterSpacing: "0em"
  headline:
    fontFamily: '"Microsoft YaHei", "PingFang SC", "Noto Sans SC", system-ui, -apple-system, sans-serif'
    fontSize: "1.3125rem"
    fontWeight: 700
    lineHeight: 1.35
    letterSpacing: "0em"
  title:
    fontFamily: '"Microsoft YaHei", "PingFang SC", "Noto Sans SC", system-ui, -apple-system, sans-serif'
    fontSize: "0.9375rem"
    fontWeight: 700
    lineHeight: 1.4
    letterSpacing: "0em"
  body:
    fontFamily: '"Microsoft YaHei", "PingFang SC", "Noto Sans SC", system-ui, -apple-system, sans-serif'
    fontSize: "0.875rem"
    fontWeight: 400
    lineHeight: 1.55
    letterSpacing: "0em"
  label:
    fontFamily: '"Microsoft YaHei", "PingFang SC", "Noto Sans SC", system-ui, -apple-system, sans-serif'
    fontSize: "0.75rem"
    fontWeight: 600
    lineHeight: 1.4
    letterSpacing: "0em"
  metric:
    fontFamily: '"Microsoft YaHei", "PingFang SC", "Noto Sans SC", system-ui, -apple-system, sans-serif'
    fontSize: "1.5rem"
    fontWeight: 700
    lineHeight: 1.25
    letterSpacing: "0em"
    fontFeature: "tnum"
  mono:
    fontFamily: '"Cascadia Mono", "SFMono-Regular", Consolas, monospace'
    fontSize: "0.75rem"
    fontWeight: 400
    lineHeight: 1.5
    letterSpacing: "0em"
    fontFeature: "tnum"
rounded:
  xs: "4px"
  sm: "6px"
  md: "7px"
  lg: "8px"
  round: "50%"
spacing:
  xxs: "4px"
  xs: "8px"
  sm: "12px"
  md: "16px"
  lg: "20px"
  xl: "24px"
  page: "28px"
  section: "36px"
components:
  button-primary:
    backgroundColor: "{colors.primary-evergreen}"
    textColor: "{colors.surface-white}"
    typography: "{typography.label}"
    rounded: "{rounded.sm}"
    padding: "8px 15px"
    height: "32px"
  button-primary-hover:
    backgroundColor: "{colors.primary-deep}"
    textColor: "{colors.surface-white}"
    typography: "{typography.label}"
    rounded: "{rounded.sm}"
    padding: "8px 15px"
    height: "32px"
  button-plain:
    backgroundColor: "{colors.surface-white}"
    textColor: "{colors.primary-evergreen}"
    typography: "{typography.label}"
    rounded: "{rounded.sm}"
    padding: "8px 15px"
    height: "32px"
  input-field:
    backgroundColor: "{colors.surface-white}"
    textColor: "{colors.ink-forest}"
    typography: "{typography.body}"
    rounded: "{rounded.sm}"
    padding: "4px 11px"
    height: "32px"
  panel-surface:
    backgroundColor: "{colors.surface-white}"
    textColor: "{colors.ink-forest}"
    typography: "{typography.body}"
    rounded: "{rounded.lg}"
    padding: "18px"
  nav-item-active:
    backgroundColor: "{colors.sidebar-active}"
    textColor: "{colors.surface-white}"
    typography: "{typography.label}"
    rounded: "{rounded.sm}"
    padding: "0 16px"
    height: "42px"
    width: "216px"
---

# Design System: 分布式储能电站运行监测与寿命评估管理系统

## Overview

**Creative North Star: "The Instrumented Control Room"**

The interface behaves like a calm, well-lit control room: a dark pine navigation rail anchors the workspace, while white instrument panels sit on a mineral grey-green field. The mood is operational, steady, and legible before it is decorative; every visual choice helps an operator scan equipment state, compare numbers, or move an alert toward closure.

Depth comes from thin borders, quiet tonal surfaces, and a restrained ambient shadow rather than glass effects or dramatic elevation. Evergreen carries action and healthy state, copper marks estimates and attention, and semantic red and amber appear only when risk or work needs a clear signal. The login screen is the one expressive exception, using a disciplined grid pattern and a copper rule to frame the product without turning the working console into a marketing page.

**Key Characteristics:**

- Fixed pine-green navigation rail (236px) against a mineral canvas (#f2f4f1)
- White instrument panels with thin grey-green borders and an 8px radius
- Evergreen primary actions (#247a64) with copper estimation accents (#d0742d)
- Compact Chinese operations typography, tabular metrics, and monospaced identifiers
- Low ambient shadows and tonal state surfaces instead of heavy elevation
- Responsive collapse to a drawer navigation at 900px and compact grids at 640px

## Colors

The palette is a restrained mineral-and-evergreen system with copper reserved for estimation and attention; semantic red, amber, and verdant are used as status signals rather than decoration.

### Primary

- **Evergreen Action** (#247a64): primary buttons, active navigation accents, positive health emphasis, chart series, focus states, and selected device borders.
- **Deep Evergreen** (#185545): hover and pressed depth for primary actions and strong evergreen text on soft evergreen surfaces.
- **Soft Evergreen** (#e7f2ee): icon wells, model badges, selected rows, avatar backgrounds, and low-emphasis positive surfaces.

### Secondary

- **Estimate Copper** (#d0742d): RUL emphasis, estimation panels, secondary chart series, and attention accents; never used as a general page background.
- **Soft Copper** (#fbefe5): prediction number panels and copper-tinted state surfaces.

### Tertiary

- **Danger Signal** (#c4423a): critical alarms, fault indicators, destructive actions, and the SOH life-end warning line.
- **Danger Wash** (#fbeceb): critical icon wells and danger-tinted backgrounds.
- **Warning Amber** (#bd7a16): general warnings, maintenance state, high-priority work, and medium-health ranking bars.
- **Warning Wash** (#fbf2e2): warning icon wells and attention backgrounds.
- **Success Verdant** (#27865d): online state, resolved status, success feedback, and healthy ranking indicators.

### Neutral

- **Mineral Canvas** (#f2f4f1): application page background behind all working surfaces.
- **Instrument White** (#ffffff): panels, tiles, dialogs, drawers, tables, inputs, and the login form field.
- **Soft Field** (#f8faf8): panel inner tiles, table-row hover, summaries, and quiet section backgrounds.
- **Forest Ink** (#172420): primary text, headings, metric values, and the ECharts dark tooltip fill.
- **Regular Ink** (#42524c): form labels and secondary body copy inside Element Plus controls.
- **Muted Sage** (#66756f): descriptions, labels, captions, timestamps, and metadata.
- **Mist Border** (#dde5df): panel borders, dividers, and table rules.
- **Strong Mist** (#c9d5cc): slightly stronger structural outlines and secondary borders.
- **Pine Rail** (#16362f): fixed sidebar background.
- **Active Pine** (#2b6356): active navigation item fill.

### Named Rules

**The Evergreen Action Rule.** Evergreen (#247a64) is the default signal for primary action, active navigation, and healthy emphasis; copper (#d0742d) must not replace it as the general action color.

**The Copper Estimate Rule.** Copper is a targeted signal for estimation, predictions, or secondary attention; keep it to text, rules, chart series, and small tonic panels rather than large surfaces.

## Typography

**Display / Body / Label-Mono Fonts:** `"Microsoft YaHei", "PingFang SC", "Noto Sans SC", system-ui, -apple-system, sans-serif` for interface copy, with `"Cascadia Mono", "SFMono-Regular", Consolas, monospace` for identifiers and compact technical labels.

The type system is compact and operational. Chinese headings are bold and direct, body text stays at 14px for dense scanning, and numeric metrics carry tabular figures so changing values do not shift layout. Tracking is zero throughout; hierarchy comes from size, weight, color, and spacing rather than condensed or decorative letterforms.

### Hierarchy

- **Display** (700, 40px / 1.25, tracking 0): login statement only; drops to 30px at 900px.
- **Headline** (700, 21px / 1.35, tracking 0): page-intro headings and major page framing.
- **Title** (700, 15px / 1.4, tracking 0): panel titles, card headings, and compact section labels; topbar and device-detail headings scale to 18px where hierarchy requires it.
- **Body** (400, 14px / 1.55, tracking 0): base application copy, forms, descriptions, and table cells.
- **Label** (600, 12px / 1.4, tracking 0): field labels, metadata, eyebrow text, table headers, and compact status labels.
- **Metric** (700, 24px / 1.25, tabular figures): dashboard counters, KPI values, prediction numbers, and health percentages; compact tiles may use 19–21px and large focal values 25px.
- **Mono** (400, 12px / 1.5, tabular figures): station codes, device codes, order numbers, fit equations, and technical identifiers.

**The Quiet Numerals Rule.** Metrics, IDs, equations, and times use tabular numerals or monospaced figures with zero tracking so values remain aligned while data refreshes.

## Layout

The application uses a fixed-width working frame rather than a centered marketing layout. A 236px sidebar is fixed to the left; the main shell takes `calc(100% - 236px)` with a 72px margin-left offset. A sticky 72px topbar spans the main shell, and page content uses 24px top, 28px horizontal, and 36px bottom padding inside a 1600px maximum-width canvas.

Content is organized on a 2–18px spacing rhythm, most often 8px, 10px, 12px, 14px, 16px, 18px, and 20px between related controls or cards. Major sections use 16px gaps, page headers use 20px bottom spacing, and dividers are 1px Mist Border rules.

Dashboard statistics use six equal columns above 1350px, three columns at 1350px and below, and two columns at 640px and below. The dashboard's main analysis grid uses `1.55fr / 0.85fr` and collapses to one column at 1100px. Monitoring uses a 330px device rail beside the chart workspace, collapsing at 1050px; its metric cards run six across above 1420px, three across below 1420px, and two across below 640px. Assessment uses `1.22fr / 0.78fr` and collapses at 1100px.

At 900px the sidebar is hidden and replaced by a 256px left drawer; page padding becomes 18px top, 16px horizontal, and 28px bottom. At 640px filter inputs and selects become full width, detail grids collapse to one column, and page actions wrap left. The login frame uses a `1.05fr / 0.95fr` split above 900px, stacks at 900px, and removes the outer radius and border at 520px.

## Elevation & Depth

The system is border-first and only lightly lifted. Panels sit directly on the mineral canvas with a 1px Mist Border outline; the ambient shadow is deliberately faint, so density and table scanability dominate.

**Shadow Vocabulary**

- **Ambient Panel** (`0 1px 2px rgba(19, 44, 37, 0.04), 0 8px 24px rgba(19, 44, 37, 0.04)`): surface panels, statistic cards, and clickable summary cards.
- **Login Frame** (`0 24px 70px rgba(23, 59, 52, 0.13)`): the single larger elevation on the authentication screen.
- **Live Pulse** (`0 0 0 3px rgba(42, 155, 104, 0.13)`): the small semantic halo around the running simulation dot.

The sticky topbar uses a translucent white surface (`rgba(255, 255, 255, 0.94)`) with a 10px backdrop blur, but body panels remain opaque. Selected and hazardous states are communicated through tonal fills and 2–3px accent borders rather than additional drop shadows.

**The Border-First Depth Rule.** Use a 1px Mist Border and white-on-mineral contrast to establish layers first; add the Ambient Panel shadow only for primary working surfaces, never as a substitute for clear grouping.

## Shapes

The geometric language is squared-off and instrument-like, with small radii that keep dense operational layouts crisp.

- **4px**: ranking bars, progress tracks, and compact status strips.
- **5px**: model badges and small inline markers.
- **6px**: buttons, navigation items, menu rows, inputs, selects, demo-account tiles, alert banners, and RUL notification panels.
- **7px**: icon wells, inner metric tiles, device-list rows, report metric tiles, and order detail headers.
- **8px**: surface panels, KPI cards, metric tiles, dialogs, login frame, brand mark, and avatar buttons.
- **50%**: dots, status pulses, and circular progress rings.

Borders are consistently 1px, except for 2px top accents on monitoring metric cards and 3px left semantic rails on summary cards, RUL estimates, order headers, and alert callouts. The login brand panel adds one 44%-wide, 5px copper bar along its bottom edge. Do not round panels beyond 8px.

## Components

### Buttons

Element Plus buttons carry the action hierarchy. Primary buttons use Evergreen Action (#247a64) with white text, 500 weight, and 6px radius; hover deepens to #185545. Plain buttons keep a white fill with an evergreen label and border, switching to soft evergreen on hover. Danger and warning actions use the semantic red and amber roles. Icon-only controls use 32–36px square footprints with 6px radius.

### Inputs and Selects

Inputs and selects are white, 32px-high Element Plus controls with 6px radius, 1px strong mist borders, regular-ink labels, and evergreen focus rings. Filter-bar inputs are 190px wide by default and keyword search inputs 230px wide. On screens at or below 640px they expand to 100% width. Validation errors use Danger Signal (#c4423a), while disabled controls stay visibly quieter without losing their label.

### Surface Panels

`surface-panel` is the primary grouping primitive: white fill, 1px #dde5df border, 8px radius, and Ambient Panel shadow. Panel heads have a 56px minimum height, 14px/18px padding, a 15px bold title, a 12px muted subtitle, and a 1px bottom divider. Panel bodies use 18px padding; tables and filter bars opt into flush edges.

### Filter Bars and Toolbars

Filter bars are horizontal wrapping rows with 10px gaps and 14px/18px padding above a 1px divider. Controls retain stable widths between 180px and 230px on desktop. Monitoring and assessment toolbars are white surface panels with 12px/16px padding, a left filter group, and a right action group; at 640px they stack vertically.

### KPI Tiles and Metric Cards

Dashboard stat cards combine a 38px rounded-7px icon well, a 12px muted label, and a 24px bold tabular value on white with 8px radius. Monitoring metric cards use a 2px evergreen top edge, 13px/12px padding, a 21px bold value, and a 10–11px note; danger state changes the top edge to red and the fill to #fffafa. Shared detail metrics use `metric-grid` with `auto-fit, minmax(150px, 1fr)` and 12px gaps.

### Navigation and Topbar

The dark Pine Rail (#16362f) is 236px wide and begins with a 72px brand block containing a 36px copper icon tile. Menu items are 42px high, 6px radius, and muted sage by default; hover uses a 7% white wash and active state fills with #2b6356 and white 600-weight text. Submenus remain transparent. The mobile rail opens in a 256px drawer. The topbar repeats the 72px height with a section eyebrow, 18px page title, live simulation indicator, date, and user chip.

### Data Tables and Pagination

Tables use Element Plus structure restyled to the system: 1px Mist Border rules, #f7f9f7 header fill, #50625b 600-weight header text, #f7faf8 row hover, and Forest Ink body text. Primary cells combine a bold title with a 12px muted subtitle or monospaced code. Pagination is right-aligned in a 14px/18px footer separated by a 1px top border.

### Status Tags and Semantic Callouts

Alarm levels, alarm states, work-order states, priorities, and device health use Element Plus tags in light, plain, or dark variants. Text always accompanies color. Alert banners use a 3px left rail with a low-chroma wash: #faf6ee for warning, #fdf2f1 for critical, and evergreen/copper washes for selection or estimates.

### Monitoring Device Rail and Metric Workspace

Device rows are 12px-padded, 7px-radius buttons on transparent ground; hover is #f6f9f7 and the selected row uses #edf6f2 with a #a9cdc1 border. Each row shows name, monospaced code, status tag, station, 11px SOC/SOH/temperature metrics, and a 4px SOC track (#dce8e1 track, #2b8c6d fill). The right workspace pairs a device header, six metric cards, and an ECharts line panel with a compact radio-button metric switcher.

### Assessment SOH Ring and RUL Estimate

The assessment feature uses a 142px circular progress ring with 10px stroke inside a white report panel, paired with a 2×2 grid of #f8faf8 metric tiles. RUL figures sit in Soft Copper (#fbefe5) blocks with a 3px copper left rail and 25px tabular numbers. The history chart uses Evergreen for capacity-calculated SOH, dashed copper for the fitted estimate, and dashed Danger Signal at the 80% life threshold.

### Login Frame

The login screen is a 1120px-maximum, 650px-minimum split frame with an 8px radius and the larger Login Frame shadow. Its left brand panel is #173b34 overlaid with a 42px fine grid, white text, and a 44%-wide copper bottom rule; the right panel is white with a 370px maximum form width. Decorative signal lists disappear at 900px, and the frame becomes full-bleed at 520px.

### Charts

ECharts owns the data-visualization layer. Lines are thin (1.6–2.2px), markers are small or hidden, grids are #edf1ee, axes are #d7e0da with muted labels, and area fills use 9–11% opacity evergreen, copper, or teal. Tooltips use Forest Ink (#17342d) with white text. Animation is restrained to 350–500ms. Status thresholds are always dashed semantic lines with a readable label.

## Do's and Don'ts

### Do:

- **Do** place white panels directly on the mineral canvas (#f2f4f1) with a 1px #dde5df border and 8px radius.
- **Do** reserve #247a64 for primary actions, active navigation, healthy emphasis, and positive data series.
- **Do** use #d0742d and #fbefe5 only for estimates, RUL emphasis, or targeted secondary attention.
- **Do** keep letter spacing at 0 and use tabular figures for every changing metric, percentage, and identifier.
- **Do** keep controls at 6px radius, inner tiles at 7px, panels at 8px, and progress bars at 4px.
- **Do** accompany semantic color with a text label or icon so status is never communicated by color alone.
- **Do** collapse multi-column grids, filter bars, and detail layouts at the established 1100px, 900px, and 640px breakpoints.

### Don't:

- **Don't** use decorative gradient orbs, bokeh blobs, floating glass cards, or purple-blue neon palettes in the working console.
- **Don't** exceed an 8px radius on panels, cards, dialogs, or the login frame.
- **Don't** use display-scale type inside dense panels; 40px display type belongs to the login statement, while operational pages stay at 21px headings or below.
- **Don't** introduce negative letter spacing or viewport-scaled font sizes.
- **Don't** stack heavy shadows; beyond the defined Ambient Panel, Login Frame, and Live Pulse shadows, use borders and tonal fills for separation.
- **Don't** use red, amber, or copper as large decorative page backgrounds; keep them as signal surfaces.
- **Don't** present monitoring SOH and capacity-assessed SOH under the same unqualified “SOH” label in charts or KPI copy.
- **Don't** turn first-phase operational screens into marketing-style hero compositions.
