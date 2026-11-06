# Design tokens

The Canva spec and the Android XML must stay in sync. Below is the canonical
palette and metric set; edit **both** sides when you tweak the visual.

## Colour palette

| Token              | Dark (values-night) | Light (values) | Where used                       |
| ------------------ | ------------------- | -------------- | -------------------------------- |
| `screen_bg`        | `#0B1220`           | `#F5F3EE`      | App activities background        |
| `surface_start`    | `#1B2540`           | `#FFFFFF`      | Widget gradient start            |
| `surface_end`      | `#0F1524`           | `#EDE9E0`      | Widget gradient end              |
| `surface_stroke`   | `#2E3956`           | `#D6D1C4`      | 1dp widget border                |
| `text_primary`     | `#F5F7FF`           | `#141A26`      | Secondary HH:mm digits           |
| `text_muted`       | `#9AA6C8`           | `#4A5371`      | City labels, weekday badge       |
| `accent`           | `#6FE7D1`           | `#0E7C7B`      | Main HH:mm digits, dot indicators|
| `divider`          | `#253053`           | `#D6D1C4`      | Hairlines between rows           |

## Type

- **Time digits:** `monospace` (JetBrains Mono / Space Mono recommended if you
  bundle a font later), tabular figures, weight 700 on main, weight 400 on
  secondaries.
- **City / day labels:** system default sans (`Roboto`), weight 500 for city,
  400 for weekday.
- Format string: `HH:mm` (never `h:mm`; the widget is 24-hour-only per spec).

## Metrics (`res/values/dimens.xml`)

| Token                     | Value  | Applies to                                |
| ------------------------- | ------ | ----------------------------------------- |
| `widget_padding`          | 14 dp  | Standard widget outer padding             |
| `widget_padding_slim`     | 12 dp  | Wide 4×1 (tighter)                        |
| `widget_corner`           | 22 dp  | Rounded surface radius on all three sizes |
| `main_time_size`          | 36 sp  | Main digits (wide layouts)                |
| `tall_main_time_size`     | 40 sp  | Main digits (tall 2×4)                    |
| `slim_time_size`          | 22 sp  | Wide 4×1 all digits                       |
| `sec_time_size`           | 18 sp  | Secondary digits, wide 4×2 and tall 2×4   |
| `label_size`              | 12 sp  | Main city + weekday label                 |
| `sec_label_size`          | 10 sp  | Secondary city label                      |
| `slim_label_size`         | 9 sp   | Secondary city label on 4×1               |

## Layout geometry (in cells at 74dp each, minus 30dp system padding)

- Wide 4×1: `minWidth=250dp`, `minHeight=40dp`, `targetCellWidth=4`, `targetCellHeight=1`
- Wide 4×2: `minWidth=250dp`, `minHeight=110dp`, `targetCellWidth=4`, `targetCellHeight=2`
- Tall 2×4: `minWidth=110dp`, `minHeight=250dp`, `targetCellWidth=2`, `targetCellHeight=4`

## Sample content (used in the Canva spec and previews)

- Main: `Bangkok · 14:32 · MON · Local`
- Slot 1: `Tokyo · 16:32`
- Slot 2: `London · 07:32`
- Slot 3: `New York · 02:32`

## Canva page notes

- The design file lives in the Canva account linked to QwenWork.
- Look for the design titled **"TZ Clock — Widget design spec"** (auto-generated
  from this brief). The Canva page numbers roughly correspond to:
  - Slide 1: title card + palette chips
  - Slide 2: Wide 4×1 mockup
  - Slide 3: Wide 4×2 mockup
  - Slide 4: Tall 2×4 mockup
  - Slide 5: annotation / dimension sheet
- If you edit colours in Canva, mirror them back into `res/values/colors.xml` and
  `res/values-night/colors.xml`.
