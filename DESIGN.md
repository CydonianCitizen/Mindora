---
version: alpha
name: Mindora
description: Quiet Grove - calm, botanical UI for breathing, meditation, and reflection.
colors:
  primary: "#4C662B"
  on-primary: "#FFFFFF"
  primary-container: "#CDEDA3"
  on-primary-container: "#354E16"
  tertiary: "#386663"
  surface: "#F9FAEF"
  on-surface: "#1A1C16"
  surface-container-low: "#F3F4E9"
  outline: "#75796C"
  error: "#BA1A1A"
  dark-primary: "#B1D18A"
  dark-surface: "#12140E"
  dark-on-surface: "#E2E3D8"
typography:
  display: "Fraunces"
  body: "Karla"
  label: "Karla"
spacing:
  xs: "4px"
  sm: "8px"
  md: "12px"
  lg: "16px"
  xl: "24px"
  xxl: "32px"
radii:
  card: "12px"
  pill: "9999px"
---

# Overview

Mindora should feel like a quiet grove: warm, organic, spacious, and unhurried. Olive color, editorial Fraunces headings, readable Karla body text, tonal surfaces, and restrained breathing motion create calm without decoration. Progress and errors stay clear but non-punitive.

# Colors

Use primary for meaningful actions and selected states, never broad decoration. Use primary-container for gentle emphasis and tertiary for secondary wellbeing signals. Build hierarchy with surface tones before outlines. Reserve error for actionable failures. Dark mode keeps the same botanical character.

# Typography

Fraunces is the expressive voice for display and prominent headings. Its optical-size and softness axes may be tuned for large text. Karla handles body, labels, controls, and data. Preserve Material type sizes and accessibility scaling; wrap important text instead of shrinking it.

# Layout

Use an 8px rhythm with 4px for fine alignment. Standard gutters are 24px. Cap general content at 840px and focused practice content at 480px. Compact windows use bottom navigation; widths from 600px use a navigation rail. Short, wide sessions use two columns: visual focus left, guidance and controls right. Session actions stay pinned at the bottom, clear of the navigation bar, while the rest scrolls; on a short screen the heading band tightens first, then the breathing disc or ring shrinks, before anything has to scroll. Primary actions must remain visible or reachable.

# Elevation & Depth

Prefer tonal surface separation over heavy shadows. Use subtle Material elevation only for interactive or layered surfaces. Modal surfaces may use stronger elevation and scrims. Avoid gradients, glass effects, and ornamental shadows.

# Shapes

Cards and grouped content use a 12px radius. Buttons, chips, breathing discs, and compact statuses use full rounding. Keep the shape vocabulary small and soft, not toy-like.

# Components

## Primary button

Filled primary action with on-primary text, full rounding, a minimum 48px touch target, concise verb-first label, clear disabled state, and visible focus.

## Action card

A full-row target on surface-container-low with 12px radius, strong title, optional supporting text, and one clear affordance. The whole card is interactive.

## Filter chip

Use primary-container when selected and a neutral surface when unselected. Labels remain short and selection never depends on color alone.

## Navigation

Show only top-level destinations. Use a bottom bar below 600px and a rail from 600px. Keep icon, label, semantics, and routing consistent.

## Breathing disc

Keep its layout size stable while graphics scale with phase progress. Use shared breath easing and honor reduced motion. Text and controls never move with the animated layer.

# Do's and Don'ts

- Do keep one obvious primary action per state.
- Do preserve negative space and readable wrapping.
- Do expose loading, empty, error, paused, and completed states.
- Do maintain 48px targets, semantic labels, and strong focus.
- Do use native behavior, Material components, and existing tokens first.
- Don't add decorative gradients, dense dashboards, or gamified pressure.
- Don't encode status with color alone.
- Don't shrink text or controls to rescue cramped layouts.
- Don't add a new component when an existing Mindora pattern fits.
