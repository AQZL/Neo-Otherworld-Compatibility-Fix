package dev.dedek.greatsage.voice;

public final class VoiceCommand {
    public String id() { throw new AssertionError("Compile-only stub"); }
    public Slot slot() { throw new AssertionError("Compile-only stub"); }
    public static VoiceCommand byId(String id) { throw new AssertionError("Compile-only stub"); }
    public enum Slot { NONE, SKILL, SPECIES, ITEM }
}
