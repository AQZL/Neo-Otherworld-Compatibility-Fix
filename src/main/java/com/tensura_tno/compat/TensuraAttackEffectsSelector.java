package com.tensura_tno.compat;

import org.objectweb.asm.tree.MethodNode;
import org.spongepowered.asm.mixin.injection.selectors.ElementNode;
import org.spongepowered.asm.mixin.injection.selectors.ISelectorContext;
import org.spongepowered.asm.mixin.injection.selectors.ITargetSelector;
import org.spongepowered.asm.mixin.injection.selectors.ITargetSelectorDynamic;
import org.spongepowered.asm.mixin.injection.selectors.InvalidSelectorException;
import org.spongepowered.asm.mixin.injection.selectors.MatchResult;
import org.spongepowered.asm.mixin.transformer.meta.MixinMerged;
import org.spongepowered.asm.util.Annotations;

@ITargetSelectorDynamic.SelectorId(namespace = "tno", value = "attackeffects")
public final class TensuraAttackEffectsSelector implements ITargetSelectorDynamic {
    private static final String OWNER = "net/minecraft/world/entity/player/Player";
    private static final String DESCRIPTOR = "(Lnet/minecraft/world/entity/Entity;"
            + "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V";
    private static final String SOURCE = "io.github.manasmods.tensura.mixin.MixinPlayer";

    public static TensuraAttackEffectsSelector parse(String arguments, ISelectorContext context) {
        if (arguments != null && !arguments.isBlank()) {
            throw new InvalidSelectorException("@tno:attackeffects does not accept arguments");
        }
        return new TensuraAttackEffectsSelector();
    }

    @Override
    public <TNode> MatchResult match(ElementNode<TNode> node) {
        if (node == null || !(node.get() instanceof MethodNode method)
                || !OWNER.equals(node.getOwner()) || !DESCRIPTOR.equals(method.desc)
                || !method.name.startsWith("handler$") || !method.name.endsWith("$beforeAttack")) {
            return MatchResult.NONE;
        }
        var merged = Annotations.getVisible(method, MixinMerged.class);
        return merged != null && SOURCE.equals(Annotations.<String>getValue(merged, "mixin"))
                ? MatchResult.EXACT_MATCH : MatchResult.NONE;
    }

    @Override public int getMinMatchCount() { return 1; }
    @Override public int getMaxMatchCount() { return 1; }
    @Override public ITargetSelector next() { return null; }
    @Override public ITargetSelector validate() { return this; }
    @Override public ITargetSelector attach(ISelectorContext context) { return this; }

    @Override
    public ITargetSelector configure(Configure request, String... arguments) {
        request.checkArgs(arguments);
        return this;
    }

    @Override public String toString() { return "@tno:attackeffects"; }
}
