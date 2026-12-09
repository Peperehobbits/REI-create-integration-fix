package com.peperehobbits01.rejei.compat.rei.category.animations;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllPartialModels;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.client.renderer.texture.OverlayTexture;

public class AnimatedSlicer extends AnimatedKinetics {

	private static final ResourceLocation SLICER_ID = ResourceLocation.fromNamespaceAndPath("sliceanddice", "slicer");
	private static final PartialModel SLICER_HEAD =
			PartialModel.of(ResourceLocation.fromNamespaceAndPath("sliceanddice", "block/slicer/head"));
	private final boolean basin;
	private ItemStack heldTool = ItemStack.EMPTY;

	public AnimatedSlicer(boolean basin) {
		this.basin = basin;
	}

	public void setTool(Ingredient tool) {
		ItemStack[] stacks = tool.getItems();
		heldTool = stacks.length == 0 ? ItemStack.EMPTY : stacks[0].copy();
	}

	@Override
	public void draw(GuiGraphics graphics, int xOffset, int yOffset) {
		Block slicer = BuiltInRegistries.BLOCK.get(SLICER_ID);
		if (slicer == Blocks.AIR)
			throw new IllegalStateException("Missing Slice & Dice slicer block");

		PoseStack poseStack = graphics.pose();
		poseStack.pushPose();
		poseStack.translate(xOffset, yOffset, 200);
		poseStack.mulPose(Axis.XP.rotationDegrees(-15.5f));
		poseStack.mulPose(Axis.YP.rotationDegrees(22.5f));

		int scale = basin ? 21 : 24;
		blockElement(cogwheel())
				.rotateBlock(0, getCurrentAngle() * 2, 0)
				.atLocal(0, 0, 0)
				.scale(scale)
				.render(graphics);

		blockElement(slicer.defaultBlockState())
				.atLocal(0, 0, 0)
				.scale(scale)
				.render(graphics);

		float animation = (Mth.sin(AnimationTickHolder.getRenderTime() / 4f) + 1) / 5f + 0.5f;
		float angle = getCurrentAngle() * 4;
		blockElement(AllPartialModels.MECHANICAL_MIXER_POLE)
				.atLocal(0, animation, 0)
				.scale(scale)
				.render(graphics);

		blockElement(SLICER_HEAD)
				.rotateBlock(0, angle, 0)
				.atLocal(0, animation, 0)
				.scale(scale)
				.render(graphics);

		if (basin) {
			blockElement(AllBlocks.BASIN.getDefaultState())
					.atLocal(0, 1.65, 0)
					.scale(scale)
					.render(graphics);
		}

		if (!heldTool.isEmpty()) {
			poseStack.pushPose();
			float toolScale = scale * 0.7f;
			poseStack.scale(toolScale, toolScale, toolScale);
			poseStack.translate(1, animation + 0.4f, 0);

			var buffer = Minecraft.getInstance().renderBuffers().bufferSource();
			for (int index = 0; index < 4; index++) {
				poseStack.pushPose();
				poseStack.mulPose(Axis.YP.rotationDegrees(90f * index));
				poseStack.mulPose(Axis.YP.rotationDegrees(angle));
				poseStack.mulPose(Axis.ZN.rotationDegrees(20f));
				poseStack.translate(0, 0, 0.4);
				Minecraft.getInstance().getItemRenderer().renderStatic(
						heldTool,
						ItemDisplayContext.FIXED,
						15728880,
						OverlayTexture.NO_OVERLAY,
						poseStack,
						buffer,
						null,
						0
				);
				poseStack.popPose();
			}
			poseStack.popPose();
		}

		poseStack.popPose();
	}
}
