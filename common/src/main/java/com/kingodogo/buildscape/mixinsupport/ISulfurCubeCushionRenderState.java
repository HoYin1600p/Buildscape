package com.kingodogo.buildscape.mixinsupport;

import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.resources.Identifier;

public interface ISulfurCubeCushionRenderState {
    BlockModelRenderState buildscape$getCushionBlock();

    Identifier buildscape$getVanillaCushionTexture();

    void buildscape$setVanillaCushionTexture(Identifier texture);
}
