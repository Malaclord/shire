package hu.malaclord.shire.client.render;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MinecartRenderer;

public class ShireTrainRenderer extends MinecartRenderer {
    public ShireTrainRenderer(EntityRendererProvider.Context context, ModelLayerLocation model) {
        super(context, model);
    }
}
