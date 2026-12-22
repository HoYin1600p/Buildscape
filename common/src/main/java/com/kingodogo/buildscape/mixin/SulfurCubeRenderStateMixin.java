package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.mixinsupport.ISulfurCubeCushionRenderState;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.entity.state.SulfurCubeRenderState;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(SulfurCubeRenderState.class)
public abstract class SulfurCubeRenderStateMixin implements ISulfurCubeCushionRenderState {

    @Unique
    private final BlockModelRenderState buildscape$cushionBlock = new BlockModelRenderState();

    @Unique
    private Identifier buildscape$vanillaCushionTexture;

    @Override
    public BlockModelRenderState buildscape$getCushionBlock() {
        return this.buildscape$cushionBlock;
    }

    @Override
    public Identifier buildscape$getVanillaCushionTexture() {
        return this.buildscape$vanillaCushionTexture;
    }

    @Override
    public void buildscape$setVanillaCushionTexture(Identifier texture) {
        this.buildscape$vanillaCushionTexture = texture;
    }
}
