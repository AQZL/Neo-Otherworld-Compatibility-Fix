package com.tensura_tno.compat.vanillabackport;

import com.mojang.logging.LogUtils;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.SurfaceRules;

public final class VanillaBackportSurfaceRuleCompat {
    private static final String VANILLA_RULE = "net.minecraft.world.level.levelgen.SurfaceRules$";
    private static final String SPATIAL_NOISE =
        "com.blackgear.vanillabackport.common.worldgen.surface.SpatialNoiseThresholdConditionSource";
    private static final AtomicBoolean WARNED = new AtomicBoolean();
    private static final ClassValue<Map<String, Field>> FIELDS = new ClassValue<>() {
        @Override
        protected Map<String, Field> computeValue(Class<?> type) {
            Map<String, Field> fields = new HashMap<>();
            for (Field field : type.getDeclaredFields()) {
                if (field.trySetAccessible()) {
                    fields.put(field.getName(), field);
                }
            }
            return Map.copyOf(fields);
        }
    };

    private VanillaBackportSurfaceRuleCompat() {}

    public static SurfaceRules.RuleSource deduplicate(SurfaceRules.RuleSource root) {
        if (!isSequence(root)
            || !BuiltInRegistries.BLOCK.containsKey(ResourceLocation.withDefaultNamespace("sulfur"))
            || !BuiltInRegistries.BLOCK.containsKey(ResourceLocation.withDefaultNamespace("cinnabar"))) {
            return root;
        }
        try {
            Method factory = BackportFactory.MAKE_RULES;
            if (factory == null) {
                return root;
            }
            SurfaceRules.RuleSource expected = (SurfaceRules.RuleSource) factory.invoke(null);

            return isKnownSulfurRule(expected) ? deduplicate(root, expected) : root;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
            warn(exception);
            return root;
        }
    }

    static SurfaceRules.RuleSource deduplicate(SurfaceRules.RuleSource root, SurfaceRules.RuleSource expected) {
        if (!isSequence(root)) {
            return root;
        }
        try {
            ArrayDeque<Frame> stack = new ArrayDeque<>();
            stack.push(new Frame(root));
            boolean found = false;
            int visited = 0;
            while (!stack.isEmpty()) {
                if (++visited > 100_000) {
                    return root;
                }
                Frame frame = stack.peek();
                if (frame.index < frame.children.size()) {
                    SurfaceRules.RuleSource child = frame.children.get(frame.index++);
                    if (isSequence(child)) {
                        stack.push(new Frame(child));
                    } else if (equivalent(child, expected)) {
                        frame.accept(child, found ? null : child);
                        found = true;
                    } else {
                        frame.accept(child, child);
                    }
                } else {
                    SurfaceRules.RuleSource result = frame.finish();
                    stack.pop();
                    if (stack.isEmpty()) {
                        return result == null ? root : result;
                    }
                    stack.peek().accept(frame.original, result);
                }
            }
        } catch (ReflectiveOperationException | RuntimeException exception) {
            warn(exception);
        }
        return root;
    }

    private static boolean isKnownSulfurRule(SurfaceRules.RuleSource rule) throws ReflectiveOperationException {
        if (!isType(rule, "TestRuleSource") || !Objects.equals(read(rule, "ifTrue"),
            SurfaceRules.isBiome(ResourceKey.create(Registries.BIOME,
                ResourceLocation.withDefaultNamespace("sulfur_caves"))))) {
            return false;
        }
        Object body = read(rule, "thenRun");
        if (!isSequence(body)) {
            return false;
        }
        List<SurfaceRules.RuleSource> branches = children(body);
        if (branches.size() != 4) {
            return false;
        }
        for (int i = 0; i < branches.size(); i++) {
            Object branch = branches.get(i);
            if (!isType(branch, "TestRuleSource") || !isType(read(branch, "thenRun"), "BlockRuleSource")) {
                return false;
            }
            Object condition = read(branch, "ifTrue");
            if (i < 3 ? !condition.getClass().getName().equals(SPATIAL_NOISE)
                      : condition != SurfaceRules.abovePreliminarySurface()) {
                return false;
            }
        }
        return true;
    }

    private static boolean equivalent(Object left, Object right) throws ReflectiveOperationException {
        ArrayDeque<Pair> pending = new ArrayDeque<>();
        pending.push(new Pair(left, right));
        int compared = 0;
        while (!pending.isEmpty()) {
            if (++compared > 64) {
                return false;
            }
            Pair pair = pending.pop();
            Object a = pair.left;
            Object b = pair.right;
            if (a == b) {
                continue;
            }
            if (a == null || b == null || a.getClass() != b.getClass()) {
                return false;
            }
            if (isSequence(a)) {
                List<SurfaceRules.RuleSource> aa = children(a);
                List<SurfaceRules.RuleSource> bb = children(b);
                if (aa.size() != bb.size() || aa.size() > 64) {
                    return false;
                }
                for (int i = 0; i < aa.size(); i++) {
                    pending.push(new Pair(aa.get(i), bb.get(i)));
                }
            } else if (isType(a, "TestRuleSource")) {
                pending.push(new Pair(read(a, "ifTrue"), read(b, "ifTrue")));
                pending.push(new Pair(read(a, "thenRun"), read(b, "thenRun")));
            } else if (a.getClass().getName().equals(SPATIAL_NOISE)) {
                if (!Objects.equals(read(a, "noise"), read(b, "noise"))
                    || !Objects.equals(read(a, "minThreshold"), read(b, "minThreshold"))
                    || !Objects.equals(read(a, "maxThreshold"), read(b, "maxThreshold"))) {
                    return false;
                }
            } else if (!a.getClass().getName().startsWith(VANILLA_RULE) || !a.equals(b)) {
                return false;
            }
        }
        return true;
    }

    private static boolean isType(Object value, String name) {
        return value != null && value.getClass().getName().equals(VANILLA_RULE + name);
    }

    private static boolean isSequence(Object value) {
        return isType(value, "SequenceRuleSource");
    }

    private static Object read(Object target, String name) throws ReflectiveOperationException {
        Field field = FIELDS.get(target.getClass()).get(name);
        if (field == null) {
            throw new NoSuchFieldException(target.getClass().getName() + "." + name);
        }
        return field.get(target);
    }

    @SuppressWarnings("unchecked")
    private static List<SurfaceRules.RuleSource> children(Object rule) throws ReflectiveOperationException {
        return (List<SurfaceRules.RuleSource>) read(rule, "sequence");
    }

    private static void warn(Throwable exception) {
        if (WARNED.compareAndSet(false, true)) {
            LogUtils.getLogger().warn("Could not deduplicate VanillaBackport surface rules; preserving original rules", exception);
        }
    }

    private record Pair(Object left, Object right) {}

    private static final class Frame {
        final SurfaceRules.RuleSource original;
        final List<SurfaceRules.RuleSource> children;
        final List<SurfaceRules.RuleSource> kept = new ArrayList<>();
        int index;
        boolean changed;

        Frame(SurfaceRules.RuleSource original) throws ReflectiveOperationException {
            this.original = original;
            this.children = children(original);
        }

        void accept(SurfaceRules.RuleSource before, SurfaceRules.RuleSource after) {
            changed |= before != after;
            if (after != null) {
                kept.add(after);
            }
        }

        SurfaceRules.RuleSource finish() {
            if (!changed) {
                return original;
            }
            return kept.isEmpty() ? null : kept.size() == 1 ? kept.getFirst()
                : SurfaceRules.sequence(kept.toArray(SurfaceRules.RuleSource[]::new));
        }
    }

    private static final class BackportFactory {
        static final Method MAKE_RULES = find();

        private static Method find() {
            try {
                return Class.forName("com.blackgear.vanillabackport.common.worldgen.ModSurfaceRuleData",
                    false, VanillaBackportSurfaceRuleCompat.class.getClassLoader()).getMethod("makeRules");
            } catch (ClassNotFoundException exception) {
                return null;
            } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
                warn(exception);
                return null;
            }
        }
    }
}
