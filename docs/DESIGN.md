# DESIGN

The committed design system for the Coffee Android client: a warm cafe aesthetic. Source of truth lives in code under `composeApp/src/commonMain/kotlin/com/coffee/app/design/`.

## Color

Strategy: Restrained. Tinted warm neutrals carry the surface; honey-amber is the single accent, used only for primary actions, selection, and state. Terracotta and sage appear sparingly for moods and success. No pure black or white anywhere; every neutral is tinted toward the coffee hue.

Light theme (the only theme for this slice):

| Role | Hex | Use |
|---|---|---|
| background (latte foam) | `#F8F3EC` | app background |
| surface (cream) | `#FDFAF4` | cards, sheets |
| surface raised | `#FFFCF7` | elevated cards |
| surface panel | `#EDE3D6` | secondary panels |
| onSurface (espresso) | `#3D2F28` | primary text |
| onSurfaceVariant (mocha) | `#6E5A4E` | muted text |
| primary (honey) | `#D69A52` | actions, selection, state |
| onPrimary (espresso) | `#3D2F28` | text on honey (dark-on-amber, warm and readable) |
| primary container | `#F6E3C6` | tonal buttons, quote hero, selected chips |
| secondary (terracotta) | `#C5765E` | sparing accent |
| tertiary / success (sage) | `#6E8C66` | completed / calm states |
| error (clay) | `#C2503C` | errors |
| outline | `#C7B6A2` / `#DBCDBD` | borders |

`onPrimary` is espresso rather than white: dark-on-amber reads warm and passes contrast on the mid-lightness honey.

## Typography

Two families. Inter (humanist sans) for all UI, body, labels, and data. Fraunces (soft optical serif) reserved for warm display moments only: the home greeting and displayed quotes. No display fonts in labels, buttons, or data.

Scale ratio ~1.2. Body base 16sp / 24 line height. Display sizes 26 to 40sp in Fraunces SemiBold. A dedicated quote style (Fraunces Medium 22/32) for the daily quote.

## Shape

Soft and rounded. Cards 20dp, sheets/hero 28dp, fields 16dp, buttons and chips fully pill (50%). No sharp corners.

## Elevation

Minimal. Warm tonal surfaces and 1dp warm-tinted borders (`outlineVariant`) instead of heavy drop shadows. Surface container steps provide depth via tone, not shadow.

## Motion

150 to 250ms, exponential ease-out (ease-out-quint / quart). Motion conveys state only: task-complete check, list item enter, navigation. No bounce, no elastic, no orchestrated page-load choreography.

## Components (ui-kit)

`CoffeeCard`, `CoffeePrimaryButton` / `CoffeeTonalButton` / `CoffeeTextButton`, `CoffeeTextField`, `CoffeeChip`, `SectionHeader`, `EmptyState` (teaching), `QuoteCard` / `QuoteCardCompact`, `MoodPicker`, plus the app scaffold and bottom navigation. Consistent vocabulary across every screen: same button shape, same field shape, same card treatment.

## Bans honored

No side-stripe borders, no gradient text, no glassmorphism, no hero-metric template, no identical card grids, no modal-first patterns (inline add and bottom sheets preferred). Teaching empty states everywhere. No em dashes in copy.
