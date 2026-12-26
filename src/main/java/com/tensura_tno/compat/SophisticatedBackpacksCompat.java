package com.tensura_tno.compat;

import com.tensura_tno.TensuraTNOCompatConfig;
import io.github.manasmods.tensura.registry.item.misc.TensuraDataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackItem;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackLinkedStorageEndpointAdapter;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackLinkedStorageResolver;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.IBackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.LegacyBackpackDataMigration;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModDataComponents;
import net.p3pp3rf1y.sophisticatedcore.api.InventoryLayout;
import net.p3pp3rf1y.sophisticatedcore.api.InventoryLayoutFitter;
import net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents;
import net.p3pp3rf1y.sophisticatedcore.linkedstorage.LinkedStorageEndpointData;
import net.p3pp3rf1y.sophisticatedcore.linkedstorage.LinkedStorageGroupsSavedData;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

public final class SophisticatedBackpacksCompat {
    private SophisticatedBackpacksCompat() { }

    public static boolean finishEvolution(Level level, ItemStack source, ItemStack result) {
        if (!(source.getItem() instanceof BackpackItem oldItem)) return true;
        if (!(level instanceof ServerLevel server)) return false;
        LinkedStorageEndpointData endpoint = source.get(ModCoreDataComponents.LINKED_STORAGE_ENDPOINT);
        if (!(result.getItem() instanceof BackpackItem newItem)) return endpoint == null;
        if (!TensuraTNOCompatConfig.isSophisticatedBackpacksEvolutionSlotRefreshEnabled()) {
            return endpoint == null;
        }

        if (BuiltInRegistries.ITEM.getKey(newItem).equals(result.get(TensuraDataComponents.EVOLUTION.get()))) {
            result.remove(TensuraDataComponents.EVOLUTION.get());
        }
        Capacity target = new Capacity(newItem.getNumberOfSlots(), newItem.getNumberOfUpgradeSlots());
        if (endpoint != null) {
            if (!endpoint.equals(result.get(ModCoreDataComponents.LINKED_STORAGE_ENDPOINT))) return false;
            return upgradeLinked(server, endpoint, oldItem, result, target);
        }
        return upgradeUnlinked(result, oldItem, target);
    }

    static boolean upgradeUnlinked(ItemStack result, BackpackItem oldItem, Capacity target) {
        if (result.has(ModCoreDataComponents.LINKED_STORAGE_ENDPOINT)) return false;

        LegacyBackpackDataMigration.normalizeLegacyData(result);
        Capacity current = new Capacity(oldItem.getNumberOfSlots(), oldItem.getNumberOfUpgradeSlots())
                .atLeast(storedCapacity(result, oldItem));
        Capacity expanded = target.atLeast(current);
        int taken = result.getOrDefault(ModDataComponents.COLUMNS_TAKEN, 0);
        return migrateLayout(current, expanded, taken,
                () -> BackpackWrapper.createDetachedInventoryLayoutView(result, current.inventory(), current.upgrades()),
                () -> {
                    result.set(ModCoreDataComponents.NUMBER_OF_INVENTORY_SLOTS, expanded.inventory());
                    result.set(ModCoreDataComponents.NUMBER_OF_UPGRADE_SLOTS, expanded.upgrades());
                    return true;
                }, () -> BackpackWrapper.fromStack(result));
    }

    static boolean upgradeLinked(ServerLevel level, LinkedStorageEndpointData endpoint,
                                 BackpackItem oldItem, ItemStack result, Capacity target) {
        var manager = LinkedStorageGroupsSavedData.get(level).manager();

        var resolved = manager.resolveVirtualHost(endpoint, true).orElse(null);
        if (!(resolved instanceof IBackpackWrapper host) || !host.getBackpack().is(oldItem)) return false;
        Capacity current = storedCapacity(host.getBackpack(), oldItem);
        return migrateLayout(current, target, host.getColumnsTaken(), () -> host,
                () -> BackpackLinkedStorageEndpointAdapter.completePrimaryTierUpgrade(level, result),
                () -> BackpackLinkedStorageResolver.resolvePrimaryCanonicalHost(level, result).orElseThrow());
    }

    private static Capacity storedCapacity(ItemStack stack, BackpackItem item) {
        return new Capacity(stack.getOrDefault(ModCoreDataComponents.NUMBER_OF_INVENTORY_SLOTS, item.getNumberOfSlots()),
                stack.getOrDefault(ModCoreDataComponents.NUMBER_OF_UPGRADE_SLOTS, item.getNumberOfUpgradeSlots()));
    }

    record Capacity(int inventory, int upgrades) {
        Capacity atLeast(Capacity other) {
            return new Capacity(Math.max(inventory, other.inventory), Math.max(upgrades, other.upgrades));
        }
    }

    static boolean migrateLayout(Capacity current, Capacity target, int taken, Supplier<IBackpackWrapper> source,
                                 BooleanSupplier commit, Supplier<IBackpackWrapper> destination) {
        if (target.inventory() < current.inventory() || target.upgrades() < current.upgrades()) return false;
        int from = InventoryLayout.getEffectiveColumns(current.inventory(), taken);
        int to = InventoryLayout.getEffectiveColumns(target.inventory(), taken);
        if (taken < 0 || from <= 0 || to <= 0) return false;
        if (from == to) return commit.getAsBoolean();

        int slots = InventoryLayout.getUsableInventorySlots(target.inventory(), taken);
        var parts = source.get().getInventoryLayoutParts(from, to);
        var fit = InventoryLayoutFitter.fit(parts, slots, to);
        if (!fit.fits() || !commit.getAsBoolean()) return false;
        if (!parts.isEmpty()) {
            IBackpackWrapper wrapper = destination.get();
            var inventory = wrapper.getInventoryHandler();
            if (inventory.getSlots() < slots) inventory.changeSlots(slots - inventory.getSlots());
            wrapper.applyInventoryLayout(fit, to);
        }
        return true;
    }
}
