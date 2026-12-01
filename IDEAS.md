# Ideas (not in the current phase)

Parking lot for anything outside the current phase. One line each; move into the spec when a phase picks it up.

- Wake word.
- Multiple voices.
- Calendar and email tools.
- Mobile client.
- Speech-to-speech model experiment for comparison with the cascaded pipeline.
- IoT control as tools (after Phase 5): Home Assistant local REST/WebSocket adapter in `tools.provider.homeassistant`; per-device risk levels (low: act and say it; high, e.g. locks/garage/oven: spoken confirmation); allow-list of entities; token in `.env`.
- Proactive speech from device events ("the garage door is open"): needs an unsolicited-speech state in the session machine.
- ESP32 voice satellites per room as `/ws/voice` clients (16 kHz PCM frames already fit); needs the wake word.
- Self-hosted stack (Mac mini 24–32 GB+, or a GPU VPS): one `ai.provider.openaicompat` adapter covers Ollama, llama.cpp, MLX and vLLM. Candidates to test with our own tool schemas: Qwen3.5-9B, gpt-oss-20b, Gemma 4 (E4B minimum, 27B), Qwen3.6-35B-A3B. Local STT (whisper.cpp) and TTS (Piper/Kokoro) would remove the cloud TTS quota. Hybrid routing: local for the fast path, cloud for hard questions.
- Terminal TUI, like Claude Code, Codex or Hermes. Build it as a separate client in a language that has a strong TUI ecosystem, talking to `/ws/voice` as the browser does, so states, transcripts, VAD and barge-in come for free. The owner prefers this to Lanterna or JLine, whose results look worse. Today's `./chat` wires `AiEngine` directly and skips the session.
  - Candidates: Bubble Tea (Go, with malgo for audio) or ratatui (Rust, with cpal for audio). Ink (TypeScript), which Claude Code uses, makes native microphone capture hard.
  - It would live in its own folder, e.g. `clients/tui/`, with its own build and its own CI job.
