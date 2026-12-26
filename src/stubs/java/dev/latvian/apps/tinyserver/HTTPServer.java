package dev.latvian.apps.tinyserver;

import java.util.function.Supplier;

public abstract class HTTPServer {
    protected HTTPServer(Supplier<?> factory) {}
    protected void serverStarted() {}
    protected void serverStopped(Throwable failure) {}
    public void stop() {}
    public boolean isRunning() { throw new UnsupportedOperationException(); }
}
