package dev.dedek.greatsage.client.voice;

import java.util.List;

public enum VoiceLanguage {
    ENGLISH("", "", "", "", 0L, List.of()),
    FRENCH("", "", "", "", 0L, List.of()),
    SPANISH("", "", "", "", 0L, List.of()),
    PORTUGUESE("", "", "", "", 0L, List.of()),
    TURKISH("", "", "", "", 0L, List.of()),
    VIETNAMESE("", "", "", "", 0L, List.of()),
    KOREAN("", "", "", "", 0L, List.of());

    private VoiceLanguage(String code, String label, String folder, String url,
                          long size, List<String> wakeWords) { }

    public String code() { throw new AssertionError("Compile-only stub"); }
    public String label() { throw new AssertionError("Compile-only stub"); }
    public String folder() { throw new AssertionError("Compile-only stub"); }
    public String url() { throw new AssertionError("Compile-only stub"); }
    public long size() { throw new AssertionError("Compile-only stub"); }
    public List<String> wakeWords() { throw new AssertionError("Compile-only stub"); }
    public static VoiceLanguage current() { throw new AssertionError("Compile-only stub"); }
    public static boolean chosen() { throw new AssertionError("Compile-only stub"); }
    public static boolean known(String code) { throw new AssertionError("Compile-only stub"); }
    public static VoiceLanguage byCode(String code) { throw new AssertionError("Compile-only stub"); }
    public static VoiceLanguage suggested() { throw new AssertionError("Compile-only stub"); }
    public static void choose(VoiceLanguage language) { throw new AssertionError("Compile-only stub"); }
}
