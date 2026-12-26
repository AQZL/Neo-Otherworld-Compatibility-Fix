package top.theillusivec4.curios.api.type.capability;

import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.world.item.ItemStack;

public interface ICuriosItemHandler {
    Optional<?> findFirstCurio(Predicate<ItemStack> filter);
}
