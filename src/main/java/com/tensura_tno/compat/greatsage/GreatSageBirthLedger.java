package com.tensura_tno.compat.greatsage;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

public final class GreatSageBirthLedger {
    public static final int LIMIT = 3;
    private static final String KEY = "tensura_tno_greatsage_birth";
    private static final long DEBOUNCE_MILLIS = 1500L;

    private GreatSageBirthLedger() {}

    public static CompoundTag persisted(CompoundTag root) {
        if (!root.contains("PlayerPersisted", Tag.TAG_COMPOUND)) {
            root.put("PlayerPersisted", new CompoundTag());
        }
        return root.getCompound("PlayerPersisted");
    }

    public static int used(CompoundTag persisted, int legacyMenuCount) {
        CompoundTag ledger;
        if (!persisted.contains(KEY, Tag.TAG_COMPOUND)) {
            ledger = new CompoundTag();

            boolean legacyGift = persisted.getBoolean("greatsage_unique_given")
                    || persisted.getBoolean("greatsage_unique_drawn")
                    || persisted.getInt("greatsage_unique_wished") > 0;
            ledger.putInt("used", legacyGift && legacyMenuCount <= 0 ? LIMIT : clamp(legacyMenuCount));
            persisted.put(KEY, ledger);
        } else {
            ledger = persisted.getCompound(KEY);
        }
        int used = Math.max(clamp(ledger.getInt("used")), clamp(legacyMenuCount));
        ledger.putInt("used", used);
        return used;
    }

    public static int claim(CompoundTag persisted, int legacyMenuCount) {
        int used = used(persisted, legacyMenuCount);
        persisted.getCompound(KEY).putInt("used", Math.min(LIMIT, used + 1));
        return used;
    }

    public static boolean acceptPacket(CompoundTag persisted, int legacyMenuCount, long now) {
        if (used(persisted, legacyMenuCount) >= LIMIT) return false;
        CompoundTag ledger = persisted.getCompound(KEY);
        if (ledger.contains("lastChoice")) {
            long elapsed = now - ledger.getLong("lastChoice");

            if (elapsed >= 0 && elapsed < DEBOUNCE_MILLIS) return false;
        }
        ledger.putLong("lastChoice", now);
        return true;
    }

    public static void finish(CompoundTag persisted) {
        used(persisted, 0);
        persisted.getCompound(KEY).putInt("used", LIMIT);
    }

    public static void resetCharacter(CompoundTag persisted) {
        CompoundTag ledger = new CompoundTag();
        ledger.putInt("used", 0);
        persisted.put(KEY, ledger);
        persisted.remove("greatsage_unique_given");
        persisted.remove("greatsage_unique_owed");
        persisted.remove("greatsage_unique_wished");
        persisted.remove("greatsage_unique_drawn");
    }

    private static int clamp(int value) {
        return Math.max(0, Math.min(LIMIT, value));
    }
}
