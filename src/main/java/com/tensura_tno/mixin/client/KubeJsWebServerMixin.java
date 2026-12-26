package com.tensura_tno.mixin.client;

import com.tensura_tno.compat.kubejs.KubeJsAcceptWait;
import dev.latvian.apps.tinyserver.HTTPServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;

@Pseudo
@Mixin(targets = "dev.latvian.mods.kubejs.web.KJSHTTPServer", remap = false)
public abstract class KubeJsWebServerMixin extends HTTPServer {
    @Unique private volatile Thread tensuraTno$listener;
    @Unique private volatile KubeJsAcceptWait tensuraTno$acceptWait;

    protected KubeJsWebServerMixin() {
        super(null);
    }

    @Override
    protected void serverStarted() {
        super.serverStarted();
        tensuraTno$listener = Thread.currentThread();
    }

    @Override
    public boolean isRunning() {
        if (Thread.currentThread() == tensuraTno$listener && super.isRunning()) {
            KubeJsAcceptWait wait = tensuraTno$acceptWait;
            if (wait == null) {
                wait = KubeJsAcceptWait.forServer(this, HTTPServer.class);
                tensuraTno$acceptWait = wait;
                if (wait == null) tensuraTno$listener = null;
            }
            if (wait != null) wait.awaitConnection();
        }
        return super.isRunning();
    }

    @Override
    public void stop() {
        super.stop();
        tensuraTno$listener = null;
        KubeJsAcceptWait wait = tensuraTno$acceptWait;
        if (wait != null) wait.wakeup();
    }

    @Override
    protected void serverStopped(Throwable failure) {
        tensuraTno$listener = null;
        if (tensuraTno$acceptWait != null) {
            tensuraTno$acceptWait.close();
            tensuraTno$acceptWait = null;
        }
        super.serverStopped(failure);
    }
}
