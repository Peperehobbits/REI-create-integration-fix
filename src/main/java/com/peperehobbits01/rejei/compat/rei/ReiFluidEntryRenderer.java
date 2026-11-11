package com.peperehobbits01.rejei.compat.rei;

import dev.architectury.fluid.FluidStack;
import dev.architectury.hooks.fluid.FluidStackHooks;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.entry.renderer.EntryRenderer;
import me.shedaniel.rei.api.client.entry.renderer.ForwardingEntryRenderer;
import me.shedaniel.rei.api.common.entry.EntryStack;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Mth;

public class ReiFluidEntryRenderer extends ForwardingEntryRenderer<FluidStack> {
	public ReiFluidEntryRenderer(EntryRenderer<FluidStack> next) {
		super(next);
	}

	@Override
	public void render(EntryStack<FluidStack> entry, GuiGraphics graphics, Rectangle bounds, int mouseX, int mouseY,
					   float delta) {
		FluidStack stack = entry.getValue();
		if (stack.isEmpty())
			return;

		TextureAtlasSprite sprite = FluidStackHooks.getStillTexture(stack);
		if (sprite == null)
			return;

		int fluidHeight = Mth.ceil(bounds.height * Mth.clamp(entry.get(EntryStack.Settings.FLUID_RENDER_RATIO), 0, 1));
		if (fluidHeight == 0)
			return;

		int color = FluidStackHooks.getColor(stack);
		graphics.blit(bounds.x, bounds.y + bounds.height - fluidHeight, 0, bounds.width, fluidHeight, sprite,
				((color >> 16) & 0xFF) / 255.0F,
				((color >> 8) & 0xFF) / 255.0F,
				(color & 0xFF) / 255.0F,
				1.0F);
	}
}
