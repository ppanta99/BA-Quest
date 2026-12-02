---
name: Cupertino Modern
colors:
  surface: '#faf9fe'
  surface-dim: '#dad9df'
  surface-bright: '#faf9fe'
  surface-container-lowest: '#ffffff'
  surface-container-low: '#f4f3f8'
  surface-container: '#eeedf3'
  surface-container-high: '#e9e7ed'
  surface-container-highest: '#e3e2e7'
  on-surface: '#1a1b1f'
  on-surface-variant: '#414755'
  inverse-surface: '#2f3034'
  inverse-on-surface: '#f1f0f5'
  outline: '#717786'
  outline-variant: '#c1c6d7'
  surface-tint: '#005bc1'
  primary: '#0058bc'
  on-primary: '#ffffff'
  primary-container: '#0070eb'
  on-primary-container: '#fefcff'
  inverse-primary: '#adc6ff'
  secondary: '#4a47d2'
  on-secondary: '#ffffff'
  secondary-container: '#6462ec'
  on-secondary-container: '#fffbff'
  tertiary: '#006b27'
  on-tertiary: '#ffffff'
  tertiary-container: '#008733'
  on-tertiary-container: '#f7fff2'
  error: '#ba1a1a'
  on-error: '#ffffff'
  error-container: '#ffdad6'
  on-error-container: '#93000a'
  primary-fixed: '#d8e2ff'
  primary-fixed-dim: '#adc6ff'
  on-primary-fixed: '#001a41'
  on-primary-fixed-variant: '#004493'
  secondary-fixed: '#e2dfff'
  secondary-fixed-dim: '#c2c1ff'
  on-secondary-fixed: '#0c006b'
  on-secondary-fixed-variant: '#332dbc'
  tertiary-fixed: '#72fe88'
  tertiary-fixed-dim: '#53e16f'
  on-tertiary-fixed: '#002107'
  on-tertiary-fixed-variant: '#00531c'
  background: '#faf9fe'
  on-background: '#1a1b1f'
  surface-variant: '#e3e2e7'
typography:
  display-lg:
    fontFamily: Inter
    fontSize: 34px
    fontWeight: '700'
    lineHeight: 41px
    letterSpacing: -0.02em
  display-lg-mobile:
    fontFamily: Inter
    fontSize: 28px
    fontWeight: '700'
    lineHeight: 34px
    letterSpacing: -0.015em
  headline-lg:
    fontFamily: Inter
    fontSize: 22px
    fontWeight: '600'
    lineHeight: 28px
    letterSpacing: -0.012em
  headline-md:
    fontFamily: Inter
    fontSize: 20px
    fontWeight: '600'
    lineHeight: 25px
    letterSpacing: -0.01em
  headline-sm:
    fontFamily: Inter
    fontSize: 17px
    fontWeight: '600'
    lineHeight: 22px
    letterSpacing: -0.008em
  body-lg:
    fontFamily: Inter
    fontSize: 17px
    fontWeight: '400'
    lineHeight: 22px
    letterSpacing: -0.005em
  body-md:
    fontFamily: Inter
    fontSize: 15px
    fontWeight: '400'
    lineHeight: 20px
    letterSpacing: 0em
  body-sm:
    fontFamily: Inter
    fontSize: 13px
    fontWeight: '400'
    lineHeight: 18px
    letterSpacing: 0.005em
  label-md:
    fontFamily: Inter
    fontSize: 12px
    fontWeight: '500'
    lineHeight: 16px
    letterSpacing: 0.01em
  label-sm:
    fontFamily: Inter
    fontSize: 11px
    fontWeight: '500'
    lineHeight: 13px
    letterSpacing: 0.015em
  caption:
    fontFamily: Inter
    fontSize: 10px
    fontWeight: '600'
    lineHeight: 12px
    letterSpacing: 0.02em
rounded:
  sm: 0.25rem
  DEFAULT: 0.5rem
  md: 0.75rem
  lg: 1rem
  xl: 1.5rem
  full: 9999px
spacing:
  gutter: 1rem
  gutter-tablet: 1.25rem
  gutter-desktop: 1.5rem
  margin: 1rem
  margin-tablet: 1.5rem
  margin-desktop: 2.5rem
  space-xs: 0.25rem
  space-sm: 0.5rem
  space-md: 1rem
  space-lg: 1.25rem
  space-xl: 2rem
---

## Brand & Style

The design system embodies the disciplined, restrained precision of classic Cupertino Human Interface Guidelines. It is rooted in structural clarity, intentional white space, and an obsession with detail. The emotional response is one of instant familiarity, quiet confidence, frictionless utility, and technical elegance.

The aesthetic philosophy rests on:
- **Quiet Functionalism:** Content is prioritized above decorative chrome. Chrome exists solely to define hierarchy, orient the user, and provide immediate affordance.
- **Harmonic Tactility:** Interactive elements feel responsive, calibrated, and physically grounded without resorting to heavy ornamentation or skeuomorphism.
- **Seamless Adaptability:** The interface shifts between light and dark contexts natively, ensuring contrast ratios are preserved through coordinated neutral scales and subtle luminous materials.
- **Visual Discipline:** Elimination of superfluous gradient sweeps, loud decorative drop-shadows, and hyper-saturated hues in favor of deliberate tint accents and hairline-precise edge work.

## Colors

The palette relies on standard Apple system values engineered for visual comfort and high legibility across both appearances.

### Neutral Grayscale Foundation
- **Light Appearance Canvas:** Base background `#F2F2F7` (System Grouped Background), secondary surface `#FFFFFF` (System Background).
- **Dark Appearance Canvas:** Base background `#000000` (Pure Canvas), secondary surface `#1C1C1E` (Grouped Secondary), tertiary surface `#2C2C2E` (Grouped Tertiary).
- **System Neutral & Fill:** `#8E8E93` (System Gray) serves as the anchoring midpoint, alongside system fills ranging from transparent dark washes to soft white overlays.

### Chromatic Accents
- **System Tint (Primary):** `#007AFF` (Apple System Blue). Used strictly for interactive text, primary selection rings, active segmented chips, and primary action surfaces.
- **Secondary Accent:** `#5E5CE6` (Apple System Indigo). Reserved for specialty indicators, feature badging, and contextual focal points.
- **Semantic State Tints:** Success (`#34C759`), Destructive (`#FF3B30`), Warning (`#FF9500`). Use sparingly and only to reflect concrete system state.

### Color Rules
- Gradients are banned on informational surfaces; color fills must remain flat, solid, or use standard translucent system material layers.
- Avoid multi-stop colored shadows. Accents must never compete with user-generated content.

## Typography

The typographic hierarchy is built on dynamic, optical scaling using Inter, chosen for its neutral grotesque proportions, high x-height, and precise tracking curves that emulate Apple's San Francisco.

### Typographic Principles
- **Tracking Discipline:** Larger headline sizes use negative letter spacing to retain tightness and density. Small captions and uppercase sub-headers employ positive tracking for enhanced legibility.
- **Weight Pairing:** Pair heavy headlines (`600` or `700`) directly with standard regular text (`400`). Medium (`500`) is strictly reserved for buttons, segmented switches, and small tabular metadata.
- **Hierarchy Ratios:** Establish clear section differentiation through scale and color contrast rather than arbitrary weight proliferation. Primary text carries full luminance; secondary text maps to System Neutral Gray (`#8E8E93`).

## Layout & Spacing

The layout is structured around an adaptive 8-point spatial system, prioritizing content alignment and natural visual rhythm.

### Grid & Form Factors
- **Mobile (< 768px):** 4-column fluid grid. Outer margins are locked to `1rem` (16px), with a standard `1rem` gutter. Grouped list insets sit flush with horizontal margins.
- **Tablet (768px – 1024px):** 8-column layout. Gutters scale to `1.25rem` (20px), margins to `1.5rem` (24px). Split views (Master-Detail) adopt fixed-width navigation panels (320px) alongside fluid canvas areas.
- **Desktop (> 1024px):** 12-column layout. Margin expands to `2.5rem` (40px) with `1.5rem` (24px) gutters. Maximum content canvas clamps at 1200px for reading comfort, staying centered within wide viewports.

### Spacing Guidelines
- Maintain strict alignment along the 4px/8px sub-grid. Component padding never utilizes arbitrary values.
- Form fields and list rows follow standard iOS vertical touch heights: 44px minimum for compact mobile targets, 36px for desktop dense controls.

## Elevation & Depth

Visual separation relies on material hierarchy, layered surface containers, and razor-sharp hairline borders rather than muddy, wide-spread drop shadows.

### Surface Hierarchy
- **Base Layer (L0):** The primary canvas background (`#F2F2F7` Light / `#000000` Dark).
- **Raised Container (L1):** Standard grouped card surfaces (`#FFFFFF` Light / `#1C1C1E` Dark).
- **Elevated / Modals (L2):** Overlay sheets, popovers, and floating sheets (`#FFFFFF` Light / `#2C2C2E` Dark).

### Hairline Dividers
Containers and cell groupings use a signature 0.5px hairline divider:
- **Light Appearance:** `rgba(60, 60, 67, 0.29)` (Separator) or `rgba(60, 60, 67, 0.18)` (Opaque separator).
- **Dark Appearance:** `rgba(84, 84, 88, 0.65)` (Separator) or `rgba(84, 84, 88, 0.60)` (Opaque separator).

### Shadow Behavior
Shadows are nearly invisible, serving only to decouple elevated sheets from the canvas:
- **Card Rest:** No shadow. Cards are defined strictly by background differentiation and structural borders.
- **Floating Controls & Menus:** `0 4px 14px rgba(0, 0, 0, 0.08)` in Light mode; `0 4px 16px rgba(0, 0, 0, 0.45)` with a 0.5px border `rgba(255, 255, 255, 0.12)` in Dark mode.

## Shapes

The design system employs continuous-curve geometry (squircle feel) via refined border-radii that soften data presentation while preserving structure.

- **Standard Containers & Grouped Cards:** `rounded-lg` (1rem / 16px) creates clean, balanced enclosures.
- **Buttons, Inputs & Segmented Controls:** Default roundedness (0.5rem / 8px to 10px) matches native controls.
- **Chips, Pills, & Badges:** Fully circular radii (`9999px`) provide contrast against rectangular cards.
- **Nested Corner Rule:** When nesting elements within containers, the inner radius must equal outer radius minus container padding to maintain concentric curvature.

## Components

### Buttons
- **Primary:** Solid `#007AFF` fill, white typography (`font-weight: 600`), 10px corner radius, no border. Interactive active state: 15% darker overlay, subtle scale tap feedback (`0.98`).
- **Secondary:** Neutral light gray fill (`#E5E5EA` Light / `#2C2C2E` Dark), primary tint typography.
- **Tertiary / Plain:** No fill, accent-colored text (`#007AFF`), standard inline hit target padding.

### Segmented Controls
- A rigid track (`#E5E5EA` Light / `#1C1C1E` Dark) containing an inset sliding thumb.
- Selected segment sits on a white card (`#FFFFFF` Light / `#636366` Dark) with a 0.5px hairline shadow (`0 1px 3px rgba(0,0,0,0.12)`). Typography shifts to bold on the active index.

### Cards & Inset Grouped Lists
- Cards present data either as solitary islands with 16px radii or as iOS-style inset grouped rows.
- Grouped lists feature contiguous rows separated by full-bleed or indented 0.5px hairlines. Last items carry no bottom divider.
- Hover states on interactive rows invoke subtle neutral highlighting (`rgba(0, 0, 0, 0.03)` Light / `rgba(255, 255, 255, 0.05)` Dark).

### Input Fields
- Form inputs feature a flat, tinted background (`#E5E5EA` at 50% opacity Light / `#1C1C1E` Dark), with no border in rest state.
- Focused state activates a crisp 1.5px `#007AFF` outline without halo or glow effects. Placeholder text matches `#8E8E93`.

### Selection Controls
- **Switches:** Classic Cupertino toggle capsule. Off state is neutral gray; active state transitions smoothly to solid green (`#34C759`) or accent blue (`#007AFF`) with a sliding white circular thumb.
- **Checkboxes & Radios:** Scaled 20px controls with a rounded or circular silhouette. Selected state fills with `#007AFF` containing a crisp white icon.

### Theme Switcher
- Compact inline control or segmented pill featuring subtle sun/moon iconography. Smoothly interpolates canvas and container CSS properties over 200ms using a standard ease-in-out curve.