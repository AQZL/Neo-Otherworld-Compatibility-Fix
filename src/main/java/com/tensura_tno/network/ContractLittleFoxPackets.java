package com.tensura_tno.network;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import com.tensura_tno.TensuraTNOMod;
import com.tensura_tno.compat.BetterSubsFoxCompat;
import com.tensura_tno.race.fox_spirit.FoxSpiritPlayerFormHelper;
import com.tensura_tno.race.fox_spirit.FoxSpiritSummonBonus;
import com.tensura_tno.entity.spirit.FoxSpiritEntity;
import com.tensura_tno.registry.TensuraTNOEntities;
import com.tensura_tno.registry.TensuraTNOSkills;

import dev.architectury.networking.NetworkManager;
import io.github.manasmods.manascore.race.api.RaceAPI;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.manascore.skill.api.Skills;
import io.github.manasmods.tensura.storage.TensuraStorages;
import io.github.manasmods.tensura.storage.ep.IExistence;
import io.github.manasmods.tensura.util.EnergyHelper;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class ContractLittleFoxPackets {
    public static final String DEPLOYED = "tensura_tno:fox_deployed";
    private static final String TAG_ROOT = "tensura_tno_fox_spirit";
    private static final String TAG_FOX_UUID = "FoxUUID";
    private static final String TAG_RECALLED_STATS = "RecalledStats";

    private static final String TAG_SUMMON_COOLDOWN_UNTIL_TICK = "SummonCooldownUntilTick";

    private static final int SUMMON_COOLDOWN_AFTER_DEATH_TICKS = 60 * 20;

    private static final String K_HP = "HP";
    private static final String K_MAX_HP = "MaxHP";
    private static final String K_RECALLED_TIME = "RecalledTime";
    private static final String K_AURA = "Aura";
    private static final String K_MAX_AURA = "MaxAura";
    private static final String K_MAGIC = "Magic";
    private static final String K_MAX_MAGIC = "MaxMagic";
    private static final String K_SHP = "SHP";
    private static final String K_MAX_SHP = "MaxSHP";
    private static final String K_ATK = "Atk";

    private static final String TAG_TNO_LEARNED_SKILLS = "TnoLearnedSkills";

    public record OpenPanelPayload(
            int state,
            float foxHp, float foxMaxHp,
            float foxAura, float foxMaxAura,
            float foxMagic, float foxMaxMagic,

            float playerHp, float playerMaxHp,
            float playerAura, float playerMaxAura,
            float playerMagic, float playerMaxMagic,

            UUID foxUuid,

            int summonCooldownSeconds
    ) implements CustomPacketPayload {
        public static final Type<OpenPanelPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(TensuraTNOMod.MOD_ID, "fox_open_panel"));
        public static final StreamCodec<RegistryFriendlyByteBuf, OpenPanelPayload> STREAM_CODEC =
                StreamCodec.of(
                        (buf, p) -> {
                            buf.writeVarInt(p.state);
                            buf.writeFloat(p.foxHp);     buf.writeFloat(p.foxMaxHp);
                            buf.writeFloat(p.foxAura);   buf.writeFloat(p.foxMaxAura);
                            buf.writeFloat(p.foxMagic);  buf.writeFloat(p.foxMaxMagic);
                            buf.writeFloat(p.playerHp);  buf.writeFloat(p.playerMaxHp);
                            buf.writeFloat(p.playerAura);buf.writeFloat(p.playerMaxAura);
                            buf.writeFloat(p.playerMagic);buf.writeFloat(p.playerMaxMagic);
                            UUIDUtil.STREAM_CODEC.encode(buf, p.foxUuid == null ? new UUID(0,0) : p.foxUuid);
                            buf.writeVarInt(p.summonCooldownSeconds);
                        },
                        buf -> new OpenPanelPayload(
                                buf.readVarInt(),
                                buf.readFloat(), buf.readFloat(),
                                buf.readFloat(), buf.readFloat(),
                                buf.readFloat(), buf.readFloat(),
                                buf.readFloat(), buf.readFloat(),
                                buf.readFloat(), buf.readFloat(),
                                buf.readFloat(), buf.readFloat(),
                                UUIDUtil.STREAM_CODEC.decode(buf),
                                buf.readVarInt()
                        ));

        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record ActionPayload(int action) implements CustomPacketPayload {
        public static final int SUMMON = 0;
        public static final int RECALL = 1;
        public static final Type<ActionPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(TensuraTNOMod.MOD_ID, "fox_action"));
        public static final StreamCodec<RegistryFriendlyByteBuf, ActionPayload> STREAM_CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.VAR_INT, ActionPayload::action,
                        ActionPayload::new);

        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public static void registerC2S() {
        NetworkManager.registerReceiver(NetworkManager.Side.C2S,
                ActionPayload.TYPE, ActionPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.queue(() -> handleAction(payload, ctx)));
    }

    public static void registerS2C() {
        NetworkManager.registerReceiver(NetworkManager.Side.S2C,
                OpenPanelPayload.TYPE, OpenPanelPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.queue(() -> openClientScreen(payload)));
    }

    private static void openClientScreen(OpenPanelPayload payload) {
        try {
            Class<?> minecraftClass = Class.forName("net.minecraft.client.Minecraft");
            Object minecraft = minecraftClass.getMethod("getInstance").invoke(null);
            Class<?> screenCls = Class.forName("com.tensura_tno.client.screen.ContractLittleFoxScreen");

            Object currentScreen = minecraftClass.getField("screen").get(minecraft);
            if (screenCls.isInstance(currentScreen)) {
                screenCls.getMethod("updatePayload", OpenPanelPayload.class)
                        .invoke(currentScreen, payload);
                return;
            }

            Object screen = screenCls
                    .getConstructor(OpenPanelPayload.class)
                    .newInstance(payload);
            minecraftClass.getMethod("setScreen",
                    Class.forName("net.minecraft.client.gui.screens.Screen"))
                    .invoke(minecraft, screen);
        } catch (Exception ignored) {}
    }

    public static void openPanel(ServerPlayer player) {
        OpenPanelPayload payload = buildPanelPayload(player);
        NetworkManager.sendToPlayer(player, payload);
    }

    private static void handleAction(ActionPayload payload, NetworkManager.PacketContext ctx) {
        if (!(ctx.getPlayer() instanceof ServerPlayer player)) return;

        Skills skills = SkillAPI.getSkillsFrom(player);
        Optional<ManasSkillInstance> opt = skills.getSkill(TensuraTNOSkills.CONTRACT_LITTLE_FOX.get());
        if (opt.isEmpty()) return;

        switch (payload.action) {
            case ActionPayload.SUMMON -> doSummon(player);
            case ActionPayload.RECALL -> doRecall(player);
            default -> {  }
        }

        openPanel(player);
    }

    public static void onSkillPressed(ServerPlayer player) {
        if (FoxSpiritPlayerFormHelper.shouldUseFoxForm(player) && !player.isShiftKeyDown()
                && findActiveFox(player) == null && computeSummonCooldownSecondsRemaining(player, getRoot(player)) == 0) {
            doSummon(player);
            return;
        }
        openPanel(player);
    }

    private static void doSummon(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level)) return;

        FoxSpiritEntity existing = findActiveFox(player);
        if (existing != null && existing.isAlive()) {
            player.displayClientMessage(
                    Component.translatable("tensura_tno.contract_little_fox.already_summoned"), true);
            return;
        }

        long nowTick = player.level().getGameTime();
        CompoundTag rootForCd = getRoot(player);
        if (rootForCd.contains(TAG_SUMMON_COOLDOWN_UNTIL_TICK, Tag.TAG_LONG)) {
            long until = rootForCd.getLong(TAG_SUMMON_COOLDOWN_UNTIL_TICK);
            if (nowTick < until) {
                return;
            }
            rootForCd.remove(TAG_SUMMON_COOLDOWN_UNTIL_TICK);
            saveRoot(player, rootForCd);
        }

        FoxSpiritEntity fox = TensuraTNOEntities.FOX_SPIRIT.get().create(level);
        if (fox == null) return;

        placeCompanion(player, fox);
        if (!level.noCollision(fox)) return;
        fox.setSummonerUUID(player.getUUID());

        addTrustedFallback(fox, player.getUUID());

        if (!level.addFreshEntity(fox)) return;
        fox.announceLeap();

        CompoundTag root = getRoot(player);
        if (root.contains(TAG_RECALLED_STATS)) {
            applyRecalledStats(fox, root.getCompound(TAG_RECALLED_STATS));
            root.remove(TAG_RECALLED_STATS);
        } else {
            FoxSpiritEntity.applyHalfStatsFrom(fox, player);
        }

        root.putUUID(TAG_FOX_UUID, fox.getUUID());
        root.remove(TAG_SUMMON_COOLDOWN_UNTIL_TICK);
        saveRoot(player, root);

        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5F, 1.6F);
    }

    private static void placeCompanion(ServerPlayer player, FoxSpiritEntity fox) {
        float yaw = player.getYRot();
        Vec3 forward = Vec3.directionFromRotation(0, yaw);
        if (FoxSpiritPlayerFormHelper.shouldUseFoxForm(player)) {
            float scale = player.getScale();
            float turn = Mth.clamp(Mth.wrapDegrees(yaw - player.yBodyRot) * 0.65F, -36, 36);
            Vec3 head = Vec3.directionFromRotation(0, player.yBodyRot).scale(6.85 / 16);
            Vec3 offset = new Vec3(0, 6.84 / 16, 6.42 / 16)
                    .xRot(-Mth.clamp(player.getXRot() * 0.45F, -22, 18) * Mth.DEG_TO_RAD)
                    .yRot(-(player.yBodyRot + turn) * Mth.DEG_TO_RAD);
            Vec3 origin = player.position().add(head.add(offset).add(0, 10.0 / 16, 0).scale(scale));
            fox.moveTo(origin, yaw, 0);
            var clearance = fox.getBoundingBox().expandTowards(player.position().subtract(origin).multiply(1, 0, 1));
            if (player.level().noCollision(fox, fox.getBoundingBox().expandTowards(0, 0.12, 0))
                    && player.level().noBlockCollision(fox, clearance)) {
                fox.setYHeadRot(yaw);
                fox.setYBodyRot(yaw);
                fox.launchFromHead(forward);
                return;
            }
        }

        for (int angle : new int[]{0, 90, -90, 180}) {
            Vec3 dir = forward.yRot(angle * Mth.DEG_TO_RAD);
            fox.moveTo(player.position().add(dir), yaw, 0);
            if (player.level().noCollision(fox, fox.getBoundingBox().expandTowards(dir.reverse()))) return;
        }
        fox.moveTo(player.position(), yaw, 0);
    }

    private static void addTrustedFallback(FoxSpiritEntity fox, UUID summonerId) {
        try {
            java.lang.reflect.Method m = fox.getClass()
                    .getSuperclass()
                    .getDeclaredMethod("addTrustedUUID", UUID.class);
            m.setAccessible(true);
            m.invoke(fox, summonerId);
        } catch (Exception ignored) {
        }
    }

    private static void doRecall(ServerPlayer player) {
        FoxSpiritEntity fox = findActiveFox(player);
        if (fox == null || !fox.isAlive()) {
            player.displayClientMessage(
                    Component.translatable("tensura_tno.contract_little_fox.no_summoned"), true);
            return;
        }

        CompoundTag stats = snapshotStats(fox);
        CompoundTag root = getRoot(player);
        root.put(TAG_RECALLED_STATS, stats);
        root.remove(TAG_FOX_UUID);
        saveRoot(player, root);

        fox.discard();

        ServerLevel level = (ServerLevel) player.level();
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.6F, 1.4F);
    }

    private static CompoundTag snapshotStats(FoxSpiritEntity fox) {
        IExistence existence = TensuraStorages.getExistenceFrom(fox);
        CompoundTag t = new CompoundTag();
        t.putFloat(K_HP, fox.getHealth());
        t.putLong(K_RECALLED_TIME, fox.level().getGameTime());

        var maxHpAttr = fox.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
        t.putFloat(K_MAX_HP, maxHpAttr != null ? (float) maxHpAttr.getBaseValue() : fox.getMaxHealth());
        t.putDouble(K_AURA, existence.getAura());
        t.putDouble(K_MAX_AURA, EnergyHelper.getBaseMaxAura(fox));
        t.putDouble(K_MAGIC, existence.getMagicule());
        t.putDouble(K_MAX_MAGIC, EnergyHelper.getBaseMaxMagicule(fox));
        t.putDouble(K_SHP, existence.getSpiritualHealth());
        var maxShpAttr = fox.getAttribute(
                io.github.manasmods.tensura.registry.attribute.TensuraAttributes.MAX_SPIRITUAL_HEALTH);
        t.putDouble(K_MAX_SHP, maxShpAttr != null ? maxShpAttr.getBaseValue() : 0.0);
        var atkAttr = fox.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
        t.putDouble(K_ATK, atkAttr != null ? atkAttr.getBaseValue() : 0.0);

        CompoundTag skillsNbt = new CompoundTag();
        SkillAPI.getSkillsFrom(fox).save(skillsNbt);
        t.put(TAG_TNO_LEARNED_SKILLS, skillsNbt);
        BetterSubsFoxCompat.saveExpandedSkillStorage(fox, t);
        return t;
    }

    private static void applyRecalledStats(FoxSpiritEntity fox, CompoundTag t) {
        EnergyHelper.setMaxAura(fox, t.getDouble(K_MAX_AURA));
        EnergyHelper.setMaxMagicule(fox, t.getDouble(K_MAX_MAGIC));
        var maxHp = fox.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
        if (maxHp != null) maxHp.setBaseValue(Math.max(1.0, t.getDouble(K_MAX_HP)));
        var maxShp = fox.getAttribute(
                io.github.manasmods.tensura.registry.attribute.TensuraAttributes.MAX_SPIRITUAL_HEALTH);
        if (maxShp != null) maxShp.setBaseValue(t.getDouble(K_MAX_SHP));
        var atk = fox.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
        if (atk != null) atk.setBaseValue(t.getDouble(K_ATK));

        IExistence existence = TensuraStorages.getExistenceFrom(fox);
        double savedAura = t.getDouble(K_AURA);
        double maxAuraVal = t.getDouble(K_MAX_AURA);
        double savedMagic = t.getDouble(K_MAGIC);
        double maxMagicVal = t.getDouble(K_MAX_MAGIC);
        existence.setSpiritualHealth(t.getDouble(K_SHP));

        float savedHp = Math.max(1.0F, t.getFloat(K_HP));
        float maxHpVal = fox.getMaxHealth();
        if (t.contains(K_RECALLED_TIME)) {
            long recalledTime = t.getLong(K_RECALLED_TIME);
            long now = fox.level().getGameTime();
            long elapsed = Math.max(0, now - recalledTime);
            float secondsElapsed = elapsed / 20.0F;
            float regenRate = 0.02F * secondsElapsed;
            savedHp = Math.min(maxHpVal, savedHp + maxHpVal * regenRate);
            savedAura = Math.min(maxAuraVal, savedAura + maxAuraVal * regenRate);
            savedMagic = Math.min(maxMagicVal, savedMagic + maxMagicVal * regenRate);
        }
        fox.setHealth(savedHp);
        existence.setAura(savedAura);
        existence.setMagicule(savedMagic);
        existence.markDirty();

        if (t.contains(TAG_TNO_LEARNED_SKILLS, Tag.TAG_COMPOUND)) {
            CompoundTag skillData = t.getCompound(TAG_TNO_LEARNED_SKILLS).copy();
            skillData.putBoolean("resetExistingData", true);
            SkillAPI.getSkillsFrom(fox).load(skillData);
        }
        BetterSubsFoxCompat.loadExpandedSkillStorage(fox, t);
    }

    public static void onPlayerDeath(ServerPlayer player) {
        FoxSpiritEntity fox = findActiveFox(player);
        if (fox != null) fox.discard();
        clearAllState(player);
    }

    public static void onSkillReset(ServerPlayer player) {
        FoxSpiritEntity fox = findActiveFox(player);
        if (fox != null) fox.discard();
        clearAllState(player);
    }

    public static void onFoxSpiritDeath(FoxSpiritEntity fox) {
        UUID summonerId = fox.getSummonerUUID().orElse(null);
        if (summonerId == null) return;
        if (!(fox.level() instanceof ServerLevel level)) return;
        ServerPlayer owner = level.getServer().getPlayerList().getPlayer(summonerId);
        if (owner == null) return;
        CompoundTag root = getRoot(owner);
        if (!root.hasUUID(TAG_FOX_UUID) || !fox.getUUID().equals(root.getUUID(TAG_FOX_UUID))) return;
        clearSummonProgress(owner);
        applyDeathSummonCooldown(owner);
    }

    private static void clearAllState(ServerPlayer player) {
        CompoundTag root = getRoot(player);
        root.remove(TAG_FOX_UUID);
        root.remove(TAG_RECALLED_STATS);
        root.remove(TAG_SUMMON_COOLDOWN_UNTIL_TICK);
        saveRoot(player, root);
    }

    private static void clearSummonProgress(ServerPlayer player) {
        CompoundTag root = getRoot(player);
        root.remove(TAG_FOX_UUID);
        root.remove(TAG_RECALLED_STATS);
        saveRoot(player, root);
    }

    private static void applyDeathSummonCooldown(ServerPlayer player) {
        CompoundTag root = getRoot(player);
        long until = player.level().getGameTime() + (long) SUMMON_COOLDOWN_AFTER_DEATH_TICKS;
        root.putLong(TAG_SUMMON_COOLDOWN_UNTIL_TICK, until);
        saveRoot(player, root);
    }

    public static @Nullable FoxSpiritEntity findActiveFox(ServerPlayer player) {
        CompoundTag root = getRoot(player);
        if (!root.hasUUID(TAG_FOX_UUID)) return null;
        UUID foxId = root.getUUID(TAG_FOX_UUID);
        for (ServerLevel level : player.server.getAllLevels()) {
            Entity e = level.getEntity(foxId);
            if (e instanceof FoxSpiritEntity fox && fox.isAlive()) {
                UUID expected = fox.getSummonerUUID().orElse(null);
                if (Objects.equals(expected, player.getUUID())) {
                    return fox;
                }
            }
        }

        root.remove(TAG_FOX_UUID);
        saveRoot(player, root);
        return null;
    }

    private static int computeSummonCooldownSecondsRemaining(ServerPlayer player, CompoundTag root) {
        if (!root.contains(TAG_SUMMON_COOLDOWN_UNTIL_TICK, Tag.TAG_LONG)) {
            return 0;
        }
        long until = root.getLong(TAG_SUMMON_COOLDOWN_UNTIL_TICK);
        long now = player.level().getGameTime();
        if (now >= until) {
            return 0;
        }
        return (int) Math.ceil((until - now) / 20.0);
    }

    private static OpenPanelPayload buildPanelPayload(ServerPlayer player) {
        FoxSpiritEntity fox = findActiveFox(player);
        CompoundTag root = getRoot(player);
        int cooldownSec = computeSummonCooldownSecondsRemaining(player, root);
        IExistence playerExistence = TensuraStorages.getExistenceFrom(player);
        float pHp = player.getHealth();
        float pMaxHp = player.getMaxHealth();
        float pAura = (float) playerExistence.getAura();
        float pMaxAura = (float) EnergyHelper.getBaseMaxAura(player);
        float pMagic = (float) playerExistence.getMagicule();
        float pMaxMagic = (float) EnergyHelper.getBaseMaxMagicule(player);

        if (fox != null && fox.isAlive()) {
            IExistence fe = TensuraStorages.getExistenceFrom(fox);
            return new OpenPanelPayload(
                    1,
                    fox.getHealth(), fox.getMaxHealth(),
                    (float) fe.getAura(), (float) EnergyHelper.getBaseMaxAura(fox),
                    (float) fe.getMagicule(), (float) EnergyHelper.getBaseMaxMagicule(fox),
                    pHp, pMaxHp, pAura, pMaxAura, pMagic, pMaxMagic,
                    fox.getUUID(),
                    0
            );
        }
        if (root.contains(TAG_RECALLED_STATS)) {
            CompoundTag s = root.getCompound(TAG_RECALLED_STATS);

            float recalledHp = s.getFloat(K_HP);
            float recalledMaxHp = s.getFloat(K_MAX_HP);
            float recalledAura = (float) s.getDouble(K_AURA);
            float recalledMaxAura = (float) s.getDouble(K_MAX_AURA);
            float recalledMagic = (float) s.getDouble(K_MAGIC);
            float recalledMaxMagic = (float) s.getDouble(K_MAX_MAGIC);
            if (s.contains(K_RECALLED_TIME)) {
                long recalledTime = s.getLong(K_RECALLED_TIME);
                long now = player.level().getGameTime();
                long elapsed = Math.max(0, now - recalledTime);
                float secondsElapsed = elapsed / 20.0F;
                float regenRate = 0.02F * secondsElapsed;
                recalledHp = Math.min(recalledMaxHp, recalledHp + recalledMaxHp * regenRate);
                recalledAura = Math.min(recalledMaxAura, recalledAura + recalledMaxAura * regenRate);
                recalledMagic = Math.min(recalledMaxMagic, recalledMagic + recalledMaxMagic * regenRate);
            }
            return new OpenPanelPayload(
                    2,
                    recalledHp, recalledMaxHp,
                    recalledAura, recalledMaxAura,
                    recalledMagic, recalledMaxMagic,
                    pHp, pMaxHp, pAura, pMaxAura, pMagic, pMaxMagic,
                    new UUID(0, 0),
                    cooldownSec
            );
        }

        return new OpenPanelPayload(
                0,
                pMaxHp * 0.5F, pMaxHp * 0.5F,
                pMaxAura * 0.5F, pMaxAura * 0.5F,
                pMaxMagic * 0.5F, pMaxMagic * 0.5F,
                pHp, pMaxHp, pAura, pMaxAura, pMagic, pMaxMagic,
                new UUID(0, 0),
                cooldownSec
        );
    }

    private static CompoundTag getRoot(ServerPlayer player) {
        return player.getPersistentData().getCompound(TAG_ROOT);
    }

    private static void saveRoot(ServerPlayer player, CompoundTag tag) {
        player.getPersistentData().put(TAG_ROOT, tag);
        syncAppearance(player);
    }

    public static boolean hasDeployedFox(ServerPlayer player) {
        return getRoot(player).hasUUID(TAG_FOX_UUID);
    }

    public static void syncAppearance(ServerPlayer player) {
        if (!FoxSpiritSummonBonus.isFoxSpiritRace(player)) return;
        var races = RaceAPI.getRaceFrom(player);
        races.getRace().ifPresent(race -> {
            boolean deployed = hasDeployedFox(player);
            if (deployed == (race.getTag() != null && race.getTag().getBoolean(DEPLOYED))) return;
            race.getOrCreateTag().putBoolean(DEPLOYED, deployed);
            race.markDirty();
            races.markDirty();
        });
    }

    private ContractLittleFoxPackets() {}
}
