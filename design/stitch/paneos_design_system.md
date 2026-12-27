---
name: "PaneOS"
description: "Fluent-inspired desktop operating system shell for Android with crisp window chrome, Cobalt accents, and tactile productivity tools."
---

## Overview

PaneOS is a Windows-inspired desktop operating system environment built for Android landscape viewports. The design system balances crisp productivity chrome with approachable, responsive clarity—combining translucent-inspired layered surfaces, structured window titlebars, and high-contrast Cobalt accents so multiple overlapping apps, document viewers, and desktop widgets remain legible and effortless to navigate.

The aesthetic blends **Corporate / Modern** precision with **Minimalism**: clean rectangular window frames, subtle 1px hairline borders, restrained corner radii (8px windows, 4px controls), and clear typographic hierarchy. Both light and dark desktop polarities are supported, defaulting to dark mode for media/presentation focus and light mode for daytime productivity.

## Colors

The palette is anchored in PaneOS **Cobalt** (`#0067C0`), derived into contrast-compliant light and dark semantic roles. Neutral surfaces step cleanly from desktop canvas to window background to elevated card and flyout containers, ensuring window chrome, toolbars, and document content stay visually distinct without heavy drop shadows.

- **Primary (Cobalt):** Drives active window indicators, primary action buttons, selected tabs, and focus rings.
- **Secondary & Tertiary:** Support quiet metadata, file-type badges, and warm amber/terracotta highlights in widgets and Office decoy apps.
- **Surfaces:** Layered neutrals separate the desktop wallpaper, taskbar, active window chrome, and recessed document viewports.

```yaml
colors:
  cobalt: "#0067C0"
  cobalt-dark-accent: "#60CDFF"
  success: "#107C10"
  warning: "#CA5010"
  light:
    primary: "#004F96"
    on-primary: "#FFFFFF"
    primary-container: "#0067C0"
    on-primary-container: "#DBE7FF"
    secondary: "#485F83"
    on-secondary: "#FFFFFF"
    secondary-container: "#BED6FF"
    on-secondary-container: "#465C80"
    tertiary: "#833900"
    on-tertiary: "#FFFFFF"
    tertiary-container: "#A84C00"
    on-tertiary-container: "#FFE0D1"
    error: "#BA1A1A"
    on-error: "#FFFFFF"
    error-container: "#FFDAD6"
    on-error-container: "#93000A"
    background: "#F3F3F3"
    on-background: "#191C21"
    surface: "#F3F3F3"
    surface-dim: "#D8DAE2"
    surface-bright: "#FBFBFB"
    surface-container-lowest: "#FFFFFF"
    surface-container-low: "#F6F6F6"
    surface-container: "#EDEDED"
    surface-container-high: "#E6E8F0"
    surface-container-highest: "#E1E2EA"
    on-surface: "#191C21"
    surface-variant: "#DDE2F0"
    on-surface-variant: "#414752"
    outline: "#717783"
    outline-variant: "#C1C6D4"
    inverse-surface: "#2D3037"
    inverse-on-surface: "#EFF0F8"
    inverse-primary: "#A6C8FF"
  dark:
    primary: "#A6C8FF"
    on-primary: "#003060"
    primary-container: "#0067C0"
    on-primary-container: "#DBE7FF"
    secondary: "#B0C8F0"
    on-secondary: "#183152"
    secondary-container: "#30476A"
    on-secondary-container: "#9FB6DE"
    tertiary: "#FFB68D"
    on-tertiary: "#532200"
    tertiary-container: "#A84C00"
    on-tertiary-container: "#FFE0D1"
    error: "#FFB4AB"
    on-error: "#690005"
    error-container: "#93000A"
    on-error-container: "#FFDAD6"
    background: "#14171D"
    on-background: "#E1E2EA"
    surface: "#202020"
    surface-dim: "#14171D"
    surface-bright: "#36393F"
    surface-container-lowest: "#14161B"
    surface-container-low: "#262626"
    surface-container: "#2B2B2B"
    surface-container-high: "#333333"
    surface-container-highest: "#3E3E3E"
    on-surface: "#E1E2EA"
    surface-variant: "#414752"
    on-surface-variant: "#C1C6D4"
    outline: "#8B919D"
    outline-variant: "#3A3A3A"
    inverse-surface: "#E1E2EA"
    inverse-on-surface: "#2D3037"
    inverse-primary: "#005EB1"
```

## Typography

PaneOS uses **Wix Madefor Display** for window titles, app headers, and slide headlines, paired with **Instrument Sans** for crisp UI labels, menus, and document body copy, and **Red Hat Mono** for file paths, URLs, shortcuts, and terminal/metadata readouts. (Substituted for Selawik, which is not hosted on Google Fonts.)

```yaml
typography:
  display-lg:
    fontFamily: "Wix Madefor Display"
    fontSize: 36px
    fontWeight: 700
    lineHeight: 42px
    letterSpacing: -0.5px
  display-lg-mobile:
    fontFamily: "Wix Madefor Display"
    fontSize: 28px
    fontWeight: 700
    lineHeight: 34px
    letterSpacing: -0.25px
  headline-lg:
    fontFamily: "Wix Madefor Display"
    fontSize: 28px
    fontWeight: 600
    lineHeight: 36px
    letterSpacing: -0.25px
  headline-md:
    fontFamily: "Wix Madefor Display"
    fontSize: 20px
    fontWeight: 600
    lineHeight: 28px
    letterSpacing: 0px
  title-md:
    fontFamily: "Instrument Sans"
    fontSize: 16px
    fontWeight: 600
    lineHeight: 22px
    letterSpacing: 0px
  body-lg:
    fontFamily: "Instrument Sans"
    fontSize: 15px
    fontWeight: 400
    lineHeight: 22px
    letterSpacing: 0px
  body-md:
    fontFamily: "Instrument Sans"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 20px
    letterSpacing: 0px
  label-lg:
    fontFamily: "Instrument Sans"
    fontSize: 13px
    fontWeight: 600
    lineHeight: 18px
    letterSpacing: 0px
  label-sm:
    fontFamily: "Instrument Sans"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 16px
    letterSpacing: 0.1px
  mono-sm:
    fontFamily: "Red Hat Mono"
    fontSize: 12px
    fontWeight: 400
    lineHeight: 16px
    letterSpacing: 0px
```

## Layout & Spacing

PaneOS renders on a **Fluid Desktop Canvas** (`1280px` target width) with a persistent 48px bottom taskbar, optional left/right desktop icon and widget zones, and floating or maximized app windows. All internal spacing adheres to a strict 4px/8px grid.

```yaml
spacing:
  gutter-xxs: 2px
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-md: 12px
  gutter-lg: 16px
  gutter-xl: 24px
  gutter-xxl: 32px
  window-pad: 16px
  taskbar-h: 48px
```

## Elevation & Depth

Depth in PaneOS is conveyed through **Tonal Layers** and **Subtle Hairline Outlines** (`1px` `outline-variant`) paired with restrained ambient shadows on active floating windows and flyouts. Inactive windows sit slightly lower in tonal contrast, while active windows, Start Menu panels, and modal dialogs step forward cleanly. Never use pure `#000000` backgrounds in dark mode.

## Shapes

PaneOS uses disciplined, utilitarian corner radii: **8px** (`DEFAULT`) for application windows, flyouts, and widget cards, **4px** (`sm`) for buttons, inputs, toolbar pills, and list row highlights, and **0px** (`none`) for snapped full-screen edges.

```yaml
rounded:
  none: 0px
  sm: 4px
  DEFAULT: 8px
  md: 12px
  lg: 16px
  full: 9999px
```

## Motion & Micro-interaction

Motion is crisp and immediate so the virtual cursor and touch-to-desktop interactions feel responsive. Button presses and hover states resolve within 100ms, while window open/restore and panel transitions settle in 200–250ms with a smooth ease-out curve.

```yaml
motion:
  state-change:
    duration: 100ms
    delay: 0ms
    timingFunction: ease-out
  window-transition:
    duration: 200ms
    delay: 0ms
    timingFunction: cubic-bezier(0.16, 1, 0.3, 1)
  panel-enter:
    duration: 250ms
    delay: 0ms
    timingFunction: cubic-bezier(0.16, 1, 0.3, 1)
```

## Voice & Content Strategy

PaneOS copy is **concise, utilitarian, and calm**. Labels use sentence case for body actions and title case for app names and window titles (`PDF & PPTX Viewer`, `PaneBrowser`, `PaneOffice Writer`, `Snipping Tool`). Primary actions name their exact outcome (`Start Slideshow`, `Open Phone File`, `Set Video Wallpaper`, `New Snip`) rather than generic `OK` or `Submit`. File sizes, slide counts, and timestamps use tabular numerals (`12 / 24`, `4.2 MB`, `05:48 AM`).

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Input Field** → `@components/input-field.html` — `input-field-text`, `input-field-icon`
- **List** → `@components/list.html` — `list-single`, `list-two-line`, `list-leading-icon`, `list-trailing-action`, `list-interactive`, `list-interactive-2`
- **Tabs** → `@components/tabs.html` — `tabs-horizontal`, `tabs-with-icon`
