package com.github.wednesday.session;

import com.github.wednesday.common.AudioChunk;
import com.github.wednesday.common.AudioFormats;

/**
 * Decides, one input frame at a time, whether the user is talking. Energy based: a frame is loud
 * when its RMS level reaches the threshold. Speech starts after an onset run of loud frames, keeps
 * going while frames stay above a lower threshold (hysteresis, so soft syllables do not end it),
 * and ends after a run of quiet frames as long as the silence window.
 *
 * <p>Time is counted from frame sizes, not a clock, so results do not depend on how fast frames
 * arrive. Not thread-safe: the session thread owns it. See ADR 0005.
 */
public final class VoiceActivityDetector {

    /** What one frame means for the utterance. */
    public enum Activity {
        /** No speech in progress. */
        SILENCE,
        /** This frame completed the onset run: the user started talking. */
        SPEECH_STARTED,
        /** Speech in progress (including short pauses inside it). */
        SPEECH,
        /** The silence window has passed: the utterance is over. */
        SPEECH_ENDED
    }

    /**
     * @param thresholdDbfs level a frame must reach to count as loud
     * @param onsetMillis   loud audio needed before speech counts as started
     * @param silenceMillis quiet audio that ends an utterance (end-of-utterance delay)
     * @param preRollMillis audio kept before the start so the first syllable reaches the STT
     * @param hysteresisDb  how far below the threshold speech may drop once started
     */
    public record Settings(double thresholdDbfs, int onsetMillis, int silenceMillis, int preRollMillis,
                           double hysteresisDb) {
        public static final Settings DEFAULT = new Settings(-45, 60, 600, 300, 6);

        public Settings {
            if (onsetMillis <= 0 || silenceMillis <= 0) {
                throw new IllegalArgumentException("onset and silence must be positive");
            }
            if (preRollMillis < onsetMillis) {
                throw new IllegalArgumentException("pre-roll must cover the onset");
            }
            if (hysteresisDb < 0) {
                throw new IllegalArgumentException("hysteresis must not be negative");
            }
        }
    }

    private static final double FLOOR_DBFS = -120;
    private static final double BYTES_PER_MILLI = AudioFormats.INPUT.bytesPerSecond() / 1000.0;

    private final Settings settings;
    private boolean speaking;
    private double loudMillis;
    private double quietMillis;

    public VoiceActivityDetector(Settings settings) {
        this.settings = java.util.Objects.requireNonNull(settings);
    }

    public Settings settings() {
        return settings;
    }

    public Activity accept(AudioChunk frame) {
        double millis = frame.size() / BYTES_PER_MILLI;
        double level = levelDbfs(frame);
        if (!speaking) {
            if (level >= settings.thresholdDbfs()) {
                loudMillis += millis;
                if (loudMillis >= settings.onsetMillis()) {
                    speaking = true;
                    quietMillis = 0;
                    return Activity.SPEECH_STARTED;
                }
            } else {
                loudMillis = 0;
            }
            return Activity.SILENCE;
        }
        if (level >= settings.thresholdDbfs() - settings.hysteresisDb()) {
            quietMillis = 0;
            return Activity.SPEECH;
        }
        quietMillis += millis;
        if (quietMillis >= settings.silenceMillis()) {
            reset();
            return Activity.SPEECH_ENDED;
        }
        return Activity.SPEECH;
    }

    /** True while speech is in progress but the latest frames were quiet (a pause or the end). */
    public boolean pausing() {
        return speaking && quietMillis > 0;
    }

    /** Forgets any utterance in progress. */
    public void reset() {
        speaking = false;
        loudMillis = 0;
        quietMillis = 0;
    }

    /** RMS level of 16-bit little-endian PCM, in dBFS (0 is full scale). */
    static double levelDbfs(AudioChunk frame) {
        byte[] pcm = frame.bytes();
        int samples = pcm.length / 2;
        if (samples == 0) {
            return FLOOR_DBFS;
        }
        double sum = 0;
        for (int i = 0; i < samples; i++) {
            int v = (short) ((pcm[2 * i] & 0xff) | (pcm[2 * i + 1] << 8));
            sum += (double) v * v;
        }
        double rms = Math.sqrt(sum / samples);
        return rms == 0 ? FLOOR_DBFS : Math.max(FLOOR_DBFS, 20 * Math.log10(rms / 32768.0));
    }
}
