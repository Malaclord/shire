package hu.malaclord.shire.client.integration;

import hu.malaclord.shire.client.ShireClient;
import hu.malaclord.shire.mixin.client.XaeroFullscreenMapAccessor;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.util.Mth;
import xaero.map.gui.GuiMap;

public class XaeroTrainMap {
    public static void onRender(GuiGraphicsExtractor context, GuiMap screen, int mX, int mY, float pt) {
        if (!ShireClient.INSTANCE.shouldBeEnabled()) return;
        if (!ShireClient.CONFIG.xaeroRailMapEnabled.get()) return;

        double x = ((XaeroFullscreenMapAccessor) screen).shire$getCameraX();
        double z = ((XaeroFullscreenMapAccessor) screen).shire$getCameraZ();
        var mapScale = ((XaeroFullscreenMapAccessor) screen).shire$getScale();
        var dimension = ((XaeroFullscreenMapAccessor) screen).shire$getMapProcessor().getMapWorld().getCurrentDimension().getDimId();

        Minecraft client = Minecraft.getInstance();
        Window window = client.getWindow();

        double guiScale       = (double) window.getWidth() / window.getGuiScaledWidth();
        double interfaceScale = (double) window.getWidth() / window.getWidth();
        double scale = mapScale / guiScale / interfaceScale;

        var matrixStack = context.pose();
        matrixStack.pushMatrix();

        matrixStack.translate(screen.width / 2.0f, screen.height / 2.0f);
        matrixStack.scale((float) scale, (float) scale);
        matrixStack.translate((float) -x, (float) -z);

        float mouseX = mX - screen.width / 2.0f;
        float mouseY = mY - screen.height / 2.0f;

        Rect2i bounds = new Rect2i(Mth.floor(-screen.width / 2.0f / scale + x), Mth.floor(-screen.height / 2.0f / scale + z),
                Mth.floor(screen.width / scale), Mth.floor(screen.height / scale));

        MapRenderer.INSTANCE.render(context, bounds, screen.getUserScale());

        matrixStack.popMatrix();
    }

    private static void renderMap() {

    }
}
