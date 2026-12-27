package com.tensura_tno.compat.iaf;

import com.tensura_tno.compat.TensuraAttackEffectsSelector;
import com.tensura_tno.compat.ftbchunks.FtbRegionWriteHooks;
import com.tensura_tno.compat.greatsage.GreatSageCompat;
import com.tensura_tno.compat.kubejs.KubeJsWebHooks;
import com.tensura_tno.compat.moreskills.MoreSkillsRenderHooks;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import net.neoforged.fml.loading.LoadingModList;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MultiANewArrayInsnNode;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.mixin.injection.selectors.TargetSelector;
import org.spongepowered.asm.mixin.transformer.Config;
import org.spongepowered.asm.service.MixinService;

public final class IceAndFireMixinPlugin implements IMixinConfigPlugin {
    private static final String ADDON_CONFIG = "tensura_iaf.mixins.json";
    private static final Map<String, String> REPLACEMENTS = Map.of(
            "IceAndFireColdNullificationCompatMixin", "MixinColdNullification",
            "IceAndFireFlameBreathCompatMixin", "MixinFlameBreathProjectile",
            "IceAndFireIceBreathCompatMixin", "MixinIceBreathProjectile",
            "IceAndFireThunderBreathCompatMixin", "MixinThunderBreathProjectile");
    private final Set<String> replacements = new HashSet<>();

    @Override
    public void onLoad(String mixinPackage) {
        TargetSelector.register(TensuraAttackEffectsSelector.class, "tno");
        try {
            Field allConfigs = Config.class.getDeclaredField("allConfigs");
            allConfigs.setAccessible(true);
            Map<?, ?> configs = (Map<?, ?>) allConfigs.get(null);
            Config config = findIceAndFireConfig(configs);
            if (config == null) {
                config = loadAddonConfigIfPresent(MixinService.getService()::getResourceAsStream);
            }
            if (config != null) {
                for (var replacement : REPLACEMENTS.entrySet()) {
                    if (removeLegacyHook(config.getConfig(), replacement.getValue())) {
                        replacements.add(replacement.getKey());
                    }
                }
            }
        } catch (ReflectiveOperationException | IOException e) {
            throw new IllegalStateException("Cannot prepare Tensura Ice and Fire compatibility patch", e);
        }
    }

    static Config loadAddonConfigIfPresent(Function<String, InputStream> openResource) throws IOException {
        try (InputStream resource = openResource.apply(ADDON_CONFIG)) {
            if (resource == null) {
                return null;
            }
        }

        return Config.create(ADDON_CONFIG, MixinEnvironment.getDefaultEnvironment());
    }

    private static Config findIceAndFireConfig(Map<?, ?> configs) {
        for (Object candidate : configs.values()) {
            if (!(candidate instanceof Config config)) {
                continue;
            }
            String name = config.getName();
            String mixinPackage = config.getConfig().getMixinPackage();
            if (name.endsWith(ADDON_CONFIG)
                    || isIceAndFirePackage(mixinPackage)) {
                return config;
            }
        }
        return null;
    }

    static boolean isIceAndFirePackage(String mixinPackage) {
        return "io.github.manasmods.tensura_iaf.mixin".equals(
                mixinPackage == null ? null : mixinPackage.replaceFirst("\\.$", ""));
    }

    static boolean removeLegacyHook(Object config, String mixinName) throws ReflectiveOperationException {
        Field classesField = config.getClass().getDeclaredField("mixinClasses");
        classesField.setAccessible(true);
        Object classes = classesField.get(config);
        if (!(classes instanceof List<?> entries) || !entries.contains(mixinName)) {
            return false;
        }
        Field preparedField = config.getClass().getDeclaredField("prepared");
        preparedField.setAccessible(true);
        if (preparedField.getBoolean(config)) {
            throw new IllegalStateException("Tensura Ice and Fire mixins were already prepared");
        }
        List<?> patched = new ArrayList<>(entries);
        patched.remove(mixinName);
        classesField.set(config, patched);
        return true;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (GreatSageCompat.isPatchMixin(mixinClassName) && !GreatSageCompat.enabled()) {
            return false;
        }
        String simpleName = mixinClassName.substring(mixinClassName.lastIndexOf('.') + 1);
        if (simpleName.startsWith("MoreSkills") || simpleName.equals("CosmicEntropyIdleLogoMixin")) {
            return MoreSkillsRenderHooks.supported(MixinService.getService().getBytecodeProvider(), targetClassName, simpleName);
        }
        if (simpleName.equals("KubeJsWebServerMixin")) {
            return KubeJsWebHooks.supported(MixinService.getService().getBytecodeProvider(), targetClassName);
        }
        if (simpleName.equals("FTBChunksRegionSaveMixin")) {
            return FtbRegionWriteHooks.supported(MixinService.getService().getBytecodeProvider(), targetClassName);
        }
        if (simpleName.startsWith("ChronoDawn")) {
            LoadingModList mods = LoadingModList.get();
            return mods != null && mods.getMods().stream().anyMatch(mod ->
                    "chronodawn".equals(mod.getModId()) && "0.17.1".equals(mod.getVersion().toString()));
        }
        return !REPLACEMENTS.containsKey(simpleName) || replacements.contains(simpleName);
    }

    @Override public String getRefMapperConfig() { return null; }
    @Override public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) { }
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String name, ClassNode target, String mixin, IMixinInfo info) { }
    @Override
    public void postApply(String name, ClassNode target, String mixin, IMixinInfo info) {
        if (mixin.endsWith(".FTBChunksMapRenderMixin")) {
            replaceMapPlaneAllocation(target);
        }
    }

    static void replaceMapPlaneAllocation(ClassNode target) {
        String map = "dev/ftb/mods/ftbchunks/client/map/";
        if (!(map + "RenderMapImageTask").equals(target.name)) return;
        String descriptor = "(L" + map + "BiomeBlendMode;L" + map + "MapRegionData;L" + map + "ColorsFromRegion;)[[I";
        for (var method : target.methods) {
            if (!"initColors".equals(method.name) || !descriptor.equals(method.desc)
                    || (method.access & Opcodes.ACC_PRIVATE) == 0) continue;
            MultiANewArrayInsnNode allocation = null;
            for (var instruction : method.instructions) {
                if (instruction instanceof MultiANewArrayInsnNode array && array.dims == 2 && "[[I".equals(array.desc)) {
                    if (allocation != null) return;
                    allocation = array;
                }
            }
            if (allocation != null) {
                method.instructions.set(allocation, new MethodInsnNode(Opcodes.INVOKESTATIC,
                        "com/tensura_tno/client/compat/FtbMapColors", "newPlane", "(II)[[I", false));
            }
        }
    }
}
