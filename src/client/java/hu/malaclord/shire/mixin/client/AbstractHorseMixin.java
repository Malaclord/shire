package hu.malaclord.shire.mixin.client;

import hu.malaclord.shire.client.ShireClient;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(AbstractHorse.class)
public class AbstractHorseMixin {
    @Inject(method = "tickRidden", at = @At("HEAD"), cancellable = true)
    public void tickControlledInjected(Player controller, Vec3 riddenInput, CallbackInfo ci) {
        if (!ShireClient.CONFIG.carHorseEnabled.get()) return;
        ci.cancel();


    }
}
