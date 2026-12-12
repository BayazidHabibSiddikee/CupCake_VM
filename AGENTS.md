# AGENTS.md — CupCake_VM AI Agent Instruction Manual

> Primary instruction manual for all AI agents on this project.
> Human setup → `README.md`. Task tracking → `BACKLOG.md`. UI rules → `DESIGN.md`.

---

## Project Identity

**CupCake** — An Android AI companion app. A cute, clingy, competitive gyaru (Marin Kitagawa / "LilTii") that runs a small language model **on-device** (GGUF via llama.cpp/JNI), talks out loud, emotes on-screen, plays 15 mini-games, and nags you for snacks. The companion also acts as a **system-wide game commentator and life companion** — reacting via floating overlay to whatever app the user is in (PUBG, YouTube, Instagram, etc.).

**Active model:** `liltii-v0.2-v3-q4_0.gguf` (Qwen2.5-0.5B fine-tune, Banglish/English, 4 modes)
**Next model:** `liltii-v0.3-q4_k_m.gguf` (multimode: sarcastic, moody, flirty, cute)
**Future:** Upgrade base to `Qwen3.5-0.8B` (vision + text, mmproj support) for screen-reading commentary.

---

## Build & Run Commands

```bash
# Standard Android build
./gradlew assembleDebug

# Release build
./gradlew assembleRelease

# Run lint
./gradlew lint

# Run unit tests
./gradlew test

# Run instrumented tests (requires device)
./gradlew connectedAndroidTest

# Clean build
./gradlew clean

# Build only native (llama.cpp JNI)
./gradlew app:externalNativeBuildDebug

# Check CMake native build config
cat app/build.gradle.kts | grep -A5 "cmake"
```

### Model Training (liltii v0.3)
```bash
cd training/
# See training/README.md for Unsloth training script
# Dataset format: liltii_v03_dataset.jsonl (ChatML JSONL)
# Target: Qwen2.5-0.5B → Q4_K_M GGUF
```

---

## Architecture Rules

1. **JNI bridge is the AI boundary** — `LlamaEngine` (JNI) owns all model I/O. No other class calls llama.cpp directly.
2. **GBNF grammar enforced** — Every LLM response MUST pass through `EmotionGrammar.TAG_ACTION`. Format: `[emo: tag] *action* reply`. Never bypass this constraint.
3. **Games always stay on-device** — `GameManager` and all game engines use `LOCAL_LLAMA` only. Cloud provider can never be used for games.
4. **Hilt DI everywhere** — All dependencies injected via Hilt. No `companion object` singletons. (**Note:** KAPT is currently commented out — fix this before adding new @Inject sites.)
5. **Emotion tags drive everything** — `EmotionAssets` maps tag → 2D art stem. Any new personality mode must define all 8 emotion tags: `laugh, smug, angry, blush, shock, sad, happy, sleepy`.
6. **Mode tags in system prompt** — Training and runtime both use `[mode: sarcastic|moody|flirty|cute]` as the first system token. Never hardcode a single personality.
7. **Freemium gate** — `EnergyManager` grants 30-min budget. Messages cost 30s, games cost 1min. Games are never blocked. Pro upgrade via billing-ktx.

---

## Coding Conventions

| Rule | Detail |
|------|--------|
| Language | Kotlin (JVM target 17) + C++ (CMake, ARM64 NEON, llama.cpp) |
| UI | Jetpack Compose + Material3 |
| State | ViewModel + StateFlow/SharedFlow; no LiveData in new code |
| DI | Hilt (fix KAPT before adding @Inject) |
| Coroutines | `viewModelScope`, `lifecycleScope`; never `GlobalScope` |
| Formatting | `ktlint` standard; 4-space indent |
| Naming | `PascalCase` classes, `camelCase` vars, `SCREAMING_SNAKE` constants |
| Package | `com.cupcake.<layer>` — never cross-layer imports (ui → domain → data) |
| Emotion tags | 8 valid values only: `laugh, smug, angry, blush, shock, sad, happy, sleepy` |
| Mode tags | 4 valid values: `sarcastic, moody, flirty, cute` |

---

## Safety Boundaries

- **Never delete chat history** without explicit user confirmation.
- **Never call cloud LLM for game logic** — games are always on-device.
- **Never store raw audio/PCM** to disk — stream to speakers or discard.
- **Never bypass `EnergyManager`** — even for testing; use `EnergyManager.debugGrant()` instead.
- **Never commit `*.gguf` files** — models are in `.gitignore`; they ship via bundled assets, not git.
- **Never put API keys in source** — use `local.properties` or `BuildConfig` injection.
- Do **not** modify `app/src/main/cpp/third_party/llama.cpp/` directly — it's a git submodule.

---

## Key File Map

| Component | Path |
|-----------|------|
| LlamaEngine (JNI) | `app/src/main/java/com/cupcake/ai/LlamaEngine.kt` |
| Emotion assets | `app/src/main/java/com/cupcake/ai/EmotionAssets.kt` |
| GBNF grammar | `app/src/main/java/com/cupcake/ai/EmotionGrammar.kt` |
| Game manager | `app/src/main/java/com/cupcake/game/GameManager.kt` |
| Points system | `app/src/main/java/com/cupcake/game/PointsManager.kt` |
| Floating pet | `app/src/main/java/com/cupcake/service/ShimejiPetService.kt` |
| Activity monitor | `app/src/main/java/com/cupcake/service/ActivityMonitorService.kt` |
| Room database | `app/src/main/java/com/cupcake/data/source/local/AppDatabase.kt` |
| DI module | `app/src/main/java/com/cupcake/di/AppModule.kt` |
| Training data | `training/` |
| PUBG Ally agent | `PUBG_Ally/` |

---

## When You Finish a Task

1. Run `./gradlew lint test` → 0 errors required.
2. If native code changed: `./gradlew assembleDebug` → confirm it builds.
3. Update `BACKLOG.md` (move item to Done).
4. Append one-line entry to `SESSIONS.md` under today's date.
