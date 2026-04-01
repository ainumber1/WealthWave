# Design System Specification: The Architectural Ledger

## 1. Overview & Creative North Star
**Creative North Star: "The Sovereign Gallery"**
This design system moves away from the cluttered, "spreadsheet-heavy" look of traditional fintech. Instead, it adopts the persona of a high-end editorial gallery. We treat financial data as a curated collection of insights. By utilizing **intentional asymmetry**, **exaggerated white space**, and **tonal layering**, we create an environment that feels authoritative yet breathing. The goal is to convey "Stability through Clarity"—where the user feels in total control of their wealth, not overwhelmed by its complexity.

---

## 2. Colors & Surface Architecture
The palette is rooted in a deep, intellectual navy, punctuated by high-chroma trend indicators. We do not use borders to define space; we use light and depth.

### The "No-Line" Rule
**Explicit Instruction:** Designers are prohibited from using 1px solid borders for sectioning or containment. Boundaries must be defined solely through background color shifts. 
*   *Implementation:* A `surface-container-low` (#EEF4FF) section sitting on a `surface` (#F7F9FF) background creates a natural edge without the "boxiness" of traditional UI.

### Surface Hierarchy & Nesting
Treat the UI as a series of physical layers, like stacked sheets of fine vellum.
*   **Base:** `surface` (#F7F9FF)
*   **Secondary Content Areas:** `surface-container-low` (#EEF4FF)
*   **Primary Cards/Modules:** `surface-container-lowest` (#FFFFFF)
*   **Active/Elevated Overlays:** `surface-container-high` (#D9EAFF)

### The "Glass & Gradient" Rule
To elevate the primary navy (#1A2B3C), main Call-to-Actions (CTAs) and Hero highlights should utilize a **Signature Gradient**: 
*   *Linear Gradient (135deg):* `primary` (#041627) to `primary-container` (#1A2B3C).
*   For floating navigation or top-level filters, use **Glassmorphism**: `surface-container-lowest` at 80% opacity with a `backdrop-blur` of 20px.

---

## 3. Typography
We employ a dual-typeface system to balance editorial authority with functional precision.

*   **The Authority (Manrope):** Used for `display` and `headline` scales. Its geometric nature provides a modern, "architectural" feel to large numbers and section titles.
*   **The Engine (Inter):** Used for `title`, `body`, and `label` scales. Inter’s high x-height ensures that complex financial data remains legible at small sizes.

**Hierarchy Strategy:**
*   **Display-LG (3.5rem):** Reserved for total portfolio value.
*   **Headline-SM (1.5rem):** For major module titles (e.g., "Asset Allocation").
*   **Label-MD (0.75rem):** Used for metadata and trend percentages, always in All-Caps with 0.05em letter spacing for a premium "ticker" feel.

---

## 4. Elevation & Depth
We eschew the "drop shadow" of the early 2010s in favor of **Tonal Layering**.

*   **The Layering Principle:** Depth is achieved by "stacking." A white card (`surface-container-lowest`) on a light blue background (`surface-container-low`) provides a soft, natural lift.
*   **Ambient Shadows:** If a card requires a floating state (e.g., a hovered stock entity), use a shadow tinted with the `on-surface` color: `box-shadow: 0 24px 48px -12px rgba(11, 29, 45, 0.08)`.
*   **The "Ghost Border" Fallback:** If accessibility requires a stroke (e.g., in high-contrast modes), use the `outline-variant` (#C4C6CD) at 20% opacity. **100% opaque borders are strictly forbidden.**

---

## 5. Components

### Cards & Lists (The Editorial Module)
*   **Standard:** Use `surface-container-lowest` with a `DEFAULT` (0.5rem) corner radius. 
*   **Rule:** Forbid divider lines between list items. Instead, use a `2.5` (0.5rem) spacing gap or a subtle alternating background shift between `surface-container-lowest` and `surface-container-low`.

### Buttons
*   **Primary:** Signature Gradient (Navy) with `on-primary` (#FFFFFF) text.
*   **Secondary:** `surface-container-highest` (#D2E4FB) background with `primary` text. No border.
*   **Shape:** All buttons must use `full` (9999px) roundedness to contrast against the `DEFAULT` (0.5rem) corners of the dashboard modules.

### Financial Trend Indicators (Chips)
*   **Positive:** `secondary_container` (#7BF8A1) background with `on_secondary_container` (#007239) text.
*   **Negative:** `error_container` (#FFDAD6) background with `on_error_container` (#93000A) text.
*   **Visual Soul:** Use a subtle 2px blur on the background of these chips to make the colors feel "lit from within."

### Input Fields
*   **State:** Default state uses `surface-container-low`. Focus state transitions to `surface-container-lowest` with a 2px `primary` "Ghost Border" at 40% opacity.
*   **Typography:** Labels must use `label-md` and be positioned 0.4rem above the input area.

---

## 6. Do's and Don'ts

### Do:
*   **Use Asymmetric Padding:** Use `10` (2.25rem) padding on the left of a container and `8` (1.75rem) on the right to create a sophisticated, non-template rhythm.
*   **Leverage White Space:** Treat space as a functional element. If a data point is important, surround it with `16` (3.5rem) of empty `surface` space.
*   **Layer Glass:** Use backdrop filters for mobile navigation bars to maintain the sense of "The Digital Curator."

### Don't:
*   **Don't use 1px Dividers:** Never use a line to separate content. If it feels cluttered, increase the spacing scale (e.g., move from `4` to `6`).
*   **Don't use Pure Black:** Avoid #000000. Use `primary` (#041627) for high-contrast text.
*   **Don't Box Everything:** Allow some elements, like large charts or "Total Balance" displays, to bleed to the edge of their parent container to break the "grid" feel.