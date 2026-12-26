package com.tensura_tno.mixin.client;

import java.util.List;
import java.util.Set;

import com.tensura_tno.client.race.InsectPreview;
import com.tensura_tno.client.race.PlayerFoxSpiritRenderManager;
import com.tensura_tno.client.race.PlayerLizardmanRenderManager;
import com.tensura_tno.client.race.PlayerOrcRenderManager;
import com.tensura_tno.race.RaceModelFamily;
import com.tensura_tno.race.SculkForm;
import com.tensura_tno.race.SlimeRaceHelper;

import io.github.manasmods.manascore.race.api.ManasRace;
import io.github.manasmods.tensura.client.screen.ReincarnationScreen;
import io.github.manasmods.tensura.menu.ReincarnationMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = ReincarnationScreen.class, priority = 900)
public abstract class ReincarnationScreenSlimeBgMixin {
    private static final ResourceLocation SCULK_BACKGROUND = ResourceLocation.fromNamespaceAndPath(
            "tensura_tno", "textures/gui/reincarnation/sculk_worm_gui.png");

    private static final ResourceLocation SLIME_BACKGROUND = ResourceLocation.fromNamespaceAndPath(
            "tensura_tno", "textures/gui/reincarnation/slime_gui.png");

    private static final ResourceLocation TARATECT_BACKGROUND = ResourceLocation.fromNamespaceAndPath(
            "tensura_tno", "textures/gui/reincarnation/taratect_gui.png");

    private static final ResourceLocation LIZARDMAN_BACKGROUND = ResourceLocation.fromNamespaceAndPath(
            "tensura_tno", "textures/gui/reincarnation/lizardman_gui.png");

    private static final ResourceLocation ORC_BACKGROUND = ResourceLocation.fromNamespaceAndPath(
            "tensura_tno", "textures/gui/reincarnation/orc_gui.png");

    private static final ResourceLocation EX_MACHINA_BACKGROUND = ResourceLocation.fromNamespaceAndPath(
            "tensura_tno", "textures/gui/reincarnation/ex_machina_gui.png");

    private static final ResourceLocation FOX_SPIRIT_BACKGROUND = ResourceLocation.fromNamespaceAndPath(
            "tensura_tno", "textures/gui/reincarnation/fox_spirit_gui.png");

    private static final ResourceLocation MERFOLK_BACKGROUND = ResourceLocation.fromNamespaceAndPath(
            "tensura_tno", "textures/gui/reincarnation/merfolk_gui.png");

    private static final ResourceLocation HARPY_BACKGROUND = ResourceLocation.fromNamespaceAndPath(
            "tensura_tno", "textures/gui/reincarnation/harpy_gui.png");

    private static final ResourceLocation ELF_BACKGROUND = ResourceLocation.fromNamespaceAndPath(
            "tensura_tno", "textures/gui/reincarnation/elf_gui.png");

    private static final ResourceLocation BEASTFOLK_BACKGROUND = ResourceLocation.fromNamespaceAndPath(
            "tensura_tno", "textures/gui/reincarnation/beastfolk_gui.png");

    private static final ResourceLocation DIREWOLF_BACKGROUND = ResourceLocation.fromNamespaceAndPath(
            "tensura_tno", "textures/gui/reincarnation/direwolf_gui.png");

    private static final ResourceLocation WIGHT_BACKGROUND = ResourceLocation.fromNamespaceAndPath(
            "tensura_tno", "textures/gui/reincarnation/wight_gui.png");

    private static final ResourceLocation FAIRY_BACKGROUND = ResourceLocation.fromNamespaceAndPath(
            "tensura_tno", "textures/gui/reincarnation/lesser_elemental_gui.png");

    private static final ResourceLocation OGRE_BACKGROUND = ResourceLocation.fromNamespaceAndPath(
            "tensura_tno", "textures/gui/reincarnation/ogre_gui.png");

    private static final ResourceLocation LESSER_DAEMON_BACKGROUND = ResourceLocation.fromNamespaceAndPath(
            "tensura_tno", "textures/gui/reincarnation/lesser_daemon_gui.png");

    private static final ResourceLocation SMALL_LESSER_TARATECT_ID = ResourceLocation.fromNamespaceAndPath(
            "tensura_kumodesu", "small_lesser_taratect");

    private static final Set<ResourceLocation> EX_MACHINA_RACE_IDS = Set.of(
            ResourceLocation.fromNamespaceAndPath("tennogamenolife", "machine"),
            ResourceLocation.fromNamespaceAndPath("tennogamenolife", "befehler"),
            ResourceLocation.fromNamespaceAndPath("tennogamenolife", "kampf"),
            ResourceLocation.fromNamespaceAndPath("tennogamenolife", "zeichen"),
            ResourceLocation.fromNamespaceAndPath("tennogamenolife", "pruefer"),
            ResourceLocation.fromNamespaceAndPath("tennogamenolife", "seher"),
            ResourceLocation.fromNamespaceAndPath("tennogamenolife", "hubie_dora"),
            ResourceLocation.fromNamespaceAndPath("tennogamenolife", "einzeig"),
            ResourceLocation.fromNamespaceAndPath("tennogamenolife", "emir_eins"),
            ResourceLocation.fromNamespaceAndPath("tennogamenolife", "horou"),
            ResourceLocation.fromNamespaceAndPath("tennogamenolife", "puraiya"));

    @Redirect(
        method = {
            "renderBg(Lnet/minecraft/client/gui/GuiGraphics;FII)V",
            "renderButtons"
        },
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;blit(Lnet/minecraft/resources/ResourceLocation;IIIIII)V"
        ),
        require = 0
    )
    private void tensuraTno$swapRaceBackground(GuiGraphics graphics, ResourceLocation texture,
                                                    int x, int y, int u, int v, int w, int h) {
        ResourceLocation selected = tensuraTno$selectBackground(texture);

        if (u == 0 && v == 0 && !selected.equals(texture)) {
            graphics.blit(texture, x + 7, y + 27, 7, 27, 63, 119);
        }
        graphics.blit(selected, x, y, u, v, w, h);
    }

    private ResourceLocation tensuraTno$selectBackground(ResourceLocation fallback) {
        try {
            ReincarnationScreen self = (ReincarnationScreen) (Object) this;
            ReincarnationMenu menu = self.getMenu();
            if (menu == null) return fallback;

            int index = menu.selectedManasRaceIndex.get();
            List<ManasRace> pool = menu.getRacePool();
            if (pool == null || index < 0 || index >= pool.size()) {
                return fallback;
            }

            ManasRace race = pool.get(index);
            if (race == null) return fallback;
            ResourceLocation id = race.getRegistryName();
            if (id == null) return fallback;

            var insect = InsectPreview.selected(id);
            if (insect != null) return insect.portrait;
            if (SculkForm.forRace(id) == SculkForm.SCULK_WORM) return SCULK_BACKGROUND;
            if (SlimeRaceHelper.SLIME_RACE_IDS.contains(id)) {
                return SLIME_BACKGROUND;
            }
            if (PlayerLizardmanRenderManager.LIZARDMAN_RACE_IDS.contains(id)) {
                return LIZARDMAN_BACKGROUND;
            }
            if (PlayerOrcRenderManager.ORC_RACE_IDS.contains(id)) {
                return ORC_BACKGROUND;
            }
            if (SMALL_LESSER_TARATECT_ID.equals(id)) {
                return TARATECT_BACKGROUND;
            }
            if (EX_MACHINA_RACE_IDS.contains(id)) {
                return EX_MACHINA_BACKGROUND;
            }
            if (PlayerFoxSpiritRenderManager.FOX_SPIRIT_RACE_IDS.contains(id)) {
                return FOX_SPIRIT_BACKGROUND;
            }
            if ("tensura".equals(id.getNamespace()) && "lesser_daemon".equals(id.getPath())) {
                return LESSER_DAEMON_BACKGROUND;
            }
            var family = RaceModelFamily.of(id);
            if (family == RaceModelFamily.MERFOLK) return MERFOLK_BACKGROUND;
            if (family == RaceModelFamily.HARPY) return HARPY_BACKGROUND;
            if (family == RaceModelFamily.ELF) return ELF_BACKGROUND;
            if (family == RaceModelFamily.GOBLIN) return OGRE_BACKGROUND;
            if (family == RaceModelFamily.FAIRY) return FAIRY_BACKGROUND;
            if (family == RaceModelFamily.BEASTFOLK) return BEASTFOLK_BACKGROUND;
            if (family == RaceModelFamily.DIREWOLF) return DIREWOLF_BACKGROUND;
            if (family == RaceModelFamily.WIGHT) return WIGHT_BACKGROUND;
            return fallback;
        } catch (Throwable t) {
            return fallback;
        }
    }
}
