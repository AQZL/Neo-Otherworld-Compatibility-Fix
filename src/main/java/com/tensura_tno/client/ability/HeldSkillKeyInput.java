package com.tensura_tno.client.ability;

import io.github.manasmods.manascore.skill.api.SkillAPI;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

@EventBusSubscriber(modid = "tensura_tno", value = Dist.CLIENT)
public final class HeldSkillKeyInput {
    private static final HeldSkillKeyState<ResourceLocation> KEYS = new HeldSkillKeyState<>();

    private HeldSkillKeyInput() { }

    public static void press(ResourceLocation skillId, int slot, int mode) {
        synchronize();
        HeldSkillKeyState.Activation<ResourceLocation> current =
                new HeldSkillKeyState.Activation<>(skillId, slot, mode);
        HeldSkillKeyState.Activation<ResourceLocation> previous = KEYS.press(skillId, slot, mode);

        if (previous != null && !previous.equals(current)) sendRelease(previous);
    }

    public static void release(int slot) {
        synchronize();
        HeldSkillKeyState.Activation<ResourceLocation> activation = KEYS.release(slot);
        if (activation != null) sendRelease(activation);
    }

    private static void sendRelease(HeldSkillKeyState.Activation<ResourceLocation> activation) {
        SkillAPI.skillReleasePacket(activation.skillId(), activation.slot(), activation.mode());
    }

    private static void synchronize() {
        Minecraft minecraft = Minecraft.getInstance();
        KEYS.synchronize(minecraft.player, minecraft.level, minecraft.getConnection());
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        KEYS.reset();
    }
}
