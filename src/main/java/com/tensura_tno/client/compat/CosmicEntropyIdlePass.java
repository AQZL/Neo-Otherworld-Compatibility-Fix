package com.tensura_tno.client.compat;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.lang.reflect.Method;
import java.util.List;

public final class CosmicEntropyIdlePass {
    private static final String LOGO = "cosmicentropy:logo/procedural_entropy_e";
    private static final String BOSS = "tensura_veldanava:boss/feature";
    private static final String LOGO_CLASS = "com.github.wal_bos.cosmicentropy.client.logo.EntropyLogoFeature";
    private static final String BOSS_CLASS = "com.github.wal_bos.veldanava.client.boss.vfx.BossVisuals";
    private Method revision;
    private Method snapshot;
    private Method bossActive;
    private VarHandle logoEnabled;
    private long lastRevision = Long.MIN_VALUE;
    private boolean known;
    private boolean wasIdle;

    public CosmicEntropyIdlePass(MethodHandles.Lookup lookup) {
        try {
            Class<?> api = lookup.findClass("com.github.wal_bos.cosmicentropy.api.render.CosmicRender");
            Class<?> logo = lookup.findClass(LOGO_CLASS);
            logoEnabled = MethodHandles.privateLookupIn(logo, lookup).findStaticVarHandle(logo, "enabled", boolean.class);
            snapshot = api.getMethod("snapshot");
            revision = api.getMethod("revision");
        } catch (ReflectiveOperationException | LinkageError | RuntimeException incompatible) {
            revision = null;
        }
    }

    public boolean canSkip() {
        if (revision == null) return false;
        try {
            long current = (long) revision.invoke(null);
            if (current != lastRevision) {
                known = inspect(snapshot.invoke(null));
                lastRevision = current;
                wasIdle = false;
            }
            boolean idle = known && !(boolean) logoEnabled.getVolatile()
                    && (bossActive == null || Boolean.FALSE.equals(bossActive.invoke(null)));

            boolean skip = idle && wasIdle;
            wasIdle = idle;
            return skip;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException incompatible) {
            revision = null;
            return false;
        }
    }

    private boolean inspect(Object registry) throws ReflectiveOperationException {
        bossActive = null;
        boolean logo = false;
        for (Object entry : (List<?>) registry.getClass().getMethod("entries").invoke(registry)) {
            Class<?> type = entry.getClass();
            Object id = type.getMethod("id").invoke(entry);
            Object feature = type.getMethod("feature").invoke(entry);
            Class<?> owner = feature.getClass().getNestHost();
            if (LOGO.equals(id) && LOGO_CLASS.equals(owner.getName())) {
                logo = true;
            } else if (BOSS.equals(id) && BOSS_CLASS.equals(owner.getName())) {
                bossActive = owner.getMethod("active");
            } else {
                return false;
            }
        }
        return logo;
    }
}
