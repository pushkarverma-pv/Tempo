# UI and responsiveness

## Design principles

Tempo uses a calm productivity visual language: restrained surfaces, clear hierarchy, strong dashboard labels and consistent feedback states. The existing brand is preserved with navy, teal and warm neutral surfaces.

## Colour palette

| Colour | Hex | Primary use |
|---|---|---|
| Ink | `#0E1B2C` | Primary text and headings |
| Paper | `#F1F5F8` | Page background |
| Card | `#FFFFFF` | Cards and form surfaces |
| Line | `#D9E1E8` | Borders and table separators |
| Teal | `#0B7A75` | Primary actions, progress and links |
| Navy | `#14304F` | Top bar, auth brand and completed progress |
| Amber | `#B7791F` | Warning text where needed |
| Red | `#B42318` | Errors and destructive actions |
| Muted | `#5B6B7B` | Secondary text |

Teal text and dark text are paired with light backgrounds to maintain strong contrast. Destructive actions use red on white.

## Typography and spacing

- Headings and logo: Bricolage Grotesque.
- Body, forms and tables: IBM Plex Sans.
- CSS variables define a spacing scale from `0.25rem` to `1.5rem`.
- Cards use a consistent `10px`-style radius and aligned gutters.
- Interactive controls have a 44px minimum touch height.

## Responsive breakpoints

- Base/mobile-first: 360px and below 640px. One-column layouts, full-width controls, wrapped top-bar navigation and contained table scrolling.
- 640px: multi-column auth split begins and the two-column grid/KPI patterns can expand.
- 768px: wider dashboard spacing and compact navigation widths.
- 1280px+: centered 1100px content container and multi-column desktop grids.

## Page adaptation

- Login/register/error/change-password use a centred card and collapse to a single column on phones.
- Dashboards use `repeat(auto-fit, minmax(...))` grids rather than fixed desktop-only columns.
- Every table is inside `.scroll`, preventing whole-page horizontal overflow.
- The admin Chart.js canvas uses `responsive: true` and `maintainAspectRatio: false` inside a fixed-height, width-responsive chart wrapper.
- Top bars use wrapping `nav` elements with compact mobile links.

## Accessibility

- Semantic `header`, `nav`, `main`, `section` and labelled form controls.
- Every form input is paired with a visible label.
- Login/register/password fields include appropriate autocomplete values.
- Flash messages use `role="status"` and `aria-live="polite"`.
- Chart canvases have text alternatives through `role="img"` and `aria-label`.
- A visible three-pixel keyboard focus ring is provided for links, controls and fields.
- Touch targets are at least 44px and layout remains contained without page-level horizontal scrolling.
- Reduced-motion users retain static transitions.
