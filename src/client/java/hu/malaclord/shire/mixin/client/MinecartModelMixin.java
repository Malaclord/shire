package hu.malaclord.shire.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import hu.malaclord.shire.client.ShireClient;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.animal.equine.HorseModel;
import net.minecraft.client.model.object.cart.MinecartModel;
import net.minecraft.client.model.player.PlayerModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MinecartModel.class)
public class MinecartModelMixin {
    @ModifyReturnValue(method = "createBodyLayer", at = @At("RETURN"))
    private static LayerDefinition injected(LayerDefinition original) {
        if (!ShireClient.CONFIG.customMinecartEnabled.get()) return original;
        return LayerDefinition.create(HorseModel.createBodyMesh(CubeDeformation.NONE), 64, 64);
    }
}
