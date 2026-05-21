package hu.malaclord.shire.client;

import com.moulberry.axiom.AxiomClient;
import hu.malaclord.shire.client.command.ShireCommand;
import hu.malaclord.shire.client.integration.MapRenderer;
import hu.malaclord.shire.client.tools.Tools;
import hu.malaclord.shire.client.web.ShireClientWebManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import xaero.map.core.XaeroWorldMapCore;

import java.io.IOException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;


public class ShireClient implements ClientModInitializer {
    public static Logger LOGGER = LoggerFactory.getLogger(ShireClient.class);
    public static ShireClientConfig CONFIG;
    public static ShireClientWebManager WEB;
    public static ShireClient INSTANCE;

    public boolean shouldBeEnabled() {
        var networkHandler = Minecraft.getInstance().getConnection();
        return shouldBeEnabled(networkHandler);
    }

    public boolean shouldBeEnabled(ClientPacketListener listener) {
        if (listener == null) return false;

        return serverMatches(listener)
                && XaeroWorldMapCore.currentSession.getMapProcessor().getMapWorld().getCurrentMultiworld().equals(
                CONFIG.xaeroMultiworldId.get()
        );
    }

    public boolean serverMatches(ClientPacketListener listener) {
        if (listener == null) return false;

        return listener.isAcceptingMessages()
                && listener.getServerData() != null
                && listener.getServerData().ip.matches(".*\\.shirecraft\\.us");
    }

    public boolean axiomInstalled;
    public boolean isAxiomActive() {
        if (!axiomInstalled) return false;

        return AxiomClient.isAxiomActive();
    }

    @Override
    public void onInitializeClient() {
        INSTANCE = this;

        try {
            AxiomClient.isAxiomActive();
            axiomInstalled = true;
        } catch (NoClassDefFoundError e) {
            axiomInstalled = false;
        }

        CONFIG = new ShireClientConfig(FabricLoader.getInstance().getConfigDir().resolve("shire.yml"));
        try {
            CONFIG.load();
            CONFIG.save();
        } catch (IOException ignored) {

        }

        Tools.init();

        ClientCommandRegistrationCallback.EVENT.register(ShireCommand::register);

        ClientLifecycleEvents.CLIENT_STARTED.register((e) -> {
            MapRenderer.INSTANCE.register();
        });

        ClientPlayConnectionEvents.JOIN.register(((listener, sender, client) -> {
            try {
                if (serverMatches(listener)) reloadAll();
            } catch (Throwable ignored) {}
        }));

        WEB = new ShireClientWebManager();
    }

    public void reloadAll() throws ExecutionException, InterruptedException {
        CompletableFuture.allOf(
                WEB.railwayService.update(),
                WEB.dynmapService.updateMarkers()
        ).get();

        MapRenderer.INSTANCE.reload();
    }
}
