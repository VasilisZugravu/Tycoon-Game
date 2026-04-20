# 🎨 UI Color Reference & Design System

## Color Palette

### Dark Theme Base Colors
```
APP_BG          = #1F1F1F  (31, 31, 31)       - Main background
PANEL_BG        = #2B2B2B  (43, 43, 43)       - Panel backgrounds
PANEL_BG_DARK   = #232323  (35, 35, 35)       - Top/bottom bars
PANEL_BLOCK     = #333333  (51, 51, 51)       - Card blocks
BORDER          = #4A4A4A  (74, 74, 74)       - Light border
DEEP_BORDER     = #171717  (23, 23, 23)       - Dark border
SOFT            = #AAAAAA  (170, 170, 170)    - Muted text
MUTED           = #CFCFCF  (207, 207, 207)    - Less muted
ACTIVE          = #D6A84F  (214, 168, 79)     - Golden accent (PRIMARY)
ACTIVE_BORDER   = #E7C26D  (231, 194, 109)    - Golden border
INCOME          = #7FD36D  (127, 211, 109)    - Green success
```

## Color Usage

### Primary Accent (Golden - ACTIVE Color)
- Active buttons and tool highlights
- Selected tile indicators
- Important values (money display)
- Viewport indicator in minimap
- Connection notifications

### Secondary Colors
- Cities: **Blue shades** (#5DB0FF, #6EBFFF)
- Industries: **Gold/Orange** (#E0B84C, #F0CA68)
- Roads: **Gray** (#A8A8A8, #B8B8B8)
- Empty: **Dark Green** (#4C524B, #5C6E52)

## Typography

### Font Family
- **Primary:** Roboto (sans-serif)
- **Styles:** Bold for headings, Plain for body

### Font Sizing Hierarchy
```
32pt  → Main Title (MIATA TYCOON)
22pt  → Panel titles (TILE INSPECTOR)
18pt  → HUD values (large numbers)
14pt  → Section headers (OBJECTIVE, LEGEND)
13pt  → Button text, labels
12pt  → Secondary text, tips
11pt  → Small labels
10pt  → Micro labels (HUD labels)
```

## Spacing System

### Standard Gaps
```
4px   - Minimal (separator lines)
6px   - Tight (within component)
8px   - Compact (small spacing)
10px  - Normal (content rows)
12px  - Comfortable (between elements)
14px  - Spacious (inter-panel)
16px  - Panel padding
18px  - Large gaps
```

## Button Styling

### Tool Buttons (80x80)
- Square with rounded corners
- Dark background (PANEL_BLOCK)
- White text when enabled
- Gray text when disabled
- Golden highlight when active
- Cursor: Hand pointer

### Speed/Rect Buttons
- Rectangular with padding
- Same styling as tool buttons
- Larger text area
- Golden when active

### Action Buttons
- Secondary styling (disabled by default)
- Can be enabled based on context

## Border Treatment

### Double Border Pattern
```
Outer: DEEP_BORDER (1pt, very dark)
Inner: BORDER      (1pt, lighter)
Creates inset effect and visual depth
```

### Map Frame (Emphasis)
```
Outer: DEEP_BORDER (2pt - doubled)
Inner: BORDER      (2pt - doubled)
Makes map the central focus
```

## Panel Layout Pattern

```
┌─ Header (title + subtitle + separator)
├─ Info Section (labeled rows with gaps)
├─ Details Area (scrollable content)
└─ Action Footer (buttons or controls)
```

## Animation Parameters

### Pulse Effect
- Frequency: 0.18 radians per frame
- Base alpha: 80
- Variation: ±40
- Refresh rate: 40ms
- Creates smooth sine wave selection highlight

### Traffic Dots
- Size: 4-6px (including shadow)
- Colors: White (passengers), Yellow (goods)
- Speed: Variable based on pathfinding
- Count: 14 active on map

## Responsive Sizing

### Fixed Component Sizes
- Tool buttons: 80×80px
- Minimap: 260×160px
- Right panel: 300px width
- Status bar: Full width × 30px

### Dynamic Components
- Map: Fills available space
- HUD: Centers with flex layout
- Toolbar: Auto-height with consistent spacing

---

## 🎨 Design Principles Applied

1. **Consistency** - Same spacing, sizing, colors throughout
2. **Hierarchy** - Font sizes guide attention
3. **Contrast** - Gold on dark for emphasis
4. **Depth** - Shadows, layers, inset effects
5. **Alignment** - All elements properly aligned
6. **Breathing Room** - Adequate spacing prevents clutter
7. **Color Theory** - Dark theme + gold accent = professional gaming UI

---

## Implementation Notes

All colors are hardcoded in Java as RGB:
```java
new Color(214, 168, 79)  // Golden ACTIVE
new Color(127, 211, 109) // Green INCOME
```

Border creation uses compound borders:
```java
BorderFactory.createCompoundBorder(
    BorderFactory.createCompoundBorder(
        BorderFactory.createLineBorder(DEEP_BORDER),
        BorderFactory.createLineBorder(BORDER)
    ),
    new EmptyBorder(padding)
);
```

---

*This design system ensures visual consistency and professional appearance throughout the Miata Transport Tycoon UI.*
