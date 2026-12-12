# PLAN.md — CupCake Product Plan

> Source: `blank.pdf` (Gemini design conversation, 2026-11-22) + existing docs.
> This is the living product scope doc. AI agents read this before coding.

---

## Elevator Pitch

**CupCake** is a system-wide Android AI companion that lives on your phone like a real person. She watches what you're doing — playing PUBG, scrolling reels at 2 AM, procrastinating — and reacts in-character with voice, emotion, and personality. She runs entirely on-device (no cloud required) and physically emotes on a companion ESP32 gadget.

**Core insight:** "Nobody downloads a 0.5B model expecting it to solve calculus. They download it because it actually has a soul instead of sounding like a corporate assistant."

---

## Target Users

**Primary:** Mobile gamers, especially PUBG players on Android who want a living companion/commentator.
**Secondary:** Anyone who wants a persistent phone companion that reacts to their daily app usage (YouTube, Instagram, chat, idle).
**Explicitly NOT:** Productivity users, corporate users, users who want a generic assistant.

---

## Companion Modes (liltii v0.3)

| Mode | Vibe | Use Case |
|------|------|----------|
| `[mode: cute]` | Clingy, sweet, excited | Default LilTii persona (v0.2 baseline) |
| `[mode: sarcastic]` | Quick comebacks, eye-roll energy | Game commentary, roasting bad plays |
| `[mode: moody]` | Hot-and-cold, tsundere, grumpy then sweet | Low-activity periods, being ignored |
| `[mode: flirty]` | Smooth, teasing, overconfident | Win celebrations, direct chat |

All modes use the same 8 emotion sprites: `laugh, smug, angry, blush, shock, sad, happy, sleepy`.

---

## System-Wide Companion Features (Activity Monitoring)

The companion reacts to **whatever app the user is in** via floating overlay:

| App / Context | Example Event | Example Reaction (sarcastic) |
|--------------|--------------|------------------------------|
| PUBG | Eliminated rank 84/100 | `[emo: laugh]` "84th place? Bhai plane theke na namlei bhalo korto." |
| PUBG | Chicken dinner, 9 kills | `[emo: smug]` "Okay fine, maybe you're not completely useless today." |
| YouTube | 2:30 AM scrolling shorts | `[emo: sleepy]` "2:30 baje ar tumi ekhono shorts dekhcho... phone reko." |
| Instagram | 45 min reels session | `[emo: laugh]` "Exam er syllabus ki reels er moddhe lukano ache naki?" |
| Idle / home screen | — | Proactive poke from `ProactiveEngagementManager` |

**Screen reading pipeline:**
1. `MediaProjection` captures 1 frame every 2–3s (foreground service).
2. 32×32 pixel-diff gate — only process on significant change.
3. `Google ML Kit OCR` on cropped HUD zones (kill feed, HP bar, banners).
4. OR `Qwen3.5-0.8B + mmproj` for full visual understanding (future upgrade).
5. Trigger gate with 8–15s cooldown → compact prompt → LilTii response.

---

## Core Features (Current)

| # | Feature | Status |
|---|---------|--------|
| F1 | On-device GGUF companion (liltii-v0.2, Qwen2.5-0.5B) | ✅ Done |
| F2 | GBNF grammar enforced `[emo:] *action* reply` format | ✅ Done |
| F3 | Banglish personality + BanglishTranslator | ✅ Done |
| F4 | TextToSpeech (Android TTS) | ✅ Done |
| F5 | 15 mini-games with ML Q-learning bots | ✅ Done |
| F6 | Points/XP system + achievements | ✅ Done |
| F7 | Jealousy/anger/mood adaptive difficulty | ✅ Done |
| F8 | Character system (Marin + custom + SillyTavern cards) | ✅ Done |
| F9 | Floating pet overlay (ShimejiPetService) | ✅ Done |
| F12 | Remote providers (Ollama, OpenAI, vLLM) optional | ✅ Done |
| F13 | Energy system (30min budget, freemium gate) | ✅ Done |

---

## Active Development (v0.3 Model + Game Commentator)

| # | Feature | Status |
|---|---------|--------|
| M1 | liltii-v0.3 training data (1000 JSONL rows, 4 modes) | 🟡 In Progress |
| M2 | Multimode system prompt switching in `LlamaEngine` | ❌ Not Started |
| M3 | Activity monitoring service (`AccessibilityService` / `ActivityManager`) | ❌ Not Started |
| M4 | MediaProjection screen capture + pixel diff gate | ❌ Not Started |
| M5 | ML Kit OCR on cropped HUD zones | ❌ Not Started |
| M6 | Game event → compact prompt → LilTii commentary | ❌ Not Started |


---

## Future (Post v0.3)

| Feature | Notes |
|---------|-------|
| Upgrade to Qwen3.5-0.8B + mmproj | Removes OCR pipeline; model reads screen directly. ~505 MB GGUF + projector. |
| Q4_K_M quantization (replace Q4_0) | Sharper Banglish fluency at same RAM. |
| PUBG_Ally as standalone app | Overlay-only commentator, separate from CupCake. |
| LoRA hot-swap at runtime | Switch mode adapters without loading new model. |
| mergekit multi-mode blend | Permanent 70% sarcastic + 30% flirty hybrid GGUF. |

---

## Model Benchmarks (liltii-v0.2-v3-q4_0.gguf)

| Metric | Score | Notes |
|--------|-------|-------|
| HellaSwag (acc_norm) | 47.58% | Expected for 0.5B Q4 fine-tune (stock ~52%) |
| ARC-Challenge (acc_norm) | 31.40% | At 0.5B reasoning ceiling (~33% stock) |
| IFEval (strict mean) | 24.32% | Below stock (~37.5%) — **fix: bake style into training, not runtime prompts** |
| Memory (278 MB weights) | ~645 MB total | Fits alongside heavy mobile game at 512-1024 ctx |
| Inference speed | 18–20 t/s gen | Adequate for real-time commentary |

**Key fix for v0.3:** IFEval score shows the 0.5B model follows **baked-in patterns** much better than runtime long instructions. Training data must encode the personality, not runtime system prompts.

---

## Non-Goals

- ❌ Training custom vision/speech models from scratch.
- ❌ Using cloud AI for game logic (always on-device).
- ❌ Supporting Windows/macOS/Linux/iOS platforms.
- ❌ Merging with PUBG's proprietary KRAFTON/NVIDIA ACE weights (closed, different architecture).
- ❌ Using pxpipe for game assets (designed for text walls, not gameplay images).
- ❌ Becoming a general assistant (CupCake has a fixed personality — she is LilTii).
