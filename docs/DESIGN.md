# Kids OS — Shared Design System (`DESIGN.md`)

**Single source of truth** shared across **KidsLauncher** (`com.kidsos.launcher`), **Kids Settings** (`com.kidsos.settings`), and **AOSP OS Overlays** (`device/kids/kidsos_x86_64/`).

---

## 1. Color Tokens

### Light Theme ("Cream & Sky")
| Token | Hex | Usage |
|---|---|---|
| `kids_bg` / `colorBackground` | `#FFFDF6` | Warm cream app & settings canvas |
| `kids_surface_low` | `#F3F7FC` | Primary card surface (`32dp`) |
| `kids_surface` | `#EBF3FB` | Elevated widget & list container |
| `kids_surface_high` | `#E1EDF8` | Dock, search pill, dialog surface |
| `kids_on_surface` | `#1B2432` | Primary readable ink |
| `kids_on_surface_variant` | `#546274` | Secondary hints & captions |
| `kids_sky` (`colorPrimary`) | `#2B9AF3` | Primary buttons, active switches, links |
| `kids_sky_container` | `#D4EEFF` | Tonal sky chips & containers |
| `kids_mint` (`colorSecondary`) | `#2EB88A` | Success, accepted tasks, progress rings |
| `kids_mint_container` | `#C8F7E5` | Tonal mint cards & badges |
| `kids_sun` (`colorTertiary`) | `#F7B731` | Stars, rewards, warm highlights |
| `kids_sun_container` | `#FFEBA8` | Tonal sunny reward badge |
| `kids_coral` (`colorError`) | `#FF6B6B` | Overdue tasks, time-up lock, alerts |
| `kids_coral_container` | `#FFDAD6` | Tonal alert banner & lock card |
| `kids_lavender` | `#9B7BFF` | Creative/library accents |
| `kids_lavender_container` | `#EAE2FF` | Tonal lavender containers |

### Dark Theme ("Deep Navy Night")
| Token | Hex | Usage |
|---|---|---|
| `kids_bg` / `colorBackground` | `#0E1629` | Deep navy night canvas |
| `kids_surface_low` | `#152039` | Card surface (`32dp`) |
| `kids_surface` | `#1B2846` | Widget & list surface |
| `kids_surface_high` | `#233357` | Dock, search pill, sheet surface |
| `kids_on_surface` | `#F0F4FF` | Primary dark-mode ink |
| `kids_on_surface_variant` | `#B3C0D9` | Secondary dark-mode labels |
| `kids_sky` (`colorPrimary`) | `#79C6FF` | Primary accent |
| `kids_mint` (`colorSecondary`) | `#6DE3B8` | Mint accent |
| `kids_sun` (`colorTertiary`) | `#FFD466` | Sunny yellow accent |
| `kids_coral` (`colorError`) | `#FF8A8A` | Coral alert accent |
| `kids_lavender` | `#C2AEFF` | Lavender accent |

### Deterministic App Icon Plate Palette
Every installed app icon receives a squircle background plate chosen deterministically via `abs(packageName.hashCode()) % 8`:
`#62B6FF` (Sky), `#FFD15C` (Sunny), `#FF8680` (Coral), `#5ED6AC` (Mint), `#B197FC` (Lavender), `#FFA96B` (Peach), `#5CD6E5` (Aqua), `#F78FB3` (Berry).

---

## 2. Typography Tokens (OFL-1.1)
- **Display & Clock (`Fredoka`):**
  - Hero Clock: `52sp`, regular/medium, line-height `56sp`
  - Screen Headlines: `26sp`, medium (`Fredoka`)
- **UI & Body (`Nunito`):**
  - Card Title: `18sp`, bold
  - Body Copy: `15sp`, regular/semibold
  - Icon Labels: `13sp`, semibold (white with soft shadow on wallpaper)
  - Captions/Chips: `12sp`, bold

---

## 3. Shape & Layout Tokens
- **Cards, Widgets, Bottom Sheets, Folders:** `32dp` corner radius (`ShapeAppearance.KidsOS.Card`)
- **Search Pill, Dock Container, Buttons, Status Chips:** `999dp` full pill (`ShapeAppearance.KidsOS.Pill`)
- **Squircle App Icon Shape:** Continuous superellipse (`M 50,0 C 88,0 100,12 100,50 C 100,88 88,100 50,100 C 12,100 0,88 0,50 C 0,12 12,0 50,0 Z` in `config_icon_mask`)
- **Minimum Touch Target:** `56dp` across launcher tiles, dock items, PIN keys, and Kids Settings controls.
- **Spacing Grid:** `8dp` base (`8dp`, `16dp`, `24dp`, `32dp`).

---

## 4. Motion Tokens
- **Bouncy Open/Close (Folders, Drawer, Popups):** `SpringForce(dampingRatio = 0.68f, stiffness = 420f)`
- **Tap Feedback (Icons & Cards):** Scale `1.0f -> 0.93f -> 1.0f` (`SpringForce.DAMPING_RATIO_MEDIUM_BOUNCY`)

---

## 5. OS Overlay Parity (`device/kids/kidsos_x86_64/`)
- `overlay/frameworks/base/core/res/` mirrors `config_icon_mask`, `config_dialogCornerRadius` (`32dp`), `config_bottomDialogCornerRadius` (`32dp`), `config_buttonCornerRadius` (`999dp`), and system palette tokens.
- `overlay/frameworks/base/packages/SystemUI/` styles Quick Settings tiles (`28dp`/`32dp`), status bar padding, and lockscreen clock/greeting with the exact same cream/navy & sky/mint/sunny colors and `Fredoka`/`Nunito` font family.
- `fonts/fonts_kidsos.xml` installs `Nunito` & `Fredoka` into `/system/fonts/`.
- `media/audio/` provides original Python-synthesized CC0-equivalent chimes (`kidsos_ringtone.wav`, `kidsos_notification.wav`, `kidsos_alarm.wav`).
