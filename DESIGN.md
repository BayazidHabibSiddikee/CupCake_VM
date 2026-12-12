# DESIGN.md — CupCake Visual Identity & UI Rules

> AI agents: read this before touching any UI. All token values are exact.
> Human onboarding: see README.md. Compose theme: `app/src/main/java/com/cupcake/ui/theme/`.

---

## Character Visual Identity

**LilTii / Marin Kitagawa** — gyaru aesthetic. Warm, vibrant, slightly overdesigned in a cute way. The UI should feel like a companion's bedroom phone, not a productivity app.

---

## Emotion Sprites (8 canonical tags)

Every response MUST carry exactly one of these tags. `EmotionAssets` maps tag → 2D art + ESP face.

| Tag | Sprite vibe | ESP face | Use case |
|-----|------------|----------|----------|
| `laugh` | Big open laugh, tears of joy | `excited` | Roasting bad plays, funny events |
| `smug` | Side-eye, slow smirk | `happy` | Wins, flex moments |
| `angry` | Puffed cheeks, fist raised | `rage` | Player losing streak, being ignored |
| `blush` | Red cheeks, shy look-away | `wink` | Flirty mode, compliments, wins |
| `shock` | Wide eyes, hands on face | `excited` | Clutch moments, low HP |
| `sad` | Droopy eyes, single tear | `sad` | Player losing, long absence |
| `happy` | Big smile, sparkle eyes | `happy` | Greetings, good mood, idle |
| `sleepy` | Half-lidded, yawning | `sleepy` | Late-night usage, inactivity |

---

## Color System

```kotlin
// com.cupcake.ui.theme.CupCakeColors

// === Background ===
val Background     = Color(0xFF1A0A2E)  // Deep purple-black — the base canvas
val Surface        = Color(0xFF2D1B4E)  // Card/sheet surface
val SurfaceVariant = Color(0xFF3D2560)  // Elevated cards, drawers

// === Primary (LilTii pink-purple) ===
val Primary        = Color(0xFFE040FB)  // Vibrant magenta-purple
val PrimaryVariant = Color(0xFFAA00FF)  // Deep purple for pressed states
val OnPrimary      = Color(0xFF1A0A2E)  // Text on primary buttons

// === Accent ===
val Secondary      = Color(0xFFFF4081)  // Hot pink — hearts, XP fills
val Tertiary       = Color(0xFFFFD740)  // Gold — snack currency, achievements

// === Game Colors ===
val GameWin        = Color(0xFF69F0AE)  // Mint green — victory
val GameLose       = Color(0xFFFF5252)  // Red — defeat
val GameNeutral    = Color(0xFFB0BEC5)  // Grey — neutral game state

// === Mode Accent Colors ===
val ModeSarcastic  = Color(0xFFFF6E40)  // Orange-red — sharp, punchy
val ModeMoody      = Color(0xFF7C4DFF)  // Deep purple — brooding
val ModeFlirty     = Color(0xFFFF4081)  // Pink — playful
val ModeCute       = Color(0xFFFF80AB)  // Soft pink — sweet

// === Text ===
val OnBackground   = Color(0xFFF3E5FF)  // Soft lavender-white
val OnSurface      = Color(0xFFE1BEE7)  // Lavender — secondary text
val Muted          = Color(0xFF7E6B99)  // Muted — timestamps, captions

// === ESP Status ===
val EspConnected   = Color(0xFF69F0AE)  // Green dot
val EspSearching   = Color(0xFFFFD740)  // Yellow — scanning
val EspDisconnected= Color(0xFF455A64)  // Grey — offline

// === Energy Bar ===
val EnergyFull     = Color(0xFFE040FB)
val EnergyLow      = Color(0xFFFF5252)  // <20% energy
val EnergyEmpty    = Color(0xFF455A64)
```

---

## Typography

```kotlin
// Font: Nunito (rounded, friendly) for body; Pacifico (decorative) for character name display
// Source: google_fonts or bundled in assets/fonts/

// Scale
// DisplayLarge: Pacifico 36sp — LilTii's name on HomeScreen
// HeadlineMedium: Nunito SemiBold 20sp — screen titles
// TitleMedium: Nunito SemiBold 16sp — card headers
// BodyMedium: Nunito 14sp — chat bubbles, descriptions
// LabelSmall: Nunito 11sp — timestamps, energy label, mode badge
// MonoMedium: JetBrains Mono 13sp — model stats (t/s, tokens)
```

---

## Spacing System

8px base grid. All padding/margin must be multiples of 4.

```
4px  — micro (chip padding, tight icon padding)
8px  — xs (between items in a row)
12px — sm-alt (card inner padding)
16px — sm (default screen padding)
24px — md (section gap)
32px — lg (between major sections)
48px — xl (bottom nav clearance)
```

---

## Floating Pet Overlay (ShimejiPetService)

- **Size:** ~72×72dp avatar bubble (20% smaller than original after last session's shrink).
- **Position:** Draggable, defaults to bottom-right corner.
- **Opacity:** 90% default; 60% when user is actively typing in another app.
- **Window flags:** `FLAG_NOT_FOCUSABLE | FLAG_LAYOUT_IN_SCREEN` — no touch interference with underlying app.
- **Emotion switch:** Instant sprite swap on new `[emo: X]` tag. No cross-fade — snappy.
- **Commentary pill:** Auto-fading subtitle below the bubble. Max 2 lines. Font: Nunito 12sp, `OnBackground` color. Fades out after 5s.
- **Mode indicator:** Tiny colored dot on pet shoulder: sarcastic=orange, moody=purple, flirty=pink, cute=soft-pink.

---

## Chat Screen

- **Bubbles:** User right (Primary color), LilTii left (Surface color).
- **Emotion header:** Small sprite thumbnail + emotion tag label shown above LilTii's bubble.
- **Streaming tokens:** Show live token stream with blinking cursor at the end of incomplete response.
- **Action text:** `*action*` portions rendered in italic, `Muted` color — visually distinct from dialogue.
- **Timestamps:** `LabelSmall`, `Muted`, right-aligned under each bubble.
- **Token stats:** Optional toggle — shows `[Prompt: 61.4 t/s | Gen: 18.9 t/s]` in `MonoMedium` under LilTii bubbles.

---

## Game Screen

- **Win state:** `GameWin` (#69F0AE) flash on canvas + LilTii's sprite switches to `sad` or `angry` depending on jealousy level.
- **Lose state:** LilTii switches to `smug` or `laugh` — she's happy when you lose.
- **Trash talk:** Rendered as a speech bubble above LilTii's mini avatar. Max 20 words. Auto-dismiss 3s.
- **Difficulty badge:** Pill label `EASY / NORMAL / HARD / CHEATING` in top-right of game board. CHEATING uses `GameLose` red.

---

## Mode Badge (Companion Mode Indicator)

- **Location:** HomeScreen, bottom of pet widget.
- **Shape:** Pill, 10sp `LabelSmall`, color matches mode accent.
- **Labels:** `SARCASTIC` | `MOODY` | `FLIRTY` | `CUTE`
- **Tap:** Opens mode selector bottom sheet.


---

## Interaction Rules

1. **Never interrupt active speech** — while TTS is playing, suppress new LLM requests (except game events).
2. **Emotion swap is instant** — no transition animation; sprite changes snap on new `[emo:]` tag.
3. **Game taps have haptic feedback** — `HapticFeedback.selectionClick()` on every game move.
4. **Energy bar pulses when < 10%** — `EnergyLow` color + subtle pulse animation (300ms, infinite).
5. **Pet drag leaves a trail** — 300ms `Modifier.graphicsLayer` trail of 3 ghost frames at 20% opacity.
6. **Mode switch is smooth** — 200ms crossfade on mode accent color change, sprite stays the same.
