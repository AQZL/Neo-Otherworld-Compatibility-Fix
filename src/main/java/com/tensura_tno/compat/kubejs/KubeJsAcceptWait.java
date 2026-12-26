package com.tensura_tno.compat.kubejs;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.ServerSocketChannel;

public final class KubeJsAcceptWait implements AutoCloseable {
    private final Selector selector;

    public static KubeJsAcceptWait forServer(Object server, Class<?> serverType) {
        try {
            Field channel = serverType.getDeclaredField("serverSocketChannel");
            if (channel.trySetAccessible() && channel.get(server) instanceof ServerSocketChannel listener
                    && listener.isOpen() && !listener.isBlocking()) {
                return new KubeJsAcceptWait(listener);
            }
        } catch (ReflectiveOperationException | IOException | RuntimeException ignored) {
        }
        return null;
    }

    KubeJsAcceptWait(ServerSocketChannel listener) throws IOException {
        selector = listener.provider().openSelector();
        try {
            listener.register(selector, SelectionKey.OP_ACCEPT);
        } catch (IOException | RuntimeException failure) {
            close();
            throw failure;
        }
    }

    public void wakeup() {
        selector.wakeup();
    }

    public void awaitConnection() {
        if (!selector.isOpen()) return;

        boolean interrupted = Thread.interrupted();
        try {
            selector.select(25);
            selector.selectedKeys().clear();
        } catch (IOException | IllegalStateException ignored) {
            close();
        } finally {
            if (interrupted) Thread.currentThread().interrupt();
        }
    }

    @Override
    public void close() {
        try {
            selector.close();
        } catch (IOException ignored) {
        }
    }
}
