package hu.malaclord.shire.client;

import com.moulberry.axiom.AxiomClient;
import hu.malaclord.shire.client.command.ShireCommand;
import hu.malaclord.shire.client.integration.MapRenderer;
import hu.malaclord.shire.client.tools.Tools;
import hu.malaclord.shire.client.web.ShireClientWebManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientWorldEvents;
import net.fabricmc.fabric.impl.client.event.lifecycle.ClientLifecycleEventsImpl;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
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
        var networkHandler = MinecraftClient.getInstance().getNetworkHandler();

        if (networkHandler == null) return false;

        return networkHandler.isConnectionOpen()
                && networkHandler.getServerInfo() != null
                && networkHandler.getServerInfo().address.matches(".*\\.shirecraft\\.us")
                && XaeroWorldMapCore.currentSession.getMapProcessor().getMapWorld().getCurrentMultiworld().equals(
                CONFIG.xaeroMultiworldId.get()
        );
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
