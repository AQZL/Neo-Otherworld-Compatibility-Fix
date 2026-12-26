package com.tensura_tno.client.localization;

import com.tensura_tno.compat.tensurabarriers.BarriersLocalization;
import net.minecraft.network.chat.MutableComponent;

public final class BarriersClientLocalization {
    private BarriersClientLocalization() {}

    public static String localize(String text) {
        MutableComponent component = BarriersLocalization.createComponent(text);
        return component == null ? text : component.getString();
    }
}
