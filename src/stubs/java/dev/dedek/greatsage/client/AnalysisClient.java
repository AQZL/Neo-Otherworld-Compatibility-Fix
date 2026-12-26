package dev.dedek.greatsage.client;

import net.minecraft.resources.ResourceLocation;

public final class AnalysisClient {
    public record Slot(ResourceLocation id, int ticksLeft, int ticksTotal, int share) { }
}
