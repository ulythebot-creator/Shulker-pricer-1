package com.shulkerprice;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class PriceScreen extends Screen {
	private static final int ROWS = 5;
	private static final int SHULKER_SLOTS = 27;

	// Remembered until the game is closed
	private static Item selected;
	private static String priceText = "";
	private static boolean perStack = false;

	private final Button[] rows = new Button[ROWS];
	private final Item[] rowItems = new Item[ROWS];
	private StringWidget line1, line2, line3;
	private int left;

	public PriceScreen() {
		super(Component.literal("Shulker Price"));
	}

	@Override
	protected void init() {
		left = width / 2 - 100;
		addRenderableWidget(new StringWidget(left, 6, 200, 10, title, font));

		EditBox search = new EditBox(font, left, 18, 200, 18, Component.literal("Search item"));
		search.setHint(Component.literal("Search item..."));
		search.setResponder(this::search);
		addRenderableWidget(search);

		for (int i = 0; i < ROWS; i++) {
			final int row = i;
			rows[i] = addRenderableWidget(Button.builder(Component.empty(), b -> {
				selected = rowItems[row];
				update();
			}).bounds(left, 40 + i * 18, 200, 18).build());
		}

		EditBox price = new EditBox(font, left, 134, 200, 18, Component.literal("Price"));
		price.setHint(Component.literal("Price (e.g. 250, 1.5k, 2m)"));
		price.setValue(priceText);
		price.setResponder(text -> {
			priceText = text;
			update();
		});
		addRenderableWidget(price);

		addRenderableWidget(Button.builder(unitLabel(), b -> {
			perStack = !perStack;
			b.setMessage(unitLabel());
			update();
		}).bounds(left, 156, 200, 18).build());

		line1 = addRenderableWidget(new StringWidget(left, 180, 200, 10, Component.empty(), font));
		line2 = addRenderableWidget(new StringWidget(left, 193, 200, 10, Component.empty(), font));
		line3 = addRenderableWidget(new StringWidget(left, 206, 200, 10, Component.empty(), font));

		setInitialFocus(search);
		search("");
		update();
	}

	private static Component unitLabel() {
		return Component.literal(perStack ? "Price is: per STACK" : "Price is: per ITEM");
	}

	private void search(String text) {
		String query = text.toLowerCase(Locale.ROOT).trim();
		List<Item> found = new ArrayList<>();
		for (Item item : BuiltInRegistries.ITEM) {
			if (item == Items.AIR) continue;
			String name = new ItemStack(item).getHoverName().getString().toLowerCase(Locale.ROOT);
			if (!name.contains(query)) continue;
			// Exact matches go to the top
			if (name.equals(query)) found.add(0, item);
			else found.add(item);
		}
		for (int i = 0; i < ROWS; i++) {
			rows[i].visible = i < found.size();
			if (rows[i].visible) {
				rowItems[i] = found.get(i);
				rows[i].setMessage(new ItemStack(rowItems[i]).getHoverName());
			}
		}
	}

	private void update() {
		line2.setMessage(Component.empty());
		line3.setMessage(Component.empty());
		if (selected == null) {
			line1.setMessage(Component.literal("Pick an item above"));
			return;
		}
		String name = new ItemStack(selected).getHoverName().getString();
		if (!selected.canFitInsideContainerItems()) {
			line1.setMessage(Component.literal(name + " can't go in a shulker box"));
			return;
		}
		int stack = selected.getDefaultMaxStackSize();
		int total = stack * SHULKER_SLOTS;
		line1.setMessage(Component.literal(name + ": " + total + " per full shulker"));

		BigDecimal price = parse(priceText);
		if (price == null) {
			line2.setMessage(Component.literal("Type a price"));
			return;
		}
		BigDecimal value = price.multiply(BigDecimal.valueOf(perStack ? SHULKER_SLOTS : total));
		DecimalFormat format = new DecimalFormat("#,##0.##");
		line2.setMessage(Component.literal("Full shulker = " + format.format(value)));
		line3.setMessage(Component.literal(perStack
				? SHULKER_SLOTS + " stacks x " + format.format(price)
				: total + " items x " + format.format(price)));
	}

	private static BigDecimal parse(String text) {
		String s = text.toLowerCase(Locale.ROOT).replace(",", "").replace("$", "").trim();
		long multiplier = 1;
		if (s.endsWith("k")) multiplier = 1_000L;
		else if (s.endsWith("m")) multiplier = 1_000_000L;
		else if (s.endsWith("b")) multiplier = 1_000_000_000L;
		if (multiplier > 1) s = s.substring(0, s.length() - 1);
		// Digits with an optional decimal part; rejects "1e999999"
		if (s.length() > 15 || !s.matches("\\d+(\\.\\d*)?|\\.\\d+")) return null;
		return new BigDecimal(s).multiply(BigDecimal.valueOf(multiplier));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		// Icon of the selected item, left of the results
		if (selected != null) graphics.item(new ItemStack(selected), left - 22, 177);
	}
}
