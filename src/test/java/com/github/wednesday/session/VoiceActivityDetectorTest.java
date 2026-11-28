package com.github.wednesday.session;

import com.github.wednesday.common.AudioChunk;
import com.github.wednesday.session.VoiceActivityDetector.Activity;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static com.github.wednesday.session.VoiceActivityDetector.Activity.*;
import static org.junit.jupiter.api.Assertions.*;

class VoiceActivityDetectorTest {

    /** 20 ms of a 440 Hz tone; amplitude 3000 is about -24 dBFS RMS. */
    static AudioChunk tone(int amplitude) {
        byte[] pcm = new byte[640];
        for (int i = 0; i < 320; i++) {
            short v = (short) Math.round(amplitude * Math.sin(2 * Math.PI * 440 * i / 16_000.0));
            pcm[2 * i] = (byte) v;
            pcm[2 * i + 1] = (byte) (v >> 8);
        }
        return AudioChunk.of(pcm);
    }

    static AudioChunk loud() {
        return tone(3000);
    }

    static AudioChunk quiet() {
        return AudioChunk.of(new byte[640]);
    }

    private static List<Activity> feed(VoiceActivityDetector vad, AudioChunk frame, int count) {
        List<Activity> out = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            out.add(vad.accept(frame));
        }
        return out;
    }

    private final VoiceActivityDetector vad = new VoiceActivityDetector(VoiceActivityDetector.Settings.DEFAULT);

    @Test
    void silenceStaysSilent() {
        assertTrue(feed(vad, quiet(), 100).stream().allMatch(a -> a == SILENCE));
    }

    @Test
    void speechStartsAfterTheOnsetRun() {
        // Default onset is 60 ms: the third loud 20 ms frame starts speech.
        assertEquals(List.of(SILENCE, SILENCE, SPEECH_STARTED, SPEECH, SPEECH), feed(vad, loud(), 5));
    }

    @Test
    void aBlipShorterThanTheOnsetIsNotSpeech() {
        feed(vad, loud(), 2);
        assertTrue(feed(vad, quiet(), 10).stream().allMatch(a -> a == SILENCE));
        assertEquals(List.of(SILENCE, SILENCE, SPEECH_STARTED), feed(vad, loud(), 3), "onset run starts again");
    }

    @Test
    void utteranceEndsAfterTheSilenceWindow() {
        feed(vad, loud(), 10);
        List<Activity> after = feed(vad, quiet(), 30);
        // Default silence is 600 ms = 30 frames: frames 1..29 still count as speech, the 30th ends it.
        assertTrue(after.subList(0, 29).stream().allMatch(a -> a == SPEECH), after.toString());
        assertEquals(SPEECH_ENDED, after.get(29));
        assertEquals(SILENCE, vad.accept(quiet()), "back to waiting");
    }

    @Test
    void aPauseInsideAPhraseDoesNotEndIt() {
        feed(vad, loud(), 10);
        feed(vad, quiet(), 12); // 240 ms, like the comma in the Spanish fixture
        feed(vad, loud(), 5);
        List<Activity> after = feed(vad, quiet(), 29);
        assertTrue(after.stream().allMatch(a -> a == SPEECH), "silence window restarted after the pause");
    }

    @Test
    void hysteresisKeepsSofterSpeechGoingOnceStarted() {
        // amplitude 220 is about -47 dBFS: below the -45 start threshold, above the -51 keep threshold.
        AudioChunk soft = tone(220);
        assertTrue(feed(vad, soft, 10).stream().allMatch(a -> a == SILENCE), "too soft to start");
        feed(vad, loud(), 3);
        assertTrue(feed(vad, soft, 40).stream().allMatch(a -> a == SPEECH), "soft enough to continue");
    }

    @Test
    void settingsAreConfigurable() {
        var custom = new VoiceActivityDetector(new VoiceActivityDetector.Settings(-45, 20, 100, 300, 6));
        assertEquals(SPEECH_STARTED, custom.accept(loud()));
        assertEquals(List.of(SPEECH, SPEECH, SPEECH, SPEECH, SPEECH_ENDED), feed(custom, quiet(), 5));
    }

    @Test
    void resetForgetsAnUtteranceInProgress() {
        feed(vad, loud(), 5);
        vad.reset();
        assertEquals(SILENCE, vad.accept(quiet()));
        assertEquals(List.of(SILENCE, SILENCE, SPEECH_STARTED), feed(vad, loud(), 3));
    }

    @Test
    void levelOfDigitalSilenceIsVeryLow() {
        assertTrue(VoiceActivityDetector.levelDbfs(quiet()) < -90);
        assertEquals(-23.5, VoiceActivityDetector.levelDbfs(loud()), 0.5);
    }

    @Test
    void rejectsSettingsThatCannotWork() {
        assertThrows(IllegalArgumentException.class, () -> new VoiceActivityDetector.Settings(-45, 0, 600, 300, 6));
        assertThrows(IllegalArgumentException.class, () -> new VoiceActivityDetector.Settings(-45, 60, 0, 300, 6));
        assertThrows(IllegalArgumentException.class, () -> new VoiceActivityDetector.Settings(-45, 60, 600, 40, 6),
                "pre-roll must cover the onset");
        assertThrows(IllegalArgumentException.class, () -> new VoiceActivityDetector.Settings(-45, 60, 600, 300, -1));
    }
}
