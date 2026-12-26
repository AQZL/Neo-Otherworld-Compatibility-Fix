package com.tensura_tno.block.entity;

import com.tensura_tno.block.RimuruPlushBlock;
import com.tensura_tno.registry.TensuraTNOBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public final class RimuruPlushBlockEntity extends BlockEntity implements GeoBlockEntity {
    private final RawAnimation standing;
    private final RawAnimation sitting;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public RimuruPlushBlockEntity(BlockPos pos, BlockState state) {
        this(TensuraTNOBlockEntities.RIMURU_PLUSH.get(), pos, state, "animation.rimuru_tempest.");
    }

    public RimuruPlushBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, String animationPrefix) {
        super(type, pos, state);
        standing = RawAnimation.begin().thenLoop(animationPrefix + "idle");
        sitting = RawAnimation.begin().thenLoop(animationPrefix + "sit_idle");
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "pose", 0, animation ->
                animation.setAndContinue(getBlockState().getValue(RimuruPlushBlock.SITTING) ? sitting : standing)));
    }

    @Override
    public double getBoneResetTime() {
        return 0;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
