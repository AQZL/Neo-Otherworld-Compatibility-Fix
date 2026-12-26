package com.tensura_tno.compat;

import java.util.function.Supplier;

public final class KumodesuRacePreviewGuard {
    private static final String PREVIEW_WRAPPER =
            "com.shin.tensura_kumodesu.wrapper.PreviewRacesWrapper";

    private KumodesuRacePreviewGuard() { }

    public static <T> T filter(T candidate, boolean clientSide, boolean clientThread,
                               boolean localPlayer, Supplier<? extends T> actualStorage) {
        if (candidate == null || !PREVIEW_WRAPPER.equals(candidate.getClass().getName())
                || (clientSide && clientThread && localPlayer)) {
            return candidate;
        }
        return actualStorage.get();
    }
}
