# Session Bug Fix — Ghanti & Chitthi Glass Icon Visibility (`2026-12-31`)

## Symptom
When tested on a real device from `feat/glass-icons`, both the **Ghanti** and **Chitthi** frosted-glass launcher icons had poor visibility at launcher dock size (`48dp`).

## Root Cause
1. **White-on-white edge washout:** In the first glass pass, the glowing emerald/azure backing shape was small (`rx=126 * 0.92`) and shifted away from the frosted-white foreground. Large sections of the white frosted handset curve and speech-bubble tail sat directly on the pale white pearl canvas with faint rim strokes, causing the silhouettes to wash out at `48dp`.
2. **Undersized launcher presence:** Scaling down to `0.90–0.92` yielded `rmax = 23.5dp` (Ghanti) and `26.7dp` (Chitthi) in `108dp` adaptive space — significantly smaller than sibling white-tile icons like Samay inside Android's `72dp` visible launcher circle.
3. **Weak internal contrast on Chitthi:** The folded-letter V-crease had `0.16` blue opacity and `13px` dots, disappearing at `40–48px`, and the back bubble's protruding tail created a stray dark triangle at bottom-right.

## Fix & Rationale
- **Preserved Direction 2's identity** (white pearl canvas + translucent frosted-white glass refracting a vibrant emerald/cobalt core) rather than abandoning the white tile or frosting.
- **Enlarged & deepened the saturated cores (`~1.3×`):** Scaled Ghanti's emerald core (`rx=162`, `#2CE67B → #046E33`) and Chitthi's sapphire-azure rounded pill core (`#38B8FF → #073EB3`) so **~80% of each frosted-white foreground sits over deep saturated color**, raising launcher presence to `rmax = 27.7dp` / `28.9dp` (matching Samay while staying cleanly inside Android's `33dp` safe circle) and centering optically at `(54.5, 53.1)` / `(53.3, 52.9)`.
- **Eliminated white-on-white overhang washout:** Added cool mint/sky glass fill gradients (`#EAFFF3 → #BDF5D4`, `#EBF5FF → #C2E0FF`), crisp `4.2px` emerald/cobalt-tinted glass refraction border strokes, and tight colored contact shadows (`blur=5.5`) beneath the overhanging handset & speech-bubble edges.
- **Sharpened 40dp anchors & silhouette:** Bolded Ghanti's white/gold ring arcs (`19px`), strengthened Chitthi's etched cobalt V-fold (`0.58` opacity) + `16.5px` cobalt dots, removed the stray bottom-right back-bubble prong, and updated both `ic_launcher_monochrome.xml` and `ghanti_launcher_monochrome.xml` to match.

---

## Follow-Up Visual Fix — Ghanti (Dialer) Redesign (`Option C`)

### Symptom
After the visibility pass, **Chitthi** looked clean and cohesive, but **Ghanti (dialer)** looked clunky/ugly: the enlarged tilted emerald square behind a green-rimmed milky translucent handset clashed geometrically with the curved handset silhouette and read like a dated sticker with yellow lines jammed into one corner.

### Fix & Rationale
- **Replaced Ghanti's tilted-box + outlined-glass handset with Option C (Sculpted Jewel Handset + Frosted Glass 3×3 Keypad):**
  - Inverted the layering so the **hero phone handset** is a solid, silky satin jewel-emerald form (`#38ED86 → #12BA5C → #057536`) with smooth studio lighting (zero muddy outer stroke, zero crooked box behind a curve) for instant 40–48dp legibility on Light & Dark launchers.
  - Paired it with an **airy frosted-glass 3×3 tactile dial-pad card** (`+5°` tilt, crisp emerald keypad dots + warm gold top-right accent key) tucked cleanly upper-right — giving unmistakable **Dialer** personality while echoing **Chitthi's** exact pearl canvas, frosted glass, tilt angle, dots, and warm gold accent.
- **Optical centering & safe zone:** Shifted the composition `(+6px, -8px)` to balance the heavy emerald handset against the lighter frosted keypad inside Android's `72dp` launcher circle (`108dp` bbox `x=[30.0, 77.5]`, `y=[29.0, 77.2]`, `rmax=30.07dp` cleanly inside the `33dp` safe zone).
- **Updated Material You monochrome vector (`ghanti_launcher_monochrome.xml`):** Replaced the old handset + arcs with the matching sculpted handset + crisp 3×3 dot keypad silhouette. Left **Chitthi** (`ic_launcher_*`) and **Tring** (`tring_launcher_*`) untouched.
