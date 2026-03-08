package hu.malaclord.shire.client.integration;

import hu.malaclord.shire.client.ShireClient;
import hu.malaclord.shire.mixin.client.XaeroFullscreenMapAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.Window;
import net.minecraft.client.util.math.Rect2i;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import xaero.lib.XaeroLib;
import xaero.lib.client.XaeroLibClient;
import xaero.map.core.XaeroWorldMapCore;
import xaero.map.gui.GuiMap;

import java.util.Objects;

public class XaeroTrainMap {
    public static void onRender(DrawContext context, GuiMap screen, int mX, int mY, float pt) {
        if (!ShireClient.INSTANCE.shouldBeEnabled()) return;
        if (!ShireClient.CONFIG.xaeroRailMapEnabled.get()) return;

        double x = ((XaeroFullscreenMapAccessor) screen).shire$getCameraX();
        double z = ((XaeroFullscreenMapAccessor) screen).shire$getCameraZ();
        var mapScale = ((XaeroFullscreenMapAccessor) screen).shire$getScale();
        var dimension = ((XaeroFullscreenMapAccessor) screen).shire$getMapProcessor().getMapWorld().getCurrentDimension().getDimId();

        MinecraftClient client = MinecraftClient.getInstance();
        Window window = client.getWindow();

        double guiScale       = (double) window.getWidth() / window.getScaledWidth();
        double interfaceScale = (double) window.getFramebufferWidth() / window.getWidth();
        double scale = mapScale / guiScale / interfaceScale;

        var matrixStack = context.getMatrices();
        matrixStack.pushMatrix();

        matrixStack.translate(screen.width / 2.0f, screen.height / 2.0f);
        matrixStack.scale((float) scale, (float) scale);
        matrixStack.translate((float) -x, (float) -z);

        float mouseX = mX - screen.width / 2.0f;
        float mouseY = mY - screen.height / 2.0f;

        Rect2i bounds = new Rect2i(MathHelper.floor(-screen.width / 2.0f / scale + x), MathHelper.floor(-screen.height / 2.0f / scale + z),
                MathHelper.floor(screen.width / scale), MathHelper.floor(screen.height / scale));

        MapRenderer.INSTANCE.render(context, bounds, screen.getUserScale());

        matrixStack.popMatrix();
    }

    private static void renderMap() {

    }
}
