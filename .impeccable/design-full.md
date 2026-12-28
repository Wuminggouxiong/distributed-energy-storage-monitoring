# dess-lms Design System — Neutral Instrument

> Status: Part 1 foundation and Part 2 full application complete.  
> Authoritative runtime tokens: `frontend/src/styles/tokens.css`  
> Authoritative global components: `frontend/src/styles/index.css`  
> Font assets: `frontend/src/assets/fonts/`  
> Shared chart foundation: `frontend/src/utils/chartTheme.js`

## North Star

**Neutral Instrument** is a precise, restrained industrial monitoring language. Its identity is built from calibrated neutral surfaces, strong numeric rhythm, explicit state semantics, and engineering data expression.

It is not:

- a green-energy theme;
- a generic white-card SaaS dashboard;
- a dark-mode control room that uses neon for decoration;
- a retro industrial manual.

## Formal Decision

The incumbent Evergreen/Pine system is superseded for production. The former palette remains only in historical prototype files (`DESIGN.md.bak`, earlier Signal Desk variants). Production views and shared infrastructure use Neutral Instrument tokens.

Production rules:

1. Green and blue are not brand, primary action, or normal-state colours.
2. Graphite and tonal neutral surfaces create structure and interaction hierarchy.
3. Red is reserved for critical risk.
4. Amber is reserved for warning and pending risk.
5. Copper is reserved for prediction, fitting, and uncertainty.
6. Normal, offline, and unknown states always include text and/or shape differentiation.
7. New styling consumes tokens; it does not add raw colour values or `!important`.

## Token Reference

### Neutral Primitive Scale

| Token | Value | Role |
|---|---|---|
| `--ni-white` | `#ffffff` | Overlay and highest surface |
| `--ni-gray-25` | `#f7f8f7` | Raised surface inside work areas |
| `--ni-gray-50` | `#f0f1f0` | Primary work surface |
| `--ni-gray-75` | `#e8eae9` | Subtle canvas, table header |
| `--ni-gray-100` | `#e3e5e4` | Main canvas |
| `--ni-gray-line-subtle` | `#dce0de` | Quiet rules |
| `--ni-gray-line` | `#d3d7d5` | Default border |
| `--ni-gray-line-strong` | `#c2c8c5` | Strong border |
| `--ni-gray-350` | `#aeb5b2` | Disabled action / heavy border |
| `--ni-gray-450` | `#7f8884` | Disabled text |
| `--ni-gray-500` | `#77807c` | Faint metadata |
| `--ni-gray-600` | `#66706c` | Quiet secondary label |
| `--ni-gray-700` | `#59615e` | Muted text |
| `--ni-gray-800` | `#4d5552` | Secondary text |
| `--ni-gray-900` | `#3b423f` | Dark action / strong neutral |
| `--ni-ink` | `#232625` | Primary text |
| `--ni-graphite-700` | `#292d2c` | Raised graphite |
| `--ni-graphite-800` | `#202323` | Sidebar |
| `--ni-graphite-900` | `#1e2121` | Dark instrument |

### Surface Roles

| Token | Maps to | Usage |
|---|---|---|
| `--ni-canvas` | `--ni-gray-100` | Application background |
| `--ni-canvas-subtle` | `--ni-gray-75` | Topbar, table head, inset |
| `--ni-surface-1` | `--ni-gray-50` | Standard work surface |
| `--ni-surface-2` | `--ni-gray-25` | Inner tile, mobile record, raised info |
| `--ni-surface-overlay` | white | Dialog, drawer, menu, input, tooltip |
| `--ni-surface-dark` | graphite-900 | Instrument/scope |
| `--ni-surface-dark-raised` | graphite-700 | Control on dark |
| `--ni-sidebar` | graphite-800 | Global rail |

### Interaction Tokens

| Role | Token | Value |
|---|---|---|
| Action | `--ni-action` | `#505855` |
| Action hover | `--ni-action-hover` | `#3b423f` |
| Action active | `--ni-action-active` | `#303735` |
| Action soft | `--ni-action-soft` | `#e2e5e3` |
| Light hover | `--ni-hover-surface` | `#e5e8e6` |
| Selected | `--ni-selected-surface` | `#dfe4e1` |
| Disabled surface | `--ni-disabled-surface` | `#e4e7e5` |
| Disabled border | `--ni-disabled-border` | `#cfd4d1` |
| Focus light | `--ni-focus` | `#505855` |
| Focus dark | `--ni-focus-on-dark` | `#d4d9d6` |
| Mask | `--ni-mask` | `rgb(24 27 26 / 46%)` |

### Semantic Tokens

| Meaning | Base | Soft | Ink |
|---|---|---|---|
| Critical risk | `#b9413d` | `#f1dfdd` | `#98312e` |
| Warning | `#a86917` | `#f1e7d4` | `#7b5015` |
| Estimate / prediction | `#bd6a36` | `#efe2d7` | `#8f4d25` |
| Normal | `#59615e` | `#e5e8e6` | `#3f4744` |
| Offline | `#6f7874` | `#e9ecea` | `#4f5854` |
| Unknown | `#8b938f` | `#eef0ef` | `#5f6763` |

## Typography Implementation

Fonts are self-hosted with `font-display: swap`:

- **Manrope**: Latin UI and Latin text inside Chinese UI.
- **Barlow Semi Condensed**: measurements and changing numeric values.
- **IBM Plex Mono**: identifiers, dates, time, equations, graph coordinates.

Chinese glyphs use the system stack:

```css
"Microsoft YaHei UI", "Microsoft YaHei", "PingFang SC",
"Noto Sans SC", "Noto Sans CJK SC", sans-serif
```

Rules:

- UI body: 14px / 1.5.
- Page title: 24px Barlow Semi Condensed 620.
- Topbar title: 22px Barlow Semi Condensed 620.
- Panel title: 15px Manrope 650.
- Label / metadata: 12px, minimum functional text 11px.
- Instrument reading ramp: 41 / 31 / 25 / 24px.
- Letter spacing remains zero.
- Every changing number uses `tabular-nums lining-nums` plus explicit `tnum` and `lnum`.
- Units follow values with 4–6px spacing, one size role lower, and no baseline drift.

## Spacing, Shape and Layout

### Layout Tokens

- Sidebar: `--ni-sidebar-width: 216px`.
- Topbar: `--ni-topbar-height: 64px`.
- Content max: `--ni-content-max: 1600px`.
- Desktop gutter: `28px`.
- Tablet gutter: `16px`.
- Mobile gutter: `12px`.
- Page top/bottom: `20px / 34px`.

### Spacing Scale

`4, 8, 12, 16, 20, 24, 28, 32, 36, 40, 48px`.

Use tight pairs for label/value and control groups, larger gaps between sections. Do not wrap every section in an identical card.

### Shape

| Token | Value | Usage |
|---|---|---|
| `--ni-radius-xs` | 4px | tags, micro controls |
| `--ni-radius-sm` | 6px | buttons, inputs, pagination |
| `--ni-radius-md` | 8px | surface panels, tables, mobile cards |
| `--ni-radius-lg` | 10px | dialog/message box |
| `--ni-radius-xl` | 12px | reserved large instrument surfaces |
| `--ni-radius-pill` | 999px | status pills and circular marks |

### Depth

- `--ni-shadow-surface: none`
- `--ni-shadow-dropdown`: `0 10px 28px rgb(24 27 26 / 14%)`
- `--ni-shadow-overlay`: `0 16px 40px rgb(24 27 26 / 16%), 0 2px 8px rgb(24 27 26 / 8%)`

Only transient overlays may elevate. No glass blur, glow, gradient or decorative shadow.

## Component Contract

### Shell

- `AppLayout.vue` retains the existing route and auth APIs.
- Sidebar is graphite, 216px, 64px brand block.
- Topbar is opaque canvas with bottom border.
- Mobile keeps acquisition state as “采集中 / 已暂停”, with `aria-label`.
- Sidebar footer identifies demo environment without course-project framing.

### Navigation

- `SideNav.vue` retains existing Element Plus menu API and routes.
- Active state: slight white tonal wash plus neutral inset border.
- No green filled active item and no `!important`.
- Icon family: Element Plus Icons only.

### Buttons

States:

- Default: action or overlay.
- Hover: action hover or neutral hover surface.
- Focus: 2px neutral outline with offset.
- Active: action active.
- Disabled: disabled surface/border/ink.
- Loading: existing Element Plus loading spinner and disabled interaction.

### Inputs and Selects

States:

- Default: white overlay, 1px border.
- Hover: raised surface and stronger border.
- Focus: neutral outer ring.
- Disabled: gray surface, muted text.
- Error: Element Plus danger variable = semantic critical red.
- Mobile: 44px minimum control height.

### Tables

- Header: `#e8eae9`, 11–12px label.
- Body: transparent on work surface.
- Rule: one-pixel `#d8ddda`.
- Hover: `#edf0ee`.
- Selected/current: `#dfe4e1`.
- Mobile below 640px: existing record cards remain; moved onto raised neutral surface.

### Tags / Status

- `primary`, `success`, `info` are neutral families.
- `warning` is amber.
- `danger/error` is critical red.
- Text is always present.
- `online` uses “在线”; `offline` uses “离线”; unknown uses “未知”.
- Shape/icon/pattern must accompany tone whenever two neutral states could otherwise look similar.

### Dialogs / Drawers / Messages

- White overlay, neutral border, 10px class radius.
- Header/footer use neutral dividers.
- Mask is neutral graphite opacity.
- Drawer body retains 20px padding.
- Message toast has neutral border and dropdown-level shadow.

### Data States

| State | Contract |
|---|---|
| Loading | Keep Element Plus loading overlay, explicit loading text, `aria-busy` |
| Empty | Work-surface block, muted explanatory text, useful next action if one exists |
| Error | Persistent in-context state; never only a transient toast |
| Stale | Preserve last usable data and show last-success time + retry |
| Disabled | Neutral disabled surface, border and text; no opacity collapse |

`useQueryState`, `useDetailDrawer`, request sequencing and existing recovery logic must not be rewritten for styling.

## Chart Foundation

`frontend/src/utils/chartTheme.js` exports:

- `chartTokens`
- `neutralSeriesColors`
- `withNeutralChartTheme(option)`

`LineChart.vue` continues accepting the incumbent ECharts option API but passes it through `withNeutralChartTheme` before `setOption`.

Defaults:

- Tooltip: graphite `#1e2121`, porcelain text `#eef0ef`.
- Axis/grid: neutral gray lines; IBM Plex Mono coordinates.
- Legend/text: neutral secondary ink.
- Series defaults: graphite → neutral gray → copper → red → amber.

Shared metric charts in `metrics.js` use neutral series colours. SOC/monitored SOH distinguish by luminance and line style. Copper is not used for monitored temperature or normal power.

Dashboard, Monitoring/History and Assessment now consume the shared neutral chart defaults. Forecast/fitted RUL uses copper; critical thresholds use red; SOC/measured data use graphite/porcelain and line-style separation.

## Part 2 Application Summary

Shared infrastructure from Part 1 is applied to all production views:

| Page | Final application |
|---|---|
| Dashboard | Role-aware title and metric priority for Admin/Operator/Manager; live alarms in first-view grid; neutral risk-only cards; graphite/porcelain trend with dashed monitored SOH; local 80–100 health bars |
| Monitoring | Barlow instrument readings, 3×2 reading grid at standard desktop, neutral device selection and SOC tracks, shared chart theme, mobile horizontal device rail |
| Alarms | Neutral zero-count overview, risk colour only for real counts, amber/red tags, full semantic callout borders, responsive card list |
| Devices | Shared table and form tokens, explicit normal/offline/fault/maintenance labels, responsive record cards |
| History | Neutral query strip, mono metadata, neutral metric chart and table |
| Assessment | Graphite capacity-assessed SOH ring, copper-only RUL/fit surfaces, red threshold, compact non-stretched report cards |
| Orders | Neutral priority classification, semantic urgent/high risk, neutral form and detail surfaces |
| Users | Neutral role tags, danger red reserved for destructive actions, shared dialogs/forms |
| Login | Graphite/porcelain split frame, self-hosted typography, no gradient grid or copper decoration |

### Final Chart Rules

- Dashboard SOC is solid graphite; monitored SOH is dashed neutral gray; red threshold; station status uses gray/amber/offline-neutral.
- Monitoring/History metric series use neutral values; monitored SOH is dashed; only threshold uses red.
- Assessment capacity SOH is solid graphite; fitted RUL uses copper dashed; life-end line uses red dashed.
- No chart uses green or blue as a default series colour.

### Interaction Preservation

All request sequencing, stale-data banners, retry paths, loading flags, filters, pagination, routing, role guards and operation APIs remain intact. Page edits are limited to presentation and computed view order/tone; no backend, API or calculation logic is changed.

### Residual Manual Acceptance

- Visual review on physical iOS/Android touch devices for gesture feel and safe-area behavior.
- Screen-reader walkthrough of chart summaries and complex tables.
- Large-dataset latency with production-scale histories.
- Browser matrix beyond Edge 159.
