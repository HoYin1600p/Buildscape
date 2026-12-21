package com.kingodogo.buildscape.mixin.forge;

import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.multipart.MultiPartModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraftforge.client.model.data.ModelData;
import org.spongepowered.asm.mixin.Dynamic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/** Guard Forge 26.x MultiPartModel.particleMaterial(ModelData) when a block state selects no parts. */
@Mixin(MultiPartModel.class)
public abstract class MultiPartModelParticleMixin {
    @Shadow
    private List<BlockStateModel> models;

    @Shadow
    public abstract Material.Baked particleMaterial();

    @Dynamic
    @Inject(
            method = "particleMaterial(Lnet/minecraftforge/client/model/data/ModelData;)Lnet/minecraft/client/resources/model/sprite/Material$Baked;",
            at = @At(value = "INVOKE", target = "Ljava/util/List;getFirst()Ljava/lang/Object;"),
            cancellable = true,
            require = 0
    )
    private void buildscape$fallbackEmptyPartList(ModelData data, CallbackInfoReturnable<Material.Baked> cir) {
        if (this.models == null || this.models.isEmpty()) {
            cir.setReturnValue(this.particleMaterial());
        }
    }
}
