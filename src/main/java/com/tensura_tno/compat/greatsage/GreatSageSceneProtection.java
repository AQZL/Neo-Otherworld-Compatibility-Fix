package com.tensura_tno.compat.greatsage;

import com.tensura_tno.TensuraTNOMod;
import dev.architectury.event.EventResult;
import io.github.manasmods.manascore.skill.api.SkillEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

@EventBusSubscriber(modid = TensuraTNOMod.MOD_ID)
public final class GreatSageSceneProtection {
    private static final GreatSageSceneLease LEASES = new GreatSageSceneLease();
    private static boolean skillEventsRegistered;

    private GreatSageSceneProtection() { }

    public static void expect(ServerPlayer player) {
        if (!GreatSageCompat.enabled()) return;
        LEASES.expect(player.getUUID(), time(player));
    }

    public static void report(ServerPlayer player, boolean active) {
        if (!GreatSageCompat.enabled()) return;
        LEASES.report(player.getUUID(), active);
    }

    public static boolean guarded(Entity entity) {
        return GreatSageCompat.enabled() && entity instanceof ServerPlayer player && player.isAlive()
                && LEASES.guarded(player.getUUID(), time(player));
    }

    public static void resumeActions(Entity entity) {
        if (entity instanceof ServerPlayer player) LEASES.forget(player.getUUID());
    }

    private static long time(ServerPlayer player) {
        return player.server.overworld().getGameTime();
    }

    public static void registerSkillEvents() {
        if (!GreatSageCompat.enabled() || skillEventsRegistered) return;
        skillEventsRegistered = true;
        SkillEvents.ACTIVATE_SKILL.register((instance, owner, key, mode) -> {
            resumeActions(owner);
            return EventResult.pass();
        });
        SkillEvents.RELEASE_SKILL.register((instance, owner, key, mode, held) -> {
            resumeActions(owner);
            return EventResult.pass();
        });
        SkillEvents.TOGGLE_SKILL.register((instance, owner) -> {
            resumeActions(owner);
            return EventResult.pass();
        });
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAttack(AttackEntityEvent event) {
        resumeActions(event.getEntity());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDamage(LivingIncomingDamageEvent event) {
        if (protectedSource(event.getSource().getEntity())
                || protectedSource(event.getSource().getDirectEntity())) event.setCanceled(true);
    }

    private static boolean protectedSource(Entity source) {
        if (guarded(source)) return true;
        if (source instanceof Projectile projectile && guarded(projectile.getOwner())) return true;
        return source instanceof OwnableEntity ownable && guarded(ownable.getOwner());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onUseItem(PlayerInteractEvent.RightClickItem event) {
        resumeActions(event.getEntity());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        resumeActions(event.getEntity());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onHitBlock(PlayerInteractEvent.LeftClickBlock event) {
        resumeActions(event.getEntity());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onUseEntity(PlayerInteractEvent.EntityInteract event) {
        resumeActions(event.getEntity());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onUseEntitySpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        resumeActions(event.getEntity());
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) LEASES.forget(player.getUUID());
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        LEASES.forget(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        LEASES.clear();
    }
}
