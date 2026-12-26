package com.tensura_tno.compat;

public final class EntityRenderPreview<T> {
    private final ThreadLocal<Preview<T>> current = new ThreadLocal<>();

    public T current(Object entity, boolean clientSide, boolean clientThread, boolean localPlayer) {
        if (!clientSide || !clientThread || !localPlayer) return null;
        Preview<T> preview = current.get();
        return preview != null && preview.entity == entity ? preview.value : null;
    }

    public void render(Object entity, T preview, Runnable renderer) {
        Preview<T> previous = current.get();
        current.set(new Preview<>(entity, preview));
        try {
            renderer.run();
        } finally {
            if (previous == null) {
                current.remove();
            } else {
                current.set(previous);
            }
        }
    }

    private record Preview<T>(Object entity, T value) { }
}
