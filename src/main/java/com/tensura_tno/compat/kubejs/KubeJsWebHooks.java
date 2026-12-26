package com.tensura_tno.compat.kubejs;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.spongepowered.asm.service.IClassBytecodeProvider;

public final class KubeJsWebHooks {
    private static final String SERVER = "dev/latvian/apps/tinyserver/HTTPServer";
    private static final String CHANNEL = "java/nio/channels/ServerSocketChannel";
    private static final Map<String, String> HOOKS = Map.of(
            "serverStarted", "()V", "serverStopped", "(Ljava/lang/Throwable;)V", "isRunning", "()Z", "stop", "()V");
    private static final List<String> POLL_LOOP = List.of(
            SERVER + ".serverStarted()V", SERVER + ".isRunning()Z", "java/lang/System.currentTimeMillis()J",
            SERVER + ".acceptClient(L" + CHANNEL + ";)V", "java/util/IdentityHashMap.keySet()Ljava/util/Set;",
            "java/util/Set.removeIf(Ljava/util/function/Predicate;)Z", SERVER + ".serverStopped(Ljava/lang/Throwable;)V");

    private KubeJsWebHooks() {}

    public static boolean supported(IClassBytecodeProvider provider, String targetName) {
        try {
            ClassNode target = provider.getClassNode(targetName);
            if (!SERVER.equals(target.superName)
                    || target.methods.stream().anyMatch(m -> m.name.equals("run") && m.desc.equals("()V"))
                    || target.methods.stream().anyMatch(m -> m.desc.equals(HOOKS.get(m.name)))) {
                return false;
            }
            ClassNode server = provider.getClassNode(SERVER.replace('/', '.'));
            return server.fields.stream().anyMatch(f -> f.name.equals("serverSocketChannel")
                    && f.desc.equals("L" + CHANNEL + ";") && (f.access & Opcodes.ACC_STATIC) == 0)
                    && server.methods.stream().filter(m -> m.desc.equals(HOOKS.get(m.name))
                    && (m.access & (Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED)) != 0
                    && (m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_ABSTRACT | Opcodes.ACC_FINAL)) == 0)
                    .count() == HOOKS.size()
                    && server.methods.stream().anyMatch(KubeJsWebHooks::pollsOnEveryIteration)
                    && server.methods.stream().anyMatch(KubeJsWebHooks::acceptsDirectly);
        } catch (ClassNotFoundException | IOException | IllegalArgumentException | UnsupportedOperationException unavailable) {
            return false;
        }
    }

    private static boolean pollsOnEveryIteration(MethodNode method) {
        if (!method.name.equals("run") || !method.desc.equals("()V")) return false;
        int step = 0;
        for (var instruction : method.instructions) {
            if (!(instruction instanceof MethodInsnNode call)) continue;
            if (!POLL_LOOP.get(step).equals(call.owner + "." + call.name + call.desc)) return false;
            if (++step == POLL_LOOP.size()) return true;
        }
        return false;
    }

    private static boolean acceptsDirectly(MethodNode method) {
        if (!method.name.equals("acceptClient") || !method.desc.equals("(L" + CHANNEL + ";)V")) return false;
        for (var instruction : method.instructions) {
            if (instruction instanceof MethodInsnNode call) {
                return CHANNEL.equals(call.owner) && call.name.equals("accept") && call.desc.equals("()Ljava/nio/channels/SocketChannel;");
            }
        }
        return false;
    }
}
