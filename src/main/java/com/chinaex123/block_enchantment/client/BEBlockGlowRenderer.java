package com.chinaex123.block_enchantment.client;

import com.chinaex123.block_enchantment.network.BEGlowClientCache;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class BEBlockGlowRenderer {
    private static final RenderType BLOCK_GLINT = RenderType.create(
            "block_enchantment_block_glint",
            DefaultVertexFormat.POSITION_TEX,
            VertexFormat.Mode.QUADS,
            1536,
            RenderType.CompositeState.builder()
                    .setShaderState(RenderStateShard.RENDERTYPE_GLINT_SHADER)
                    .setTextureState(new RenderStateShard.TextureStateShard(ItemRenderer.ENCHANTED_GLINT_ITEM, true, false))
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setDepthTestState(RenderStateShard.LEQUAL_DEPTH_TEST)
                    .setTransparencyState(RenderStateShard.GLINT_TRANSPARENCY)
                    .setTexturingState(RenderStateShard.GLINT_TEXTURING)
                    .setLayeringState(RenderStateShard.VIEW_OFFSET_Z_LAYERING)
                    .createCompositeState(false));

    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        Set<BlockPos> positions = BEGlowClientCache.get(minecraft.level.dimension());
        if (positions.isEmpty()) {
            return;
        }

        MultiBufferSource.BufferSource bufferSource = minecraft.renderBuffers().bufferSource();
        VertexConsumer consumer = bufferSource.getBuffer(BLOCK_GLINT);
        PoseStack poseStack = event.getPoseStack();
        Vec3 cameraPos = event.getCamera().getPosition();
        RandomSource random = RandomSource.create();
        boolean rendered = false;

        for (BlockPos pos : positions) {
            if (!minecraft.level.isLoaded(pos)) {
                continue;
            }
            if (!event.getFrustum().isVisible(new AABB(pos).inflate(0.25))) {
                continue;
            }
            BlockState state = minecraft.level.getBlockState(pos);
            if (state.isAir() || BEPhantomState.isHidden(pos)
                    || isDuplicateDoubleChest(minecraft.level, pos, state, positions)) {
                continue;
            }
            BakedModel model = minecraft.getBlockRenderer().getBlockModel(state);
            poseStack.pushPose();
            poseStack.translate(pos.getX() - cameraPos.x, pos.getY() - cameraPos.y, pos.getZ() - cameraPos.z);
            renderModel(poseStack.last(), consumer, state, model, minecraft.level, pos, random);
            poseStack.popPose();
            rendered = true;
        }

        if (rendered) {
            bufferSource.endBatch(BLOCK_GLINT);
        }
    }

    private static boolean isDuplicateDoubleChest(Level level, BlockPos pos, BlockState state, Set<BlockPos> positions) {
        if (!(state.getBlock() instanceof ChestBlock) || state.getValue(ChestBlock.TYPE) == ChestType.SINGLE) {
            return false;
        }
        BlockPos neighborPos = pos.relative(ChestBlock.getConnectedDirection(state));
        if (neighborPos.asLong() >= pos.asLong() || !positions.contains(neighborPos) || !level.isLoaded(neighborPos)) {
            return false;
        }
        BlockState neighborState = level.getBlockState(neighborPos);
        return neighborState.getBlock() == state.getBlock()
                && neighborState.getValue(ChestBlock.TYPE) != ChestType.SINGLE
                && neighborPos.relative(ChestBlock.getConnectedDirection(neighborState)).equals(pos);
    }

    @SuppressWarnings("deprecation")
    private static void renderModel(PoseStack.Pose pose, VertexConsumer consumer, BlockState state, BakedModel model,
                                    Level level, BlockPos pos, RandomSource random) {
        boolean hasGeometry = false;
        for (Direction direction : Direction.values()) {
            random.setSeed(42L);
            for (BakedQuad quad : model.getQuads(state, direction, random)) {
                consumer.putBulkData(pose, quad, 1.0F, 1.0F, 1.0F, 1.0F, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                hasGeometry = true;
            }
        }
        random.setSeed(42L);
        for (BakedQuad quad : model.getQuads(state, null, random)) {
            consumer.putBulkData(pose, quad, 1.0F, 1.0F, 1.0F, 1.0F, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            hasGeometry = true;
        }
        if (!hasGeometry) {
            renderShapeFallback(pose, consumer, state, level, pos);
        }
    }

    private static void renderShapeFallback(PoseStack.Pose pose, VertexConsumer consumer, BlockState state,
                                            Level level, BlockPos pos) {
        List<AABB> boxes = new ArrayList<>(state.getShape(level, pos).toAabbs());
        if (state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
            BlockPos neighborPos = pos.relative(ChestBlock.getConnectedDirection(state));
            BlockState neighborState = level.getBlockState(neighborPos);
            if (neighborState.getBlock() == state.getBlock()
                    && neighborState.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
                double offsetX = neighborPos.getX() - pos.getX();
                double offsetY = neighborPos.getY() - pos.getY();
                double offsetZ = neighborPos.getZ() - pos.getZ();
                for (AABB box : neighborState.getShape(level, neighborPos).toAabbs()) {
                    boxes.add(box.move(offsetX, offsetY, offsetZ));
                }
            }
        }
        for (AABB box : boxes) {
            renderBox(pose, consumer, box.inflate(0.002));
        }
    }

    private static void renderBox(PoseStack.Pose pose, VertexConsumer consumer, AABB box) {
        TextureAtlasSprite sprite = Minecraft.getInstance()
                .getTextureAtlas(TextureAtlas.LOCATION_BLOCKS)
                .apply(ResourceLocation.withDefaultNamespace("block/stone"));
        float u0 = sprite.getU0();
        float v0 = sprite.getV0();
        float u1 = sprite.getU1();
        float v1 = sprite.getV1();
        double x0 = box.minX;
        double y0 = box.minY;
        double z0 = box.minZ;
        double x1 = box.maxX;
        double y1 = box.maxY;
        double z1 = box.maxZ;
        addQuad(consumer, pose, u0, v0, u1, v1, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1);
        addQuad(consumer, pose, u0, v0, u1, v1, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
        addQuad(consumer, pose, u0, v0, u1, v1, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0);
        addQuad(consumer, pose, u0, v0, u1, v1, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1);
        addQuad(consumer, pose, u0, v0, u1, v1, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1);
        addQuad(consumer, pose, u0, v0, u1, v1, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0);
    }

    private static void addQuad(VertexConsumer consumer, PoseStack.Pose pose, float u0, float v0, float u1, float v1,
                                double ax, double ay, double az, double bx, double by, double bz,
                                double cx, double cy, double cz, double dx, double dy, double dz) {
        addVertex(consumer, pose, ax, ay, az, u0, v0);
        addVertex(consumer, pose, bx, by, bz, u0, v1);
        addVertex(consumer, pose, cx, cy, cz, u1, v1);
        addVertex(consumer, pose, dx, dy, dz, u1, v0);
    }

    private static void addVertex(VertexConsumer consumer, PoseStack.Pose pose,
                                  double x, double y, double z, float u, float v) {
        consumer.addVertex(pose, (float) x, (float) y, (float) z)
                .setColor(0xFFFFFFFF)
                .setUv(u, v)
                .setLight(LightTexture.FULL_BRIGHT)
                .setOverlay(OverlayTexture.NO_OVERLAY);
    }
}
