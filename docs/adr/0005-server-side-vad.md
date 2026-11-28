# 0005. Voice activity detection on the server, behind our own class

**Status:** accepted (2026-11-28, owner chose it before P4-R1)

## Context
Phase 4 needs three decisions that all depend on knowing when the user is talking:
- when an utterance ends (P4-R1);
- when the user talks over Wednesday (P4-R2);
- which noises are too short to count (P4-R5).

Phase 3 was push-to-talk, so the button was the only signal.

## Options
1. **Our own energy VAD on the server.** It runs on the 20 ms PCM frames that already reach `VoiceSession`.
   - Deterministic: it counts frames and uses no clock, so it can be tested with WAV fixtures and synthetic frames.
   - Independent of the STT provider, and it would work for future clients such as ESP32 satellites.
   - Costs: the energy threshold has to be tuned, and the client must stream audio continuously.
2. **Gemini Live automatic activity detection.** Less code. But turn-taking would be tied to one provider, the STT stream would stay open (and billed) for the whole session, and the fake would have to imitate Gemini's VAD.
3. **VAD in the browser's AudioWorklet.** Barely changes the server. But the logic could not be tested in Java, and every new client would have to reimplement it.

## Decision
Option 1.

**Detector.** `session.VoiceActivityDetector` is a pure, frame-driven detector:
- RMS level in dBFS;
- an onset run of loud frames before speech counts as started;
- a lower threshold (hysteresis) once speech has started;
- a silence run that ends the utterance.

**Session in IDLE.** The session keeps a short pre-roll of recent frames. When speech starts, it opens the STT and sends the pre-roll first, so the first syllable is not lost.

**End of turn.** Silence for the configured window calls `endOfAudio`. The turn then waits for the final transcript, so the rule is "silence threshold plus final transcript". `SPEECH_END` is stamped at the arrival of the last voiced frame, not at detection, so latency numbers include the silence wait.

**Push-to-talk still works.** A turn started with `start` is ended only by `stop`. The client decides the mode, and hands-free is the default.

**Defaults:**

| Setting | Default |
|---|---|
| Threshold | −45 dBFS |
| Onset | 60 ms |
| Silence | 600 ms |
| Pre-roll | 300 ms |
| Hysteresis | 6 dB |

The fixtures have speech between −10 and −40 dBFS, and pauses inside a phrase of up to 240 ms. The 600 ms silence is a deliberate trade-off (see `docs/notes/turn-taking-timing.md`): it adds itself to every reply's latency. An adaptive threshold is a candidate for Phase 7.
