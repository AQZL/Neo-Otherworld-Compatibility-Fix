package com.tensura_tno.compat.greatsage;

import com.mojang.logging.LogUtils;
import com.tensura_tno.network.GreatSageBlacklistPackets;
import io.github.manasmods.manascore.skill.api.ManasSkill;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Predicate;

public final class GreatSageSkillBlacklist {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final AtomicBoolean WARNED_SKILL_DISABLED = new AtomicBoolean();
    private static final AtomicBoolean WARNED_MORE_UTILS = new AtomicBoolean();
    private static final String CONFIG = "com.tensuraskilldisabled.config.SkillBlacklistConfig";
    private static final String MORE_UTILS_DATA = "com.github.wal_bos.moreutils.data.MoreUtilsData";

    private GreatSageSkillBlacklist() { }

    private static final class OptionalApi {
        private static final Access SKILL_DISABLED = findSkillDisabled();
        private static final MoreUtilsAccess MORE_UTILS = findMoreUtils();

        private static Access findSkillDisabled() {
            try {
                return Access.bind(Class.forName(CONFIG, false, GreatSageSkillBlacklist.class.getClassLoader()));
            } catch (ClassNotFoundException absent) {
                return null;
            } catch (ReflectiveOperationException | LinkageError unavailable) {
                warn(unavailable, WARNED_SKILL_DISABLED);
                return null;
            }
        }

        private static MoreUtilsAccess findMoreUtils() {
            try {
                return MoreUtilsAccess.bind(Class.forName(MORE_UTILS_DATA, false,
                        GreatSageSkillBlacklist.class.getClassLoader()));
            } catch (ClassNotFoundException absent) {
                return null;
            } catch (ReflectiveOperationException | LinkageError unavailable) {
                warn(unavailable, WARNED_MORE_UTILS);
                return null;
            }
        }
    }

    public static boolean disabled(ResourceLocation id) {
        if (id == null) return false;
        Access skillDisabled = OptionalApi.SKILL_DISABLED;
        if (skillDisabled != null) {
            try {
                if (skillDisabled.disabled(id.toString())) return true;
            } catch (ReflectiveOperationException | LinkageError unavailable) {
                warn(unavailable, WARNED_SKILL_DISABLED);
            }
        }
        MoreUtilsAccess moreUtils = OptionalApi.MORE_UTILS;
        if (moreUtils != null) {
            try {
                return moreUtils.disabled(id);
            } catch (ReflectiveOperationException | LinkageError unavailable) {
                warn(unavailable, WARNED_MORE_UTILS);
            }
        }
        return false;
    }

    public static boolean disabled(ManasSkill skill) {
        return skill != null && disabled(SkillAPI.getSkillRegistry().getId(skill));
    }

    public static boolean disabledKey(String key) {
        return disabled(skillId(key));
    }

    static ResourceLocation skillId(String key) {
        if (key == null || key.isEmpty()) return null;
        return key.indexOf(':') >= 0 ? ResourceLocation.tryParse(key) : ResourceLocation.tryBuild("tensura", key);
    }

    public static Set<String> snapshot() {
        Set<String> ids = new LinkedHashSet<>();
        if (OptionalApi.SKILL_DISABLED != null) {
            try {
                ids.addAll(OptionalApi.SKILL_DISABLED.snapshot());
            } catch (ReflectiveOperationException | LinkageError unavailable) {
                warn(unavailable, WARNED_SKILL_DISABLED);
            }
        }
        if (OptionalApi.MORE_UTILS != null) {
            try {
                ids.addAll(OptionalApi.MORE_UTILS.snapshot());
            } catch (ReflectiveOperationException | LinkageError unavailable) {
                warn(unavailable, WARNED_MORE_UTILS);
            }
        }
        return Set.copyOf(ids);
    }

    public static void sendSnapshot(ServerPlayer player) {
        GreatSageBlacklistPackets.send(player, snapshot());
    }

    public static List<String> filterKeys(List<String> keys) {
        return filterKeys(keys, GreatSageSkillBlacklist::disabled);
    }

    static List<String> filterKeys(List<String> keys, Predicate<ResourceLocation> blocked) {
        return keys.stream().filter(key -> !blocked.test(skillId(key))).toList();
    }

    public record Sources(List<ResourceLocation> ids, List<Component> names) { }

    public static Sources filterSources(List<ResourceLocation> ids, List<Component> names) {
        return filterSources(ids, names, GreatSageSkillBlacklist::disabled);
    }

    static Sources filterSources(List<ResourceLocation> ids, List<Component> names,
                                 Predicate<ResourceLocation> blocked) {
        List<ResourceLocation> keptIds = new ArrayList<>();
        List<Component> keptNames = new ArrayList<>();
        for (int i = 0; i < Math.min(ids.size(), names.size()); i++) {
            if (!blocked.test(ids.get(i))) {
                keptIds.add(ids.get(i));
                keptNames.add(names.get(i));
            }
        }
        return new Sources(List.copyOf(keptIds), List.copyOf(keptNames));
    }

    private static void warn(Throwable failure, AtomicBoolean warned) {
        if (warned.compareAndSet(false, true)) {
            LOGGER.warn("[TNO] Cannot read an optional skill ban API for GreatSage announcements", failure);
        }
    }

    record MoreUtilsAccess(Method getSkillBan, Method blocksLearning, Method snapshotMethod) {
        static MoreUtilsAccess bind(Class<?> data) throws ReflectiveOperationException {
            Method getBan = data.getMethod("getSkillBan", ResourceLocation.class);
            Class<?> banType = getBan.getReturnType();
            Method blocksLearning = banType.getMethod("blocksLearning");
            Method snapshot = data.getMethod("skillBans");
            if (!Modifier.isStatic(getBan.getModifiers()) || blocksLearning.getReturnType() != boolean.class
                    || Modifier.isStatic(blocksLearning.getModifiers())
                    || !Modifier.isStatic(snapshot.getModifiers())
                    || !java.util.Map.class.isAssignableFrom(snapshot.getReturnType())) {
                throw new NoSuchMethodException("Unsupported TensuraMoreUtils skill-ban API");
            }
            return new MoreUtilsAccess(getBan, blocksLearning, snapshot);
        }

        boolean disabled(ResourceLocation id) throws ReflectiveOperationException {
            Object ban = getSkillBan.invoke(null, id);
            return ban != null && (boolean) blocksLearning.invoke(ban);
        }

        Set<String> snapshot() throws ReflectiveOperationException {
            Object result = snapshotMethod.invoke(null);
            if (!(result instanceof java.util.Map<?, ?> bans)) return Set.of();
            Set<String> ids = new LinkedHashSet<>();
            for (var entry : bans.entrySet()) {
                if (entry.getKey() instanceof ResourceLocation id && entry.getValue() != null
                        && (boolean) blocksLearning.invoke(entry.getValue())) ids.add(id.toString());
            }
            return ids;
        }
    }

    record Access(Method instance, Method disabled, Method snapshotMethod) {
        static Access bind(Class<?> config) throws ReflectiveOperationException {
            Method instance = config.getMethod("getInstance");
            Method disabled = config.getMethod("isDisabled", String.class);
            Method snapshot = config.getMethod("getDisabledSkills");
            if (!Modifier.isStatic(instance.getModifiers()) || instance.getReturnType() != config
                    || Modifier.isStatic(disabled.getModifiers()) || disabled.getReturnType() != boolean.class
                    || Modifier.isStatic(snapshot.getModifiers())
                    || !Collection.class.isAssignableFrom(snapshot.getReturnType())) {
                throw new NoSuchMethodException("Unsupported Skill_disabled configuration API");
            }
            return new Access(instance, disabled, snapshot);
        }

        boolean disabled(String id) throws ReflectiveOperationException {
            return (boolean) disabled.invoke(instance.invoke(null), id);
        }

        Set<String> snapshot() throws ReflectiveOperationException {
            Collection<?> entries = (Collection<?>) snapshotMethod.invoke(instance.invoke(null));
            Set<String> ids = new LinkedHashSet<>();
            for (Object entry : entries) {
                if (entry instanceof String text && text.indexOf(':') >= 0
                        && ResourceLocation.tryParse(text) != null) ids.add(text);
            }
            return Set.copyOf(ids);
        }
    }
}
