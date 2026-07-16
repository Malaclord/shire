package hu.malaclord.shire.mixin.client;

import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.fabricmc.loader.impl.lib.sat4j.core.Vec;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.AbstractMinecartRenderer;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.MinecartRenderer;
import net.minecraft.client.renderer.entity.state.MinecartRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.entity.vehicle.minecart.Minecart;
import net.minecraft.world.entity.vehicle.minecart.MinecartBehavior;
import net.minecraft.world.entity.vehicle.minecart.OldMinecartBehavior;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {

    @Shadow
    private @Nullable Entity entity;

    @Shadow
    private float eyeHeight;

    @Shadow
    private float eyeHeightOld;

    @Shadow
    protected abstract void setPosition(Vec3 position);

    @Shadow
    public abstract Vec3 position();


    @Unique
    Vec2 shire$minecartRot = new Vec2(0, 0);

    @Inject(method = "alignWithEntity", at = @At(value = "INVOKE_ASSIGN", target = "Lnet/minecraft/client/CameraType;isFirstPerson()Z"))
    public void test(float partialTicks, CallbackInfo ci) {
        if (entity instanceof Player player) if (entity.isPassenger()
                && entity.getVehicle() instanceof Minecart minecart
                && minecart.getBehavior() instanceof OldMinecartBehavior behavior) {

            double height = Mth.lerp(partialTicks, this.eyeHeightOld, this.eyeHeight)-0.575;

            MinecartRenderer renderer = (MinecartRenderer) Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(minecart);
            MinecartRenderState renderState = renderer.createRenderState();
            renderer.extractRenderState(minecart, renderState, partialTicks);

            if (renderState.backPos == null || renderState.frontPos == null) return;

            Vec3 a = renderState.frontPos.subtract(renderState.backPos).normalize();
            Vec3 positionOffset = new Vec3(0, -Mth.lerp(partialTicks, this.eyeHeightOld, this.eyeHeight)+1.0, 0).add(new Vec3(0, Mth.lerp(partialTicks, this.eyeHeightOld, this.eyeHeight)-1.0, 0).xRot(-(float) Math.asin(-a.y / Math.sqrt(a.x * a.x + a.y * a.y + a.z * a.z))).yRot((float) Math.atan2(a.x, a.z)));

            this.setPosition(position().add(positionOffset));
            //player.sendOverlayMessage(Component.literal(""+minecart.getXRot(partialTicks)).withStyle(Style.EMPTY.withColor(ChatFormatting.RED)).append(" ").append(Component.literal(""+minecart.getYRot(partialTicks)).withStyle(Style.EMPTY.withColor(ChatFormatting.GREEN))));
        }
    }
}
