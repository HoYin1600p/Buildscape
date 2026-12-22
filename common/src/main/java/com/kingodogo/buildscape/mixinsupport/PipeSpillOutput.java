package com.kingodogo.buildscape.mixinsupport;

import com.kingodogo.buildscape.client.renderer.PipeSpillVertexConsumer;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.FluidRenderer;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

/** Bridges the fluid renderer's layer output to the outlet geometry reshaper. */
public final class PipeSpillOutput implements FluidRenderer.Output {
    private static final double OPEN_MIN = 0.127;
    private static final double OPEN_MAX = 1.0 - OPEN_MIN;

    private final FluidRenderer.Output delegate;
    private final List<PipeSpillVertexConsumer.Outlet> outlets;
    private final boolean downwardOutlet;

    private PipeSpillOutput(FluidRenderer.Output delegate,
                            List<PipeSpillVertexConsumer.Outlet> outlets) {
        this.delegate = delegate;
        this.outlets = List.copyOf(outlets);
        this.downwardOutlet = outlets.stream().anyMatch(outlet -> outlet.direction() == Direction.UP);
    }

    public static FluidRenderer.Output wrap(FluidRenderer.Output delegate, BlockAndTintGetter level,
                                            BlockPos pos, BlockState state, FluidState fluid) {
        List<PipeSpillVertexConsumer.Outlet> outlets = PipeSpillVertexConsumer.findOutlets(level, pos, state, fluid);
        return outlets.isEmpty() ? delegate : new PipeSpillOutput(delegate, outlets);
    }

    @Override
    public void put(ChunkSectionLayer layer, float x, float y, float z, BakedQuad quad, int light, int color, int overlay) {
        if (quad.direction() != Direction.UP && quad.direction() != Direction.DOWN) {
            delegate.put(layer, x, y, z, quad, light, color, overlay);
            return;
        }
        Vertex[] corners = new Vertex[4];
        for (int i = 0; i < 4; i++) {
            Vector3fc pos = quad.position(i);
            double px = pos.x();
            double pz = pos.z();
            if (pos.y() <= 0.01f || pos.y() > 1.0f
                    || (px != 0.0 && px != 1.0) || (pz != 0.0 && pz != 1.0)) {
                delegate.put(layer, x, y, z, quad, light, color, overlay);
                return;
            }
            int index = px == 0.0 ? (pz == 0.0 ? 0 : 1) : (pz == 0.0 ? 3 : 2);
            if (corners[index] != null) {
                delegate.put(layer, x, y, z, quad, light, color, overlay);
                return;
            }
            long packedUv = quad.packedUV(i);
            corners[index] = new Vertex(px, pos.y(), pz, UVPair.unpackU(packedUv), UVPair.unpackV(packedUv));
        }
        for (Vertex corner : corners) {
            if (corner == null) {
                delegate.put(layer, x, y, z, quad, light, color, overlay);
                return;
            }
        }
        boolean forward = quad.position(1).z() > quad.position(0).z();
        if (downwardOutlet) {
            emitDownwardOutlet(layer, x, y, z, quad, corners, forward, light, color, overlay);
            return;
        }
        List<Spill> spills = new ArrayList<>(outlets.size());
        TreeSet<Double> cuts = new TreeSet<>(List.of(0.0, OPEN_MIN, 0.25, 0.5, 0.75, OPEN_MAX, 1.0));
        for (PipeSpillVertexConsumer.Outlet outlet : outlets) {
            Direction direction = outlet.direction();
            double edgeX = direction == Direction.WEST ? 0.0 : direction == Direction.EAST ? 1.0 : 0.5;
            double edgeZ = direction == Direction.NORTH ? 0.0 : direction == Direction.SOUTH ? 1.0 : 0.5;
            double gap = outlet.height() - sample(corners, edgeX, edgeZ).y;
            for (double across : new double[]{OPEN_MIN, OPEN_MAX}) {
                double sideX = direction.getAxis() == Direction.Axis.X ? edgeX : across;
                double sideZ = direction.getAxis() == Direction.Axis.Z ? edgeZ : across;
                double edgeGap = outlet.height() - sample(corners, sideX, sideZ).y;
                if (Math.abs(edgeGap) > Math.abs(gap)) gap = edgeGap;
            }
            if (Math.abs(gap) <= 0.001) continue;
            double length = Math.min(0.875, Math.max(0.25, Math.abs(gap) * 2.0));
            spills.add(new Spill(outlet, length));
            cuts.add(length);
            cuts.add(1.0 - length);
        }
        if (spills.isEmpty()) {
            delegate.put(layer, x, y, z, quad, light, color, overlay);
            return;
        }
        Double[] grid = cuts.toArray(Double[]::new);
        for (int ix = 0; ix < grid.length - 1; ix++) {
            for (int iz = 0; iz < grid.length - 1; iz++) {
                Vertex nw = raised(corners, spills, grid[ix], grid[iz]);
                Vertex sw = raised(corners, spills, grid[ix], grid[iz + 1]);
                Vertex se = raised(corners, spills, grid[ix + 1], grid[iz + 1]);
                Vertex ne = raised(corners, spills, grid[ix + 1], grid[iz]);
                emitQuad(layer, x, y, z, quad, nw, forward ? sw : ne, se, forward ? ne : sw, light, color, overlay);
            }
        }
    }

    private void emitDownwardOutlet(ChunkSectionLayer layer, float x, float y, float z, BakedQuad template,
                                    Vertex[] corners, boolean forward, int light, int color, int overlay) {
        Vertex[] neck = new Vertex[4];
        for (int i = 0; i < 4; i++) {
            double px = i < 2 ? OPEN_MIN : OPEN_MAX;
            double pz = i == 0 || i == 3 ? OPEN_MIN : OPEN_MAX;
            Vertex sampled = sample(corners, px, pz);
            neck[i] = new Vertex(sampled.x, 1.0, sampled.z, sampled.u, sampled.v);
        }
        for (int i = 0; i < 4; i++) {
            int next = (i + 1) % 4;
            emitQuad(layer, x, y, z, template,
                    neck[i], forward ? corners[i] : neck[next], corners[next], forward ? neck[next] : corners[i],
                    light, color, overlay);
        }
    }

    private void emitQuad(ChunkSectionLayer layer, float x, float y, float z, BakedQuad template,
                          Vertex v0, Vertex v1, Vertex v2, Vertex v3, int light, int color, int overlay) {
        BakedQuad reshaped = new BakedQuad(
                new Vector3f((float) v0.x, (float) v0.y, (float) v0.z),
                new Vector3f((float) v1.x, (float) v1.y, (float) v1.z),
                new Vector3f((float) v2.x, (float) v2.y, (float) v2.z),
                new Vector3f((float) v3.x, (float) v3.y, (float) v3.z),
                UVPair.pack(v0.u, v0.v),
                UVPair.pack(v1.u, v1.v),
                UVPair.pack(v2.u, v2.v),
                UVPair.pack(v3.u, v3.v),
                template.direction(),
                template.materialInfo());
        delegate.put(layer, x, y, z, reshaped, light, color, overlay);
    }

    private static Vertex raised(Vertex[] corners, List<Spill> spills, double x, double z) {
        Vertex original = sample(corners, x, z);
        double height = original.y;
        for (Spill spill : spills) {
            Direction direction = spill.outlet.direction();
            double distance = switch (direction) {
                case WEST -> x;
                case EAST -> 1.0 - x;
                case NORTH -> z;
                case SOUTH -> 1.0 - z;
                default -> 1.0;
            };
            double across = direction.getAxis() == Direction.Axis.X ? z : x;
            double widthWeight = Math.min(1.0, Math.min(across / OPEN_MIN, (1.0 - across) / OPEN_MIN));
            double alongWeight = Math.max(0.0, 1.0 - distance / spill.length);
            double edgeX = direction == Direction.WEST ? 0.0 : direction == Direction.EAST ? 1.0 : x;
            double edgeZ = direction == Direction.NORTH ? 0.0 : direction == Direction.SOUTH ? 1.0 : z;
            double edgeHeight = sample(corners, edgeX, edgeZ).y;
            double diff = spill.outlet.height() - edgeHeight;
            height += diff * widthWeight * alongWeight;
        }
        height = Math.max(0.0, Math.min(1.0, height));
        return new Vertex(original.x, height, original.z, original.u, original.v);
    }

    private static Vertex sample(Vertex[] c, double x, double z) {
        Vertex a = c[0];
        Vertex b = x <= z ? c[1] : c[3];
        Vertex d = c[2];
        double wb = Math.abs(z - x);
        double wd = Math.min(x, z);
        double wa = 1.0 - wb - wd;
        return new Vertex(x, a.y * wa + b.y * wb + d.y * wd, z,
                (float) (a.u * wa + b.u * wb + d.u * wd),
                (float) (a.v * wa + b.v * wb + d.v * wd));
    }

    private record Spill(PipeSpillVertexConsumer.Outlet outlet, double length) {}

    private record Vertex(double x, double y, double z, float u, float v) {}
}
