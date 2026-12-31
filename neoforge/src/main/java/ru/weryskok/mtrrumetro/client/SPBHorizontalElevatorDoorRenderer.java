package ru.weryskok.mtrrumetro.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.mtr.block.IBlock;
import org.mtr.render.BlockEntityRendererExtension;
import ru.weryskok.mtrrumetro.Constants;
import ru.weryskok.mtrrumetro.block.SPBHorizontalElevatorDoorBlock;
import ru.weryskok.mtrrumetro.block.SPBHorizontalElevatorDoorBlock.BlockEntity;

public final class SPBHorizontalElevatorDoorRenderer extends BlockEntityRendererExtension<BlockEntity> {
    private static final ModelPart DOOR = cube(36, 18, -8, -16, -8, 16, 16, 2);
    private static final ModelPart LOCK = cube(6, 6, -3, -10, -5.9F, 6, 6, 0);
    private static final ResourceLocation LOCK_TEXTURE = ResourceLocation.fromNamespaceAndPath("mtr", "textures/block/sign/door_not_in_use.png");
    private static final ResourceLocation TOP_LEFT = texture("top_left");
    private static final ResourceLocation TOP_RIGHT = texture("top_right");
    private static final ResourceLocation BOTTOM_LEFT = texture("bottom_left");
    private static final ResourceLocation BOTTOM_RIGHT = texture("bottom_right");
    private final boolean odd;

    public SPBHorizontalElevatorDoorRenderer(boolean odd) {
        this.odd = odd;
    }

    @Override
    public void render(BlockEntity entity, PoseStack poses, MultiBufferSource buffers, ClientLevel level,
                       LocalPlayer player, float tickDelta, int light, int overlay) {
        entity.tick(tickDelta);
        BlockPos pos = entity.getBlockPos();
        Direction facing = IBlock.getStatePropertySafe(level, pos, BlockStateProperties.HORIZONTAL_FACING);
        boolean right = IBlock.getStatePropertySafe(level, pos, IBlock.SIDE) == IBlock.EnumSide.RIGHT;
        boolean top = IBlock.getStatePropertySafe(level, pos, IBlock.HALF) == IBlock.DoubleBlockHalf.UPPER;
        boolean locked = top && !IBlock.getStatePropertySafe(level, pos, SPBHorizontalElevatorDoorBlock.UNLOCKED);
        double shift = Math.min(entity.getDoorValue(), 1) * (right ? -1 : 1);

        poses.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        poses.mulPose(Axis.XP.rotationDegrees(180));
        // An odd-width opening has a single block column driving two offset leaves.
        if (odd) {
            renderLeaf(poses, buffers, -0.5 - shift, !right, top, locked, light, overlay);
        }
        renderLeaf(poses, buffers, (odd ? 0.5 : 0) + shift, right, top, locked, light, overlay);
    }

    private static void renderLeaf(PoseStack poses, MultiBufferSource buffers, double x, boolean right, boolean top,
                                   boolean locked, int light, int overlay) {
        ResourceLocation texture = top ? (right ? TOP_RIGHT : TOP_LEFT) : (right ? BOTTOM_RIGHT : BOTTOM_LEFT);
        poses.pushPose();
        poses.translate(x, 0, 0);
        DOOR.render(poses, buffers.getBuffer(RenderType.entityCutoutNoCull(texture)), light, overlay);
        if (locked) {
            LOCK.render(poses, buffers.getBuffer(RenderType.entityCutoutNoCull(LOCK_TEXTURE)), light, overlay);
        }
        poses.popPose();
    }

    private static ResourceLocation texture(String suffix) {
        return Constants.id("textures/block/spb_horizontal_elevator_door_" + suffix + ".png");
    }

    private static ModelPart cube(int width, int height, float x, float y, float z, float w, float h, float d) {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("panel", CubeListBuilder.create().texOffs(0, 0).addBox(x, y, z, w, h, d), PartPose.ZERO);
        return LayerDefinition.create(mesh, width, height).bakeRoot();
    }

    @Override
    public boolean shouldRenderOffScreen(BlockEntity entity) {
        return true;
    }
}
