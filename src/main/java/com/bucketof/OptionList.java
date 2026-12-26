package com.bucketof;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.network.chat.Component;

/**
 * Scrolling option list shared by the config screens.
 */
final class OptionList extends ContainerObjectSelectionList<OptionList.OptionRow> {
	private static final int TEXT_COLOR = 0xFFFFFFFF;
	private static final int ERROR_TEXT_COLOR = 0xFFFF5555;

	OptionList(Minecraft minecraft, int width, int height, int y, int itemHeight) {
		super(minecraft, width, height, y, itemHeight);
	}

	void setRows(List<OptionRow> rows) {
		double oldScroll = scrollAmount();
		clearEntries();

		for (OptionRow row : rows) {
			addEntry(row);
		}

		refreshScrollAmount();
		setScrollAmount(Math.min(oldScroll, maxScrollAmount()));
	}

	@Override
	public int getRowWidth() {
		return Math.max(120, getWidth() - 16);
	}

	/** Text shown in red under an edit box when its value is invalid. */
	static final class LabelRef {
		private Component text = Component.empty();

		void set(Component text) {
			this.text = text;
		}
	}

	static final class OptionRow extends ContainerObjectSelectionList.Entry<OptionRow> {
		private static final int WIDGET_HEIGHT = 20;

		record Item(AbstractWidget widget, int offset) {
		}

		private final List<Item> items;
		private final List<Component> textLines;
		private final LabelRef dynamicLabel;
		private final int textX;
		private final int textY;

		private OptionRow(List<Item> items, List<Component> textLines, LabelRef dynamicLabel, int textX, int textY) {
			this.items = items;
			this.textLines = textLines;
			this.dynamicLabel = dynamicLabel;
			this.textX = textX;
			this.textY = textY;
		}

		static OptionRow widget(AbstractWidget widget) {
			return new OptionRow(List.of(new Item(widget, 0)), List.of(), null, 0, 0);
		}

		static OptionRow row(List<Item> items) {
			return new OptionRow(items, List.of(), null, 0, 0);
		}

		static OptionRow label(Component text, int color) {
			Component colored = text.copy().withStyle(style -> style.withColor(color));
			return new OptionRow(List.of(), List.of(colored), null, 0, 3);
		}

		static OptionRow insetLabel(Component text, int color) {
			Component colored = text.copy().withStyle(style -> style.withColor(color));
			return new OptionRow(List.of(), List.of(colored), null, 8, 4);
		}

		static OptionRow dynamicLabel(LabelRef ref) {
			return new OptionRow(List.of(), List.of(), ref, 0, 2);
		}

		static OptionRow gap(int height) {
			return new OptionRow(List.of(), List.of(), null, 0, 0);
		}

		@Override
		public List<? extends GuiEventListener> children() {
			List<AbstractWidget> widgets = new ArrayList<>();

			for (Item item : items) {
				widgets.add(item.widget());
			}

			return widgets;
		}

		@Override
		public List<? extends NarratableEntry> narratables() {
			List<AbstractWidget> widgets = new ArrayList<>();

			for (Item item : items) {
				widgets.add(item.widget());
			}

			return widgets;
		}

		@Override
		public void render(GuiGraphics graphics, int index, int top, int left, int width, int height,
				int mouseX, int mouseY, boolean hovered, float partialTick) {
			for (Item item : items) {
				AbstractWidget widget = item.widget();
				widget.setX(left + item.offset());
				widget.setY(top + Math.max(0, (height - WIDGET_HEIGHT) / 2));
			}

			if (!textLines.isEmpty()) {
				Minecraft minecraft = Minecraft.getInstance();
				int y = top + textY;

				for (Component line : textLines) {
					graphics.drawString(minecraft.font, line, left + textX, y, TEXT_COLOR, false);
					y += 10;
				}
			}

			if (dynamicLabel != null && !dynamicLabel.text.getString().isEmpty()) {
				Minecraft minecraft = Minecraft.getInstance();
				graphics.drawString(minecraft.font, dynamicLabel.text, left + textX, top + textY, ERROR_TEXT_COLOR, false);
			}

			for (Item item : items) {
				item.widget().render(graphics, mouseX, mouseY, partialTick);
			}
		}
	}
}
