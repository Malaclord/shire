package hu.malaclord.shire.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import hu.malaclord.shire.client.ShireClient;
import hu.malaclord.shire.client.entity.ShireTrainModel;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.object.cart.MinecartModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MinecartModel.class)
public class MinecartModelMixin {
    @ModifyReturnValue(method = "createBodyLayer", at = @At("RETURN"))
    private static LayerDefinition injected(LayerDefinition original) {
        if (!ShireClient.CONFIG.customMinecartEnabled.get()) return original;
        return ShireTrainModel.createBodyLayer();
    }
}
