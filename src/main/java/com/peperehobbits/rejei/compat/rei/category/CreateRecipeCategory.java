package com.peperehobbits.rejei.compat.rei.category;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import com.peperehobbits.rejei.compat.rei.display.CreateDisplay;
import com.simibubi.create.AllFluids;
import com.simibubi.create.content.fluids.potion.PotionFluidHandler;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.foundation.gui.AllGuiTextures;
import com.simibubi.create.foundation.utility.CreateLang;

import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;
import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.Renderer;
import me.shedaniel.rei.api.client.gui.widgets.Slot;
import me.shedaniel.rei.api.client.gui.widgets.Tooltip;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.registry.display.DisplayCategory;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.client.util.ClientEntryStacks;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.entry.EntryStack;
import me.shedaniel.rei.api.common.entry.type.VanillaEntryTypes;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;

public abstract class CreateRecipeCategory<T extends Recipe<?>> implements DisplayCategory<CreateDisplay<T>> {

	protected final CategoryIdentifier<CreateDisplay<T>> type;
	protected final Component title;
	protected final Renderer background;
	protected final Renderer icon;

	private final Supplier<List<T>> recipes;
	private final List<Supplier<? extends ItemStack>> catalysts;

	private final int width;
	private final int height;

	private final Function<T, ? extends CreateDisplay<T>> displayFactory;

	public CreateRecipeCategory(Info<T> info) {
		this.type = info.recipeType();
		this.title = info.title();
		this.background = info.background();
		this.icon = info.icon();
		this.recipes = info.recipes();
		this.catalysts = info.catalysts();
		this.width = info.width();
		this.height = info.height();
		this.displayFactory = info.displayFactory();
	}

	@Override
	public CategoryIdentifier<CreateDisplay<T>> getCategoryIdentifier() {
		return type;
	}

	public void registerRecipes(DisplayRegistry registry) {
		for (T recipe : recipes.get()) {
			registry.add(displayFactory.apply(recipe));
		}
	}

	public void registerCatalysts(CategoryRegistry registry) {
		catalysts.forEach(s -> registry.addWorkstations(type, EntryStack.of(VanillaEntryTypes.ITEM, s.get())));
	}

	@Override
	public Component getTitle() {
		return title;
	}

	@Override
	public int getDisplayHeight() {
		return height;
	}

	@Override
	public int getDisplayWidth(CreateDisplay<T> display) {
		return width;
	}

	@Override
	public Renderer getIcon() {
		return icon;
	}

	public static AllGuiTextures getRenderedSlot(Recipe<?> recipe, int index) {
		AllGuiTextures jeiSlot = AllGuiTextures.JEI_SLOT;
		if (!(recipe instanceof ProcessingRecipe))
			return jeiSlot;
		ProcessingRecipe<?, ?> processingRecipe = (ProcessingRecipe<?, ?>) recipe;
		List<ProcessingOutput> rollableResults = processingRecipe.getRollableResults();
		if (rollableResults.size() <= index)
			return jeiSlot;
		if (processingRecipe.getRollableResults()
				.get(index)
				.getChance() == 1)
			return jeiSlot;
		return AllGuiTextures.JEI_CHANCE_SLOT;
	}

	public static void addStochasticTooltip(Slot slot, ProcessingOutput output) {
		slot.getEntries().forEach(entryStack ->
				entryStack.tooltipProcessor((stack, tooltip) -> {
					float chance = output.getChance();
					if (chance != 1)
						tooltip.add(CreateLang.translateDirect("recipe.processing.chance", chance < 0.01 ? "<1" : (int) (chance * 100))
								.withStyle(ChatFormatting.GOLD));
					return tooltip;
				})
		);
	}

	public static Slot basicSlot(int x, int y) {
		return Widgets.createSlot(point(x, y)).disableBackground();
	}

	public static Slot basicSlot(int x, int y, Point origin) {
		return Widgets.createSlot(point(origin.getX() + x, origin.getY() + y)).disableBackground();
	}

	public static ItemStack getResultItem(Recipe<?> recipe) {
		ClientLevel level = Minecraft.getInstance().level;
		if (level == null)
			return ItemStack.EMPTY;
		return recipe.getResultItem(level.registryAccess());
	}

	public static List<FluidStack> withImprovedVisibility(List<FluidStack> stacks) {
		return stacks.stream()
				.map(CreateRecipeCategory::withImprovedVisibility)
				.collect(Collectors.toList());
	}

	public static FluidStack withImprovedVisibility(FluidStack stack) {
		FluidStack display = stack.copy();
		long displayedAmount = (long) (stack.getAmount() * .75f) + 250;
		display.setAmount((int) displayedAmount);
		return display;
	}

	public static dev.architectury.fluid.FluidStack convertToREIFluid(FluidStack stack) {
		return dev.architectury.fluid.FluidStack.create(stack.getFluid(), stack.getAmount(), stack.getComponentsPatch());
	}

	public static List<dev.architectury.fluid.FluidStack> convertToREIFluids(List<FluidStack> stacks) {
		List<dev.architectury.fluid.FluidStack> newFluids = new ArrayList<>();
		stacks.forEach(fluidStack -> newFluids.add(convertToREIFluid(fluidStack)));
		return newFluids;
	}

	public static void setFluidRenderRatio(Slot slot) {
		slot.getEntries().forEach(entryStack -> {
			dev.architectury.fluid.FluidStack stack = entryStack.castValue();
			ClientEntryStacks.setFluidRenderRatio(entryStack.cast(), stack.getAmount() / (float) 1000);
		});
	}

	public static void addFluidTooltip(List<Widget> fluidStacks, List<SizedFluidIngredient> inputs,
									   List<FluidStack> outputs) {
		addFluidTooltip(fluidStacks, inputs, outputs, -1);
	}

	public static void addFluidTooltip(List<Widget> fluidStacks, List<SizedFluidIngredient> inputs,
									   List<FluidStack> outputs, int index) {
		List<Long> amounts = new ArrayList<>();
		inputs.forEach(f -> amounts.add((long) f.amount()));
		outputs.forEach(f -> amounts.add((long) f.getAmount()));

		fluidStacks.stream().filter(widget -> widget instanceof Slot slot && slot.getCurrentEntry().getType() == VanillaEntryTypes.FLUID).forEach(widget -> {
			Slot slot = (Slot) widget;
			slot.getEntries().forEach(entryStack ->
					entryStack.tooltipProcessor((stack, tooltip) -> {
						dev.architectury.fluid.FluidStack fluidStack = stack.castValue();
						net.neoforged.neoforge.fluids.FluidStack fluid = new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.core.registries.BuiltInRegistries.FLUID.wrapAsHolder(fluidStack.getFluid()), (int) fluidStack.getAmount(), fluidStack.getPatch());
						if (fluid.getFluid()
								.isSame(AllFluids.POTION.get())) {
							Component name = fluid.getHoverName();
							if (tooltip.entries().isEmpty())
								tooltip.entries().add(0, Tooltip.entry(name));
							else
								tooltip.entries().set(0, Tooltip.entry(name));

							ArrayList<Component> potionTooltip = new ArrayList<>();
							PotionFluidHandler.addPotionTooltip(fluid, potionTooltip::add, 1);
							ArrayList<Tooltip.Entry> potionEntries = new ArrayList<>();
							potionTooltip.forEach(component -> potionEntries.add(Tooltip.entry(component)));
							tooltip.entries().addAll(2, potionEntries.stream().toList());
						}

						String amount = formatFluidAmount(amounts.get(0));
						Component text = Component.literal(amount).withStyle(ChatFormatting.GOLD);
						if (tooltip.entries().isEmpty())
							tooltip.entries().add(0, Tooltip.entry(text));
						else {
							List<Component> siblings = tooltip.entries().get(0).getAsText().getSiblings();
							siblings.add(Component.literal(" "));
							siblings.add(text);
						}
						tooltip.entries().remove(1);
						return tooltip;
					})
			);
		});
	}

	public static void setFluidTooltip(Slot slot) {
		slot.getEntries().forEach(entryStack ->
				entryStack.tooltipProcessor((stack, tooltip) -> {
					dev.architectury.fluid.FluidStack fluidStack = stack.castValue();
					net.neoforged.neoforge.fluids.FluidStack fluid = new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.core.registries.BuiltInRegistries.FLUID.wrapAsHolder(fluidStack.getFluid()), (int) fluidStack.getAmount(), fluidStack.getPatch());
					if (fluid.getFluid()
							.isSame(AllFluids.POTION.get())) {
						Component name = fluid.getHoverName();
						if (tooltip.entries().isEmpty())
							tooltip.entries().add(0, Tooltip.entry(name));
						else
							tooltip.entries().set(0, Tooltip.entry(name));

						ArrayList<Component> potionTooltip = new ArrayList<>();
						PotionFluidHandler.addPotionTooltip(fluid, potionTooltip::add, 1);
						ArrayList<Tooltip.Entry> potionEntries = new ArrayList<>();
						potionTooltip.forEach(component -> potionEntries.add(Tooltip.entry(component)));
						tooltip.entries().addAll(1, potionEntries.stream().toList());
					}

					String amount = formatFluidAmount(fluid.getAmount());
					Component text = Component.literal(amount).withStyle(ChatFormatting.GOLD);
					if (tooltip.entries().isEmpty())
						tooltip.entries().add(0, Tooltip.entry(text));
					else {
						List<Component> siblings = tooltip.entries().get(0).getAsText().getSiblings();
						siblings.add(Component.literal(" "));
						siblings.add(text);
					}
					return tooltip;
				})
		);
	}

	private static String formatFluidAmount(long amount) {
		if (amount >= 1000) {
			return (amount / 1000) + " B";
		}
		return amount + " mB";
	}

	public static Point point(int x, int y) {
		return new Point(x, y);
	}

	public void addWidgets(CreateDisplay<T> display, List<Widget> ingredients, Point origin) {

	}

	public void addWidgets(CreateDisplay<T> display, List<Widget> ingredients, Point origin, Rectangle bounds) {

	}

	@Override
	public List<Widget> setupDisplay(CreateDisplay<T> display, Rectangle bounds) {
		List<Widget> widgets = new ArrayList<>();
		widgets.add(Widgets.createRecipeBase(bounds));
		widgets.add(Widgets.createDrawableWidget((graphics, mouseX, mouseY, partialTick) -> {
			var poseStack = graphics.pose();
			poseStack.pushPose();
			poseStack.translate(bounds.getX(), bounds.getY() + 4, 0);
			draw(display.getRecipe(), graphics, mouseX, mouseY);
			draw(display.getRecipe(), display, graphics, mouseX, mouseY);
			poseStack.popPose();
		}));
		addWidgets(display, widgets, new Point(bounds.getX(), bounds.getY() + 4));
		addWidgets(display, widgets, new Point(bounds.getX(), bounds.getY() + 4), bounds);
		return widgets;
	}

	public void draw(T recipe, GuiGraphics graphics, double mouseX, double mouseY) {
	}

	public void draw(T recipe, CreateDisplay<T> display, GuiGraphics graphics, double mouseX, double mouseY) {
	}

	public record Info<T extends Recipe<?>>(CategoryIdentifier<CreateDisplay<T>> recipeType, Component title,
											Renderer background, Renderer icon, Supplier<List<T>> recipes,
											List<Supplier<? extends ItemStack>> catalysts, int width, int height,
											Function<T, ? extends CreateDisplay<T>> displayFactory) {
	}

	public interface Factory<T extends Recipe<?>> {
		CreateRecipeCategory<T> create(CreateRecipeCategory.Info<T> info);
	}
}