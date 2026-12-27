package com.tensura_tno.compat.moreskills;

import java.io.IOException;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.spongepowered.asm.service.IClassBytecodeProvider;

public final class MoreSkillsRenderHooks {
    private static final String FX = "com/github/wal_bos/moreskills/client/fx/";
    private static final String COSMIC = "com/github/wal_bos/cosmicentropy/";
    private static final String LEVEL = "net/minecraft/client/multiplayer/ClientLevel";
    private static final String POS = "net/minecraft/core/BlockPos";
    private static final String VEC = "Lnet/minecraft/world/phys/Vec3;";
    private static final String BUFFER = "Lcom/mojang/blaze3d/vertex/BufferBuilder;Lorg/joml/Matrix4f;";
    private static final String STAGE = "(Lnet/neoforged/neoforge/client/event/RenderLevelStageEvent;)V";
    private static final String RENDER_EFFECTS = "(Lcom/mojang/blaze3d/vertex/PoseStack;F)V";
    private static final String ALLOWED = "(Ljava/lang/String;)Z";

    private MoreSkillsRenderHooks() {}

    public static boolean supported(IClassBytecodeProvider provider, String target, String mixin) {
        try {
            return switch (mixin) {
                case "MoreSkillsAlbisVinaImpactOptimizationMixin" -> impact(provider.getClassNode(target));
                case "MoreSkillsAlbisVinaBeamOptimizationMixin" -> beam(provider.getClassNode(target));
                case "MoreSkillsSatellaMiasmaSurfaceOptimizationMixin" -> scansSurface(provider.getClassNode(target));
                case "MoreSkillsPathsPortalStrandPerformanceMixin" -> portal(provider.getClassNode(target));
                case "MoreSkillsBlackBloodFogOptimizationMixin" -> fog(provider.getClassNode(target));
                case "MoreSkillsAvalonIdleMixin" -> avalon(provider.getClassNode(target));
                case "MoreSkillsVfxGateMixin", "MoreSkillsVfxOverridesMixin" -> gate(provider);
                case "MoreSkillsElfariaVfxFrameMixin", "MoreSkillsElfariaIceSheetOptimizationMixin" -> elfaria(provider);
                case "MoreSkillsElfariaVfxIteratorMixin" -> elfaria(provider) && elfariaIterator(provider.getClassNode(target));
                case "MoreSkillsAsmodayBlackHoleOptimizationMixin", "MoreSkillsAsmodayBlackHoleFrustumCullingMixin",
                     "MoreSkillsAsmodayBlackHoleReflectionCacheMixin", "MoreSkillsAsmodayHotPathCacheMixin" ->
                        blackHole(provider.getClassNode(target), mixin);
                case "MoreSkillsAsmodaySpaceOptimizationMixin" -> space(provider.getClassNode(target));
                case "CosmicEntropyIdleLogoMixin" -> idlePipeline(provider.getClassNode(target));
                default -> true;
            };
        } catch (ClassNotFoundException | IOException | IllegalArgumentException | UnsupportedOperationException unavailable) {
            return false;
        }
    }

    private static boolean impact(ClassNode type) {
        return method(type, "render", "(Lorg/joml/Matrix4f;J)V", false) != null
                && field(type, "origin", VEC) && field(type, "visualRadius", "F") && field(type, "baseY", "D")
                && scansSurface(type) && !hasRenderBudget(type);
    }

    private static boolean beam(ClassNode type) {
        return method(type, "render", "(Lorg/joml/Matrix4f;J)V", false) != null
                && field(type, "start", VEC) && field(type, "end", VEC) && field(type, "radius", "F")
                && !hasRenderBudget(type);
    }

    private static boolean scansSurface(ClassNode type) {
        MethodNode sample = method(type, "sampleSurfaceY", "(DDD)D", false);
        return calls(sample, LEVEL, "getBlockState", "(L" + POS + ";)Lnet/minecraft/world/level/block/state/BlockState;")
                && calls(sample, "net/minecraft/world/level/block/state/BlockState", "isAir", "()Z")
                && !calls(sample, FX + "FxSurface", "y", null);
    }

    private static boolean portal(ClassNode type) {
        MethodNode tick = method(type, "tickStrands", "(L" + LEVEL + ";" + VEC + ")V", true);
        if (tick == null || hasRenderBudget(type)) return false;
        int cooldownReads = 0;
        int scans = 0;
        for (var instruction : tick.instructions) {
            if (instruction instanceof FieldInsnNode read && read.getOpcode() == Opcodes.GETSTATIC
                    && type.name.equals(read.owner) && read.name.equals("scanCooldown") && read.desc.equals("I")) {
                cooldownReads++;
            }
            if (instruction instanceof MethodInsnNode call && call.owner.equals(POS) && call.name.equals("betweenClosed")) {
                if (cooldownReads != 1 || call.getOpcode() != Opcodes.INVOKESTATIC
                        || !call.desc.equals("(L" + POS + ";L" + POS + ";)Ljava/lang/Iterable;")) return false;
                scans++;
            }
        }
        return cooldownReads == 1 && scans == 1;
    }

    private static boolean fog(ClassNode type) {
        String desc = "(L" + LEVEL + ";L" + POS + ";)F";
        MethodNode local = method(type, "getLocalBloodFogStrength", desc, true);
        if (local == null || hasRenderBudget(type)) return false;

        int nearby = 0;
        int column = 0;
        for (var instruction : local.instructions) {
            if (!(instruction instanceof MethodInsnNode call)) continue;
            if (call.getOpcode() != Opcodes.INVOKESTATIC) return false;
            if (call.owner.equals(type.name) && call.desc.equals(desc)) {
                if (call.name.equals("getNearbyBlockFogStrength")) nearby++;
                else if (call.name.equals("getHiddenBiomeColumnStrength")) column++;
                else return false;
            } else if (!(call.owner.equals("java/lang/Math") && call.name.equals("max") && call.desc.equals("(FF)F"))
                    && !(call.owner.equals("net/minecraft/util/Mth") && call.name.equals("clamp") && call.desc.equals("(FFF)F"))) {
                return false;
            }
        }
        return nearby == 1 && column == 1;
    }

    private static boolean avalon(ClassNode type) {
        MethodNode render = method(type, "render", STAGE, false);
        if (render == null || !field(type, "casts", "Ljava/util/List;")) return false;
        for (var instruction : render.instructions) {
            if (instruction instanceof MethodInsnNode call) {
                return call.owner.equals(FX + "ClientVfxGate") && call.name.equals("allowed") && call.desc.equals(ALLOWED);
            }
        }
        return false;
    }

    private static boolean gate(IClassBytecodeProvider provider) throws IOException, ClassNotFoundException {
        ClassNode gate = fx(provider, "ClientVfxGate");
        MethodNode allowed = method(gate, "allowed", ALLOWED, true);
        if (!calls(allowed, FX + "ClientVfxIds", "normalize", "(Ljava/lang/String;)Ljava/lang/String;")
                || calls(allowed, "java/util/Map", "get", null) || method(gate, "forget", "()V", true) != null) return false;
        ClassNode overrides = fx(provider, "ClientVfxLocalOverrides");
        return method(overrides, "setAll", "(Ljava/lang/Boolean;)V", true) != null
                && method(overrides, "setEffect", "(Ljava/lang/String;Ljava/lang/Boolean;)V", true) != null;
    }

    private static boolean elfaria(IClassBytecodeProvider provider) throws IOException, ClassNotFoundException {
        ClassNode ice = fx(provider, "ElfariaAlbisIceSheetRenderer");
        if (hasRenderBudget(ice) || method(ice, "albisDisc", "(" + BUFFER + VEC + "DDJD)V", true) == null
                || method(ice, "albisRectSheet", "(" + BUFFER + VEC + VEC + VEC + "DDDJD)V", true) == null) return false;
        ClassNode frame = fx(provider, "ElfariaIcemaidenVfxClient");
        return method(frame, "render", STAGE, true) != null && !hasRenderBudget(frame);
    }

    private static boolean elfariaIterator(ClassNode type) {
        MethodNode render = method(type, "render", RENDER_EFFECTS, true);
        return calls(render, "java/util/List", "isEmpty", "()Z")
                && calls(render, "java/util/List", "iterator", "()Ljava/util/Iterator;")
                && !hasRenderBudget(type);
    }

    private static boolean blackHole(ClassNode type, String mixin) {
        if (hasRenderBudget(type) || method(type, "renderBlackSphere", "(Lorg/joml/Matrix4f;F)V", true) == null) return false;
        return switch (mixin) {
            case "MoreSkillsAsmodayBlackHoleFrustumCullingMixin" -> method(type, "render", STAGE, true) != null
                    && method(type, "renderHole", "(Lcom/mojang/blaze3d/vertex/PoseStack;" + VEC
                    + "Lnet/minecraft/client/Camera;L" + type.name + "$ClientBlackHole;F)V", true) != null;
            case "MoreSkillsAsmodayBlackHoleReflectionCacheMixin" ->
                    method(type, "getPasses", "(Ljava/lang/Object;)Ljava/util/List;", true) != null
                    && method(type, "getShader", "(Ljava/lang/Object;)Ljava/lang/Object;", true) != null
                    && method(type, "disablePostShader", "()V", true) != null;
            case "MoreSkillsAsmodayHotPathCacheMixin" ->
                    method(type, "ribbonVertex", "(FFFFFFFFFFZ)L" + type.name + "$RibbonVertex;", true) != null
                    && method(type, "yDiskVertex", "(FFFFFFFFZF)L" + type.name + "$YDiskVertex;", true) != null;
            default -> true;
        };
    }

    private static boolean space(ClassNode type) {
        return method(type, "renderNebula", "(Lorg/joml/Matrix4f;F)V", true) != null
                && method(type, "renderPhainonVoidDust", "(Lorg/joml/Matrix4f;F)V", true) != null && !hasRenderBudget(type);
    }

    private static boolean hasRenderBudget(ClassNode type) {
        for (var method : type.methods) {
            for (var instruction : method.instructions) {
                if (instruction instanceof MethodInsnNode call
                        && (call.owner.equals(FX + "VisualQuality") || call.owner.equals(FX + "FxScene"))) return true;
            }
        }
        return false;
    }

    private static boolean idlePipeline(ClassNode type) {
        String stage = "L" + COSMIC + "api/render/RenderStage;";
        String engine = COSMIC + "client/pipeline/PipelineEngine";
        MethodNode pipeline = method(type, "pipeline", "(" + stage + ")L" + engine + ";", true);
        return calls(pipeline, COSMIC + "api/render/CosmicRender", "hasFeatures",
                "(" + stage + "L" + COSMIC + "api/render/Compatibility$Snapshot;)Z")
                && !calls(pipeline, engine, "release", null) && method(type, "nothingToDraw", "()Z", true) == null;
    }

    private static ClassNode fx(IClassBytecodeProvider provider, String name) throws IOException, ClassNotFoundException {
        return provider.getClassNode((FX + name).replace('/', '.'));
    }

    private static boolean field(ClassNode type, String name, String desc) {
        return type.fields.stream().anyMatch(f -> f.name.equals(name) && f.desc.equals(desc) && (f.access & Opcodes.ACC_STATIC) == 0);
    }

    private static MethodNode method(ClassNode type, String name, String desc, boolean isStatic) {
        for (var method : type.methods) {
            if (method.name.equals(name) && method.desc.equals(desc) && ((method.access & Opcodes.ACC_STATIC) != 0) == isStatic
                    && (method.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE)) == 0) return method;
        }
        return null;
    }

    private static boolean calls(MethodNode method, String owner, String name, String desc) {
        if (method == null) return false;
        for (var instruction : method.instructions) {
            if (instruction instanceof MethodInsnNode call && call.owner.equals(owner) && call.name.equals(name)
                    && (desc == null || call.desc.equals(desc))) return true;
        }
        return false;
    }
}
