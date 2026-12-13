# Theme and design

One blue health theme, defined only in `common/theme/Theme.java`. No screen hard-codes a colour or font; they all use `Theme` and `UiFactory`.
Blue means good or chosen, red means an error or a destructive action, grey means waiting. There is no green.

## Colours

| Token | Hex | Used for |
|---|---|---|
| NAVY | #14425E | Sidebar, page titles, table header text |
| NAVY_DARK | #0E3249 | Sidebar brand area with the PULSE logo |
| SIDEBAR_HOVER / SIDEBAR_TEXT | #1C5375 / #B9D3E3 | Menu item under the mouse, inactive menu text |
| PRIMARY | #127799 | Primary buttons, links, numbers, logo |
| PRIMARY_HOVER / PRIMARY_PRESSED | #0F6683 / #0C5670 | Primary button states |
| PRIMARY_TINT | #E1F0F7 | Table header, icon circles, info pills |
| SELECTED | #C2E1F7 | Active menu item, selected row, success pills and status |
| BACKGROUND | #EFF7FB | Page background, empty-state boxes |
| SURFACE | #FFFFFF | Cards and inputs |
| TEXT / TEXT_MUTED | #213643 / #59707E | Normal text, hints and subtitles |
| BORDER | #C4D8E4 | Card and input borders |
| ERROR / ERROR_BG | #B3261E / #FDECEA | Validation errors, danger buttons, failed pills |

## Type and sizes

- Font Arial. Page title 24 bold, section 16 bold, field label 13 bold, body 14, hint 12. Home greeting 26, Home numbers 30.
- Spacing 4 / 8 / 16 / 24 px. Card corners 12 px with a soft shadow.
- Header 64 px, sidebar 232 px, table row 36 px, a table shows 3 to 10 rows before it scrolls.
- Field widths: short 170 px (phone, fee, numbers), medium 296 px (names, emails, cities), one form column 320 px.

## Layout of every screen

- **Sidebar**: logo, "MENU" with the role's screens, "ACCOUNT" with My Account. The active item is a rounded light pill.
- **Top bar**: breadcrumb (Role / Screen), today's date, initials avatar, name and role, Sign out.
- **Page**: title and one-line subtitle, then white cards. A card has a title and a one-line subtitle.
  A list and its form sit **side by side** (list on the left, details or form on the right) so there is no empty space.
- **Forms** (`FormGrid`): the label is above the field, every field has a grey hint below it that turns red with the
  error message, required fields have a red `*`. Search filters sit in 3 or 4 columns.
- **Tables** (`DataTable`): record count and a "Filter rows" box above the table; status words are drawn as pills
  (blue = confirmed / completed / paid, red = cancelled / failed, grey = booked / pending). An empty table shows one
  sentence saying why it is empty and what to do next.
- **Status bar** at the bottom: a coloured dot and the last message.
- The payment screen carries a **DEMO** badge so nobody thinks real money moves.

## Home dashboard

Greeting banner with the role's main action, clickable number cards (each opens its screen), an "Up next" list
(appointments, lab tests, waiting reports or recent account changes, depending on the role) and quick-action tiles.
