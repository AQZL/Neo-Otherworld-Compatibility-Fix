package com.tensura_tno.compat.ftbchunks;

import java.io.IOException;
import org.objectweb.asm.Handle;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.spongepowered.asm.service.IClassBytecodeProvider;

public final class FtbRegionWriteHooks {
    private static final String REGION = "dev/ftb/mods/ftbchunks/client/map/MapRegionData";
    private static final String DATA = "[S[S[I[I[ILjava/util/Collection;";

    private FtbRegionWriteHooks() {}

    public static boolean supported(IClassBytecodeProvider provider, String targetName) {
        try {
            return singleWriter(provider.getClassNode(targetName));
        } catch (ClassNotFoundException | IOException | IllegalArgumentException | UnsupportedOperationException unavailable) {
            return false;
        }
    }

    static boolean singleWriter(ClassNode region) {
        if (!REGION.equals(region.name)) return false;
        for (var method : region.methods) {
            if (!method.name.equals("write") || !method.desc.equals("()V")) continue;
            int heights = 0, colors = 0;
            InvokeDynamicInsnNode writer = null;
            int submissions = 0;
            for (var instruction : method.instructions) {
                if (instruction instanceof InvokeDynamicInsnNode task) {
                    if (writer != null || heights != 2 || colors != 3 || !isWriter(task)) return false;
                    writer = task;
                } else if (instruction instanceof MethodInsnNode call) {
                    if (call.owner.equals("java/util/Arrays") && call.name.equals("copyOf")) {
                        if (call.desc.equals("([SI)[S")) heights++;
                        if (call.desc.equals("([II)[I")) colors++;
                    } else if (call.name.equals("execute")) {
                        if (writer == null || call.getPrevious() != writer
                                || !call.owner.equals("java/util/concurrent/ExecutorService")
                                || !call.desc.equals("(Ljava/lang/Runnable;)V")) return false;
                        submissions++;
                    }
                }
            }
            return submissions == 1 && heights == 2 && colors == 3;
        }
        return false;
    }

    private static boolean isWriter(InvokeDynamicInsnNode task) {
        return task.name.equals("run") && task.desc.equals("(L" + REGION + ";" + DATA + ")Ljava/lang/Runnable;")
                && task.bsm.getOwner().equals("java/lang/invoke/LambdaMetafactory")
                && task.bsmArgs.length >= 2 && task.bsmArgs[1] instanceof Handle method
                && method.getOwner().equals(REGION) && method.getName().equals("lambda$write$0")
                && method.getDesc().equals("(" + DATA + ")V");
    }
}
