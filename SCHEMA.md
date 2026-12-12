# SCHEMA.md — CupCake Data Architecture

> Data models, Room schema, API contracts, ESP protocol, and training data format.
> AI agents: keep all models consistent with this doc. Update when models change.

---

## 1. Core Domain Models

### 1.1 ChatMessage (Room entity)
```kotlin
@Entity(tableName = "chat_messages")
data class ChatMessage(
    @PrimaryKey val id: String,          // UUID
    val conversationId: String,
    val role: String,                    // "user" | "assistant" | "system"
    val content: String,                 // Raw text (may include [emo:] tags)
    val emotionTag: String?,             // Extracted: "laugh"|"smug"|"angry"|"blush"|"shock"|"sad"|"happy"|"sleepy"
    val modeTag: String?,                // "sarcastic"|"moody"|"flirty"|"cute"
    val tokenCount: Int?,                // From LLM response
    val latencyMs: Long?,
    val timestamp: Long                  // Epoch ms
)
```

### 1.2 ModelConfig
```kotlin
data class ModelConfig(
    val id: String,
    val displayName: String,
    val provider: ModelProvider,         // LOCAL_LLAMA | CUSTOM_OPENAI | CUSTOM_OLLAMA | CUSTOM_VLLM | CUSTOM_OTHER
    val customEndpoint: String?,
    val modelName: String,               // e.g. "liltii-v0.3-q4_k_m.gguf"
    val systemPrompt: String,
    val temperature: Float = 0.65f,     // v0.3 recommended
    val topP: Float = 0.9f,
    val minP: Float = 0.08f,            // Kills low-prob gibberish tokens
    val repeatPenalty: Float = 1.08f,
    val maxTokens: Int = 35,            // Commentary mode; chat can go higher
    val contextLength: Int = 512,       // Commentary mode; chat can be 2048
    val companionMode: CompanionMode = CompanionMode.CUTE
)
```

### 1.3 CompanionMode (Enum — NEW for v0.3)
```kotlin
enum class CompanionMode(val tag: String, val systemPrefix: String) {
    CUTE("cute", "[mode: cute]"),
    SARCASTIC("sarcastic", "[mode: sarcastic]"),
    MOODY("moody", "[mode: moody]"),
    FLIRTY("flirty", "[mode: flirty]")
}
```

### 1.4 ActivityContext (In-memory, not persisted)
```kotlin
data class ActivityContext(
    val appPackage: String,             // e.g. "com.pubg.imobile"
    val appCategory: AppCategory,
    val detectedEvent: String?,         // e.g. "eliminated_early"
    val eventDetail: String?,           // e.g. "rank 84/100"
    val capturedAt: Long
)

enum class AppCategory {
    GAME_PUBG, GAME_OTHER, YOUTUBE, SOCIAL, BROWSING, CHAT, PRODUCTIVITY, IDLE, OTHER
}
```

---

## 2. Room Database Schema

```sql
-- v1 (existing)
CREATE TABLE chat_messages (id TEXT PRIMARY KEY, conversationId TEXT, role TEXT, content TEXT,
  emotionTag TEXT, modeTag TEXT, tokenCount INTEGER, latencyMs INTEGER, timestamp INTEGER);

CREATE TABLE model_configs (id TEXT PRIMARY KEY, displayName TEXT, provider TEXT,
  customEndpoint TEXT, modelName TEXT, systemPrompt TEXT, temperature REAL,
  topP REAL, maxTokens INTEGER, contextLength INTEGER, companionMode TEXT);

CREATE TABLE conversations (id TEXT PRIMARY KEY, characterId TEXT, title TEXT,
  createdAt INTEGER, updatedAt INTEGER);

-- v2 (ADD when activity monitoring ships)
CREATE TABLE activity_log (id INTEGER PRIMARY KEY AUTOINCREMENT, appPackage TEXT,
  appCategory TEXT, detectedEvent TEXT, eventDetail TEXT, capturedAt INTEGER);
```

---

## 3. Training Data Format (JSONL — liltii v0.3)

### Schema
```json
{"messages": [
  {"role": "system", "content": "[mode: sarcastic|moody|flirty|cute]"},
  {"role": "user", "content": "[ctx: game|app|chat] [app: PUBG|YouTube|...] [event: ...] [detail: ...]"},
  {"role": "assistant", "content": "[emo: laugh|smug|angry|blush|shock|sad|happy|sleepy] <1-sentence reaction>"}
]}
```

### Rules
- System: exactly `[mode: X]` — nothing else. No multi-line system prompts.
- User: structured tags for game/app events; plain text for direct chat.
- Assistant: starts with exactly one `[emo: X]` tag, then ONE sentence, under 15 words for 90% of rows.
- Multi-turn: allowed for `[ctx: chat]` only, max 3 turns.

### Dataset Buckets (1,000 total rows)
| Bucket | Count | Tags |
|--------|-------|------|
| Game events (PUBG focused) | 400 (100/mode) | eliminated, chicken_dinner, low_hp, clutch_kill, looting_too_long, camping, afk |
| App/phone events | 250 (~60/mode) | late_night_scroll, long_reels_session, low_battery, opened_study_app |
| Companion chat | 350 (~90/mode) | 2–3 turn Banglish + English banter |

### Sample rows (from blank.pdf)
```jsonl
{"messages": [{"role": "system", "content": "[mode: sarcastic]"}, {"role": "user", "content": "[ctx: game] [app: PUBG] [event: eliminated_early] [detail: rank 84/100]"}, {"role": "assistant", "content": "[emo: laugh] 84th place? Bhai plane theke na namlei bhalo korto, lobby speedrun cholche naki?"}]}
{"messages": [{"role": "system", "content": "[mode: moody]"}, {"role": "user", "content": "[ctx: game] [app: PUBG] [event: eliminated_early] [detail: rank 84/100]"}, {"role": "assistant", "content": "[emo: angry] Ugh, abar more gela? Next match e bhalo na khelte parle ami kothai bolbo na."}]}
{"messages": [{"role": "system", "content": "[mode: flirty]"}, {"role": "user", "content": "[ctx: game] [app: PUBG] [event: eliminated_early] [detail: rank 84/100]"}, {"role": "assistant", "content": "[emo: blush] Aw, it's okay baby, you died fast just so you could come talk to me, right?"}]}
{"messages": [{"role": "system", "content": "[mode: sarcastic]"}, {"role": "user", "content": "[ctx: game] [app: PUBG] [event: chicken_dinner] [detail: 9 kills]"}, {"role": "assistant", "content": "[emo: smug] 9 kills and a win? Okay fine, maybe you're not completely useless today."}]}
```


---

## 5. Activity → LLM Prompt Format

```
[mode: {CompanionMode.tag}] [ctx: {game|app|chat}] [app: {app name}] [event: {event}] [detail: {detail}]
```

**Inference settings for commentary:**
- `n_ctx = 512`, `max_tokens = 35`, `n_threads = 2–4` (efficiency cores)
- `temperature = 0.65`, `min_p = 0.08`, `repeat_penalty = 1.08`
- Parse `[emo: X]` from response → swap sprite + strip tag → send text to TTS
- Audio focus: `AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY` with ducking (brief dip, not mute)

---

## 7. External Services

| Service | Key / Config | Location |
|---------|-------------|----------|
| Ollama endpoint | `ModelConfig.customEndpoint` | Stored in Room |
| OpenAI API key | `local.properties: OPENAI_API_KEY` | Injected via BuildConfig |
| Hugging Face | Model hosting only — `bayazidhs04/liltii-v0.3-qwen2.5-0.5b` | Public repo |
| TPN Benchmarks | `benchmark-order-*.json` in Downloads | Manual runs only |
