package hu.malaclord.shire.mixin.client;

import hu.malaclord.shire.client.ShireClient;
import hu.malaclord.shire.client.integration.XaeroTrainMap;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xaero.lib.client.gui.ScreenBase;
import xaero.map.gui.GuiMap;
import xaero.map.gui.IRightClickableElement;

@Mixin(GuiMap.class)
abstract public class XaeroFullscreenMapMixin extends ScreenBase implements IRightClickableElement {
    @Unique
    private boolean shire$failedToRender;

    protected XaeroFullscreenMapMixin(Screen parent, Screen escape, Component titleIn) {
        super(parent, escape, titleIn);
    }

    @Inject(method = "extractRenderState",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blit(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIII)V"),
            require = 0
    )

    private void shire$xaeroMapFullscreenRender(GuiGraphicsExtractor guiGraphics, int scaledMouseX, int scaledMouseY, float partialTicks, CallbackInfo ci) {
        try {
            if (!shire$failedToRender)
                XaeroTrainMap.onRender(guiGraphics, (GuiMap) (Object) this, scaledMouseX, scaledMouseY, partialTicks);
        } catch (Throwable e) {
            ShireClient.LOGGER.error("Failed to render: {}", e.getMessage());
            shire$failedToRender = true;
        }
    }
}
