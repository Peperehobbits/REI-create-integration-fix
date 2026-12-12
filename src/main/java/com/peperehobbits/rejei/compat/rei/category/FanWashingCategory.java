package com.peperehobbits.rejei.compat.rei.category;

import com.peperehobbits.rejei.compat.rei.category.animations.AnimatedKinetics;
import org.jetbrains.annotations.NotNull;

import com.simibubi.create.content.kinetics.fan.processing.SplashingRecipe;

import net.createmod.catnip.gui.element.GuiGameElement;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.level.material.Fluids;

public class FanWashingCategory extends ProcessingViaFanCategory.MultiOutput<SplashingRecipe> {

	public FanWashingCategory(Info<SplashingRecipe> info) {
		super(info);
	}

	@Override
	protected void renderAttachedBlock(@NotNull GuiGraphics graphics) {
		GuiGameElement.of(Fluids.WATER)
				.scale(SCALE)
				.atLocal(0, 0, 2)
				.lighting(AnimatedKinetics.DEFAULT_LIGHTING)
				.render(graphics);
	}

}
