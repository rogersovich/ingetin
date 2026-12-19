# Ingetin — design direction

Reference: friendly, chunky, tactile mobile UI in the spirit of modern Duolingo (2026), without copying its mascot, colors or type.

## Character
Warm, calm, confident. A bill reminder should lower stress, not add noise. Playfulness lives in touch feedback and one celebration moment (marking a bill paid), not in decoration.

## Color
| Token | Light | Dark | Use |
|---|---|---|---|
| paper | #FAF7F2 | #14161C | app background |
| surface | #FFFFFF | #1E2129 | cards, sheets |
| line | #ECE6DC | #2C303A | borders, dividers |
| ink | #1D2230 | #F2EFEA | primary text |
| muted | #6E7383 | #9CA1AF | secondary text |
| tangerine | #FF6B2C (deep #D9541B) | same | the one accent: primary actions, brand |
| mint | #1FAF6E (deep #168A55) | same | semantic only: paid / success |
| rose | #E5484D | #FF6B70 | semantic only: overdue |

Category colors appear only inside category glyphs, so a bill is recognisable at a glance. They never color buttons or text.

## Type
Nunito (variable, bundled). Rounded terminals match the chunky shapes. ExtraBold for headings and numbers, Bold for labels, Medium for body.

## Shape
- Radii: 12 (inputs, chips), 20 (cards), 16 (buttons), full circle only for the pay check.
- Primary buttons have a 4dp darker "lip" under the face; pressing pushes the face down onto it. This is the tactile signature; it is used on primary actions and the pay check only.
- Cards sit flat on paper with a 1.5dp line border. No shadows, no glow, no glass.

## Motion (dial: 3 of 5, purposeful only)
- Button press: face sinks onto lip (spring, high stiffness).
- Mark paid: ring fills mint, check draws, one particle burst, then the card moves to its next due date or leaves the list. Haptic tick.
- Monthly progress ring animates to its value when data changes.
- First load: cards rise in with a short stagger, once per session.
- Screen change: content slides up a little and fades.
- No endless loops anywhere.

## Illustration
Hand-built vector glyphs per bill category (two-tone, rounded joins). One empty-state illustration (calendar sheet with a checked day) drawn in code. No emoji, no stock illustration.
