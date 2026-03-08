package hu.malaclord.shire.mixin.client;

import hu.malaclord.shire.client.ShireClient;
import hu.malaclord.shire.client.integration.XaeroTrainMap;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xaero.lib.client.gui.ScreenBase;
import xaero.map.gui.GuiMap;
import net.minecraft.client.gui.DrawContext;
import xaero.map.gui.IRightClickableElement;

@Mixin(GuiMap.class)
abstract public class XaeroFullscreenMapMixin extends ScreenBase implements IRightClickableElement {
    @Unique
    private boolean shire$failedToRender;

    protected XaeroFullscreenMapMixin(Screen parent, Screen escape, Text titleIn) {
        super(parent, escape, titleIn);
    }

    @Inject(method = "render",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/DrawContext;drawTexture(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/util/Identifier;IIFFIIII)V"),
            require = 0
    )
    private void shire$xaeroMapFullscreenRender(DrawContext guiGraphics, int scaledMouseX, int scaledMouseY, float partialTicks, CallbackInfo ci) {
        try {
            if (!shire$failedToRender)
                XaeroTrainMap.onRender(guiGraphics, (GuiMap) (Object) this, scaledMouseX, scaledMouseY, partialTicks);
        } catch (Throwable e) {
            ShireClient.LOGGER.error("Failed to render: {}", e.getMessage());
            shire$failedToRender = true;
        }
    }
}
