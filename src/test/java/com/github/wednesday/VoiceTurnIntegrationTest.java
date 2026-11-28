package com.github.wednesday;

import com.fasterxml.jackson.databind.JsonNode;
import com.github.wednesday.testing.MicrophoneSimulator;
import com.github.wednesday.testing.VoiceClient;
import io.quarkus.test.common.http.TestHTTPResource;
import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.net.URI;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * P3-R8: a recorded utterance streamed through the voice WebSocket like a microphone would,
 * with fake providers, comes back as a spoken reply.
 */
@QuarkusTest
class VoiceTurnIntegrationTest {

    @TestHTTPResource("/ws/voice")
    URI uri;

    @ParameterizedTest
    @ValueSource(strings = {MicrophoneSimulator.SPANISH, MicrophoneSimulator.ENGLISH})
    void fixtureUtteranceGetsASpokenReply(String fixture) throws Exception {
        var client = VoiceClient.connect(uri);
        client.next("ready");
        client.nextState("idle");

        client.send("{\"type\":\"start\"}");
        client.nextState("listening");
        MicrophoneSimulator.stream(fixture, chunk -> client.sendAudio(chunk.bytes()), 4.0);
        client.send("{\"type\":\"stop\"}");

        client.nextState("thinking");
        client.nextState("speaking");
        JsonNode done = client.next("turn_done");
        client.nextState("idle");

        List<String> types = client.seen().stream().map(n -> n.path("type").asText()).toList();
        assertFalse(types.contains("error"), "every fixture frame passes the Gateway's format check: " + client.seen());
        assertTrue(client.seen().stream().anyMatch(n -> n.path("type").asText().equals("transcript")
                && n.path("final").asBoolean()), "a final transcript was sent");
        assertTrue(client.audioBytes() > 0, "a response audio stream arrived");
        assertEquals(0, client.audioBytes() % 2, "whole 16-bit samples");
        assertTrue(done.path("voice").asBoolean());
        assertTrue(done.path("firstAudioMs").asLong() >= 0, "first audio measured from end of speech");
        client.close();
    }

    /** P4-R1: no start/stop; the server hears the speech begin and end on its own. */
    @ParameterizedTest
    @ValueSource(strings = {MicrophoneSimulator.SPANISH, MicrophoneSimulator.ENGLISH})
    void handsFreeUtteranceEndsOnSilenceAndGetsASpokenReply(String fixture) throws Exception {
        var client = VoiceClient.connect(uri);
        client.next("ready");
        client.nextState("idle");

        byte[] silence = new byte[640];
        for (int i = 0; i < 10; i++) {
            client.sendAudio(silence);
        }
        MicrophoneSimulator.stream(fixture, chunk -> client.sendAudio(chunk.bytes()), 4.0);
        for (int i = 0; i < 50; i++) { // one second of room silence after the phrase
            client.sendAudio(silence);
        }

        client.nextState("listening");
        client.nextState("thinking");
        client.nextState("speaking");
        JsonNode done = client.next("turn_done");
        client.nextState("idle");

        List<String> types = client.seen().stream().map(n -> n.path("type").asText()).toList();
        assertFalse(types.contains("error"), client.seen().toString());
        assertEquals(1, types.stream().filter("turn_done"::equals).count(), "one utterance, one turn");
        assertTrue(client.audioBytes() > 0, "a response audio stream arrived");
        assertTrue(done.path("voice").asBoolean());
        client.close();
    }
}
