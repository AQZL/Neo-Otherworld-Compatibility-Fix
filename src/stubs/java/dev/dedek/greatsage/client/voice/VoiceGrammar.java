package dev.dedek.greatsage.client.voice;

import dev.dedek.greatsage.voice.VoiceCommand;

public final class VoiceGrammar {
    public record Match(VoiceCommand command, String argument) { }
}
