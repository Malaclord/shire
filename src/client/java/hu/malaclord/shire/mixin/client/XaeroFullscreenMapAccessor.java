package hu.malaclord.shire.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import xaero.map.MapProcessor;
import xaero.map.gui.GuiMap;

@Mixin(value = GuiMap.class, remap = false)
public interface XaeroFullscreenMapAccessor {
    @Accessor("cameraX")
    double shire$getCameraX();

    @Accessor("cameraZ")
    double shire$getCameraZ();

    @Accessor("scale")
    double shire$getScale();

    @Accessor("mapProcessor")
    MapProcessor shire$getMapProcessor();
}
