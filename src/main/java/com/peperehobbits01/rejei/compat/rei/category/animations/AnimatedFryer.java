package com.peperehobbits01.rejei.compat.rei.category.animations;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllPartialModels;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

public class AnimatedFryer extends AnimatedKinetics {

	private static final ResourceLocation FRYER_ID =
			ResourceLocation.fromNamespaceAndPath("create_bic_bit", "mechanical_fryer");
	private static final PartialModel FRYER_HEAD =
			PartialModel.of(ResourceLocation.fromNamespaceAndPath("create_bic_bit", "block/mechanicalfryer/head"));

	@Override
	public void draw(GuiGraphics graphics, int xOffset, int yOffset) {
		Block fryer = BuiltInRegistries.BLOCK.get(FRYER_ID);
		if (fryer == Blocks.AIR)
			throw new IllegalStateException("Missing Create: Bitterballen mechanical fryer block");

		PoseStack poseStack = graphics.pose();
		poseStack.pushPose();
		poseStack.translate(xOffset, yOffset, 200);
		poseStack.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-15.5f));
		poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(22.5f));
		int scale = 23;

		blockElement(shaft(net.minecraft.core.Direction.Axis.Z))
				.rotateBlock(0, 0, getCurrentAngle())
				.scale(scale)
				.render(graphics);

		blockElement(fryer.defaultBlockState())
				.atLocal(0, 0, 0)
				.scale(scale)
				.render(graphics);

		float animation = ((Mth.sin(AnimationTickHolder.getRenderTime() / 32f) + 1) / 5) + .5f;
		blockElement(AllPartialModels.MECHANICAL_MIXER_POLE)
				.atLocal(0, animation, 0)
				.scale(scale)
				.render(graphics);

		blockElement(FRYER_HEAD)
				.atLocal(0, animation, 0)
				.scale(scale)
				.render(graphics);

		blockElement(AllBlocks.BASIN.getDefaultState())
				.atLocal(0, 1.65, 0)
				.scale(scale)
				.render(graphics);

		poseStack.popPose();
	}
}
