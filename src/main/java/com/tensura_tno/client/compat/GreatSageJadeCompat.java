package com.tensura_tno.client.compat;

import com.tensura_tno.compat.greatsage.GreatSageCompat;
import snownee.jade.api.IWailaClientRegistration;

public final class GreatSageJadeCompat {
    private GreatSageJadeCompat() { }

    public static void register(IWailaClientRegistration registration) {
        if (!GreatSageCompat.enabled()) return;

        registration.addBeforeRenderCallback((rootElement, rect, graphics, accessor) ->
                GreatSageFullscreenState.active());
    }
}
