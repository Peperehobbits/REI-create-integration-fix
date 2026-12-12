package com.peperehobbits.rejei.compat.rei.category;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import com.peperehobbits.rejei.compat.rei.EmptyBackground;
import com.peperehobbits.rejei.compat.rei.ItemIcon;
import com.peperehobbits.rejei.compat.rei.category.animations.AnimatedBlazeBurner;
import com.peperehobbits.rejei.compat.rei.category.animations.AnimatedFryer;
import com.peperehobbits.rejei.compat.rei.category.animations.AnimatedSlicer;
import com.peperehobbits.rejei.compat.rei.display.CreateDisplay;
import com.peperehobbits.rejei.util.ReiFluidConverter;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.Create;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.content.processing.recipe.HeatCondition;
import com.simibubi.create.foundation.gui.AllGuiTextures;
import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.widgets.Slot;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.entry.type.VanillaEntryTypes;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.fluids.FluidStack;

public class AddonProcessingCategory extends CreateRecipeCategory<ProcessingRecipe<?, ?>> {

	private final ResourceLocation recipeTypeId;
	private final AnimatedFryer fryer = new AnimatedFryer();
	private final AnimatedBlazeBurner heater = new AnimatedBlazeBurner();

	public AddonProcessingCategory(String categoryPath, String addonId, String titleKey, String iconItemId,
								   String recipeTypePath) {
		this(categoryPath, addonId, titleKey, ResourceLocation.fromNamespaceAndPath(addonId, iconItemId),
				ResourceLocation.fromNamespaceAndPath(addonId, recipeTypePath));
	}

	private AddonProcessingCategory(String categoryPath, String addonId, String titleKey, ResourceLocation iconId,
									ResourceLocation recipeTypeId) {
		super(info(categoryPath, addonId, titleKey, iconId, recipeTypeId));
		this.recipeTypeId = recipeTypeId;
	}

	private static Info<ProcessingRecipe<?, ?>> info(String categoryPath, String addonId, String titleKey,
													 ResourceLocation iconId, ResourceLocation recipeTypeId) {
		CategoryIdentifier<CreateDisplay<ProcessingRecipe<?, ?>>> id =
				CategoryIdentifier.of(Create.asResource(categoryPath));
		Supplier<ItemStack> icon = () -> new ItemStack(BuiltInRegistries.ITEM.get(iconId));
		List<Supplier<? extends ItemStack>> catalysts = new ArrayList<>(List.of(icon));
		if (isFryerType(recipeTypeId))
			catalysts.add(AllBlocks.BASIN::asStack);
		return new Info<>(
				id,
				Component.translatable(addonId + "." + titleKey),
				new EmptyBackground(177, isFryerType(recipeTypeId) ? 103 : isSlicerType(recipeTypeId) ? 85 : 80),
				new ItemIcon(icon),
				() -> recipes(recipeTypeId),
				catalysts,
				177,
				isFryerType(recipeTypeId) ? 103 : isSlicerType(recipeTypeId) ? 85 : 80,
				recipe -> display(recipe, id, recipeTypeId)
		);
	}

	private static boolean isSlicerType(ResourceLocation recipeTypeId) {
		return recipeTypeId.equals(ResourceLocation.fromNamespaceAndPath("sliceanddice", "cutting"));
	}

	private static boolean isFryerType(ResourceLocation recipeTypeId) {
		return recipeTypeId.equals(ResourceLocation.fromNamespaceAndPath("create_bic_bit", "deep_frying"));
	}

	@SuppressWarnings("rawtypes")
	private static List<ProcessingRecipe<?, ?>> recipes(ResourceLocation recipeTypeId) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.level == null)
			return List.of();
		if (!BuiltInRegistries.RECIPE_TYPE.containsKey(recipeTypeId))
			throw new IllegalStateException("Missing addon recipe type " + recipeTypeId);

		RecipeType type = BuiltInRegistries.RECIPE_TYPE.get(recipeTypeId);
		List<ProcessingRecipe<?, ?>> recipes = new ArrayList<>();
		for (Object holderObject : minecraft.level.getRecipeManager().getAllRecipesFor(type)) {
			RecipeHolder<?> holder = (RecipeHolder<?>) holderObject;
			if (holder.value() instanceof ProcessingRecipe<?, ?> recipe)
				recipes.add(recipe);
		}

		if (recipes.isEmpty() && recipeTypeId.getNamespace().equals("sliceanddice")) {
			for (RecipeHolder<?> holder : minecraft.level.getRecipeManager().getRecipes()) {
				if (!(holder.value() instanceof ProcessingRecipe<?, ?> recipe))
					continue;
				ResourceLocation registeredType = BuiltInRegistries.RECIPE_TYPE.getKey(recipe.getType());
				if (registeredType != null && registeredType.getNamespace().equals("sliceanddice"))
					recipes.add(recipe);
			}
		}

		return recipes;
	}

	private static CreateDisplay<ProcessingRecipe<?, ?>> display(
			ProcessingRecipe<?, ?> recipe,
			CategoryIdentifier<CreateDisplay<ProcessingRecipe<?, ?>>> id,
			ResourceLocation recipeTypeId) {
		List<EntryIngredient> inputs = new ArrayList<>();
		recipe.getIngredients().forEach(ingredient -> inputs.add(EntryIngredients.ofIngredient(ingredient)));
		if (recipeTypeId.equals(ResourceLocation.fromNamespaceAndPath("sliceanddice", "cutting")))
			inputs.add(EntryIngredients.ofIngredient(slicerTool(recipe)));
		recipe.getFluidIngredients().forEach(ingredient -> {
			List<dev.architectury.fluid.FluidStack> fluids = java.util.Arrays.stream(ingredient.ingredient().getStacks())
					.map(ReiFluidConverter::toREI)
					.toList();
			inputs.add(EntryIngredients.of(VanillaEntryTypes.FLUID, fluids));
		});

		List<EntryIngredient> outputs = new ArrayList<>();
		recipe.getRollableResults().forEach(result -> outputs.add(EntryIngredients.of(result.getStack())));
		for (FluidStack fluid : recipe.getFluidResults())
			outputs.add(EntryIngredients.of(VanillaEntryTypes.FLUID, List.of(ReiFluidConverter.toREI(fluid))));

		return new CreateDisplay<>(recipe, id, inputs, outputs);
	}

	private static Ingredient slicerTool(ProcessingRecipe<?, ?> recipe) {
		try {
			Object params = recipe.getClass().getMethod("getParams").invoke(recipe);
			Object tool = params.getClass().getMethod("getTool").invoke(params);
			if (tool instanceof Ingredient ingredient)
				return ingredient;
		} catch (ReflectiveOperationException | ClassCastException e) {
			throw new IllegalStateException("Could not read the tool ingredient from a Slice & Dice cutting recipe", e);
		}
		throw new IllegalStateException("Slice & Dice cutting recipe has no tool ingredient");
	}

	@Override
	public List<Widget> setupDisplay(CreateDisplay<ProcessingRecipe<?, ?>> display, Rectangle bounds) {
		if (isFryerType(recipeTypeId))
			return setupFryerDisplay(display, bounds);
		if (isSlicerType(recipeTypeId))
			return setupSlicerDisplay(display, bounds);

		List<Widget> widgets = new ArrayList<>();
		widgets.add(Widgets.createRecipeBase(bounds));

		int originY = bounds.y + 4;
		addSlots(widgets, display.getInputEntries(), display.getRecipe(), true, bounds.x + 17, originY + 31, 3);
		addSlots(widgets, display.getOutputEntries(), display.getRecipe(), false, bounds.x + 130, originY + 31, 2);
		widgets.add(WidgetUtil.textured(AllGuiTextures.JEI_ARROW, bounds.x + 82, originY + 35));
		return widgets;
	}

	private List<Widget> setupFryerDisplay(CreateDisplay<ProcessingRecipe<?, ?>> display, Rectangle bounds) {
		List<Widget> widgets = new ArrayList<>();
		ProcessingRecipe<?, ?> recipe = display.getRecipe();
		widgets.add(Widgets.createRecipeBase(bounds));
		widgets.add(Widgets.createDrawableWidget((graphics, mouseX, mouseY, partialTick) -> {
			var poseStack = graphics.pose();
			poseStack.pushPose();
			poseStack.translate(bounds.getX(), bounds.getY() + 4, 0);
			draw(recipe, graphics, mouseX, mouseY);
			poseStack.popPose();
		}));

		int originY = bounds.y + 4;
		List<EntryIngredient> inputs = display.getInputEntries();
		int inputOffset = inputs.size() < 3 ? (3 - inputs.size()) * 19 / 2 : 0;
		for (int index = 0; index < inputs.size(); index++) {
			addSlicerSlot(widgets, inputs.get(index),
					bounds.x + 17 + inputOffset + index % 3 * 19,
					originY + 51 - index / 3 * 19, true, null);
		}

		List<EntryIngredient> outputs = display.getOutputEntries();
		for (int index = 0; index < outputs.size(); index++) {
			int slotX = bounds.x + 142 - (outputs.size() % 2 != 0 && index == outputs.size() - 1
					? 0 : index % 2 == 0 ? 10 : -9);
			int slotY = originY + 51 - 19 * (index / 2);
			ProcessingOutput output = index < recipe.getRollableResults().size()
					? recipe.getRollableResults().get(index)
					: null;
			addSlicerSlot(widgets, outputs.get(index), slotX, slotY, false, output);
		}
		return widgets;
	}

	@Override
	public void draw(ProcessingRecipe<?, ?> recipe, GuiGraphics graphics, double mouseX, double mouseY) {
		if (!isFryerType(recipeTypeId))
			return;

		HeatCondition requiredHeat = recipe.getRequiredHeat();
		boolean noHeat = requiredHeat == HeatCondition.NONE;
		int outputCount = recipe.getRollableResults().size() + recipe.getFluidResults().size();
		int outputRows = (outputCount + 1) / 2;
		if (outputRows <= 2)
			AllGuiTextures.JEI_DOWN_ARROW.render(graphics, 136, -19 * (outputRows - 1) + 32);

		(noHeat ? AllGuiTextures.JEI_SHADOW : AllGuiTextures.JEI_LIGHT)
				.render(graphics, 81, 58 + (noHeat ? 10 : 30));
		if (!noHeat) {
			AllGuiTextures.JEI_HEAT_BAR.render(graphics, 4, 80);
			graphics.drawString(Minecraft.getInstance().font,
					com.simibubi.create.foundation.utility.CreateLang.translateDirect(requiredHeat.getTranslationKey()),
					9, 86, requiredHeat.getColor(), false);
			heater.withHeat(requiredHeat.visualizeAsBlazeBurner())
					.draw(graphics, getDisplayWidth(null) / 2 + 3, 55);
		}
		fryer.draw(graphics, getDisplayWidth(null) / 2 + 3, 34);
	}

	private List<Widget> setupSlicerDisplay(CreateDisplay<ProcessingRecipe<?, ?>> display, Rectangle bounds) {
		List<Widget> widgets = new ArrayList<>();
		ProcessingRecipe<?, ?> recipe = display.getRecipe();
		widgets.add(Widgets.createRecipeBase(bounds));
		widgets.add(WidgetUtil.textured(AllGuiTextures.JEI_SHADOW, bounds.x + 61, bounds.y + 52));
		widgets.add(WidgetUtil.textured(AllGuiTextures.JEI_LONG_ARROW, bounds.x + 52, bounds.y + 61));

		boolean needsBasin = !recipe.getFluidIngredients().isEmpty();
		AnimatedSlicer slicer = new AnimatedSlicer(needsBasin);
		slicer.setTool(slicerTool(recipe));
		slicer.setPos(new Point(bounds.x + bounds.width / 2 - 17, bounds.y + (needsBasin ? 30 : 35)));
		widgets.add(slicer);

		List<EntryIngredient> inputs = display.getInputEntries();
		int ingredientCount = recipe.getIngredients().size();
		for (int index = 0; index < ingredientCount; index++)
			addSlicerSlot(widgets, inputs.get(index), bounds.x + 27 + index * 19, bounds.y + 56, true, null);

		if (inputs.size() > ingredientCount) {
			addSlicerSlot(widgets, inputs.get(ingredientCount), bounds.x + 45, bounds.y + 17, true, null);
		}

		for (int index = ingredientCount + 1; index < inputs.size(); index++) {
			int inputIndex = index - 1;
			addSlicerSlot(widgets, inputs.get(index), bounds.x + 27 + inputIndex * 19, bounds.y + 56, true, null);
		}

		List<EntryIngredient> outputs = display.getOutputEntries();
		for (int index = 0; index < outputs.size(); index++) {
			ProcessingOutput output = index < recipe.getRollableResults().size()
					? recipe.getRollableResults().get(index)
					: null;
			addSlicerSlot(widgets, outputs.get(index), bounds.x + 131 + index * 19, bounds.y + 56, false, output);
		}
		return widgets;
	}

	private void addSlicerSlot(List<Widget> widgets, EntryIngredient ingredient, int x, int y, boolean input,
							   ProcessingOutput output) {
		Slot slot = Widgets.createSlot(new Point(x + 1, y + 1)).disableBackground();
		if (input)
			slot.markInput();
		else
			slot.markOutput();
		slot.entries(ingredient);
		if (!ingredient.isEmpty() && ingredient.get(0).getType() == VanillaEntryTypes.FLUID) {
			setFluidRenderRatio(slot);
			setFluidTooltip(slot);
		} else if (output != null) {
			addStochasticTooltip(slot, output);
		}
		AllGuiTextures background = output != null && output.getChance() != 1
				? AllGuiTextures.JEI_CHANCE_SLOT
				: AllGuiTextures.JEI_SLOT;
		widgets.add(WidgetUtil.textured(background, x, y));
		widgets.add(slot);
	}

	private void addSlots(List<Widget> widgets, List<EntryIngredient> entries, ProcessingRecipe<?, ?> recipe,
						  boolean input, int x, int y, int columns) {
		for (int index = 0; index < entries.size(); index++) {
			int slotX = x + index % columns * 19;
			int slotY = y + index / columns * 19;
			EntryIngredient ingredient = entries.get(index);
			Slot slot = Widgets.createSlot(new Point(slotX + 1, slotY + 1)).disableBackground();
			if (input)
				slot.markInput();
			else
				slot.markOutput();
			slot.entries(ingredient);
			if (!ingredient.isEmpty() && ingredient.get(0).getType() == VanillaEntryTypes.FLUID) {
				setFluidRenderRatio(slot);
				setFluidTooltip(slot);
			} else if (!input && index < recipe.getRollableResults().size()) {
				addStochasticTooltip(slot, recipe.getRollableResults().get(index));
			}
			widgets.add(WidgetUtil.textured(AllGuiTextures.JEI_SLOT, slotX, slotY));
			widgets.add(slot);
		}
	}

}
