package com.bucketof;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.bucketof.OptionList.OptionRow;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * Mod Menu config screen. Edits a copy of the config and saves it on Done.
 * All settings are stacked in one scrolling list.
 */
public class BucketOfConfigScreen extends Screen {
	private static final int TEXT_COLOR = 0xFFFFFFFF;
	private static final int HEADER_COLOR = 0xFFFFAA00;
	private static final int LABEL_COLOR = 0xFFA0A0A0;
	private static final int NORMAL_TEXT_COLOR = 0xFFE0E0E0;
	private static final int ERROR_TEXT_COLOR = 0xFFFF5555;

	private static final int ROW_HEIGHT = 20;

	private final Screen parent;

	private boolean dispensersEnabled;
	private boolean hoppersEnabled;
	private boolean resetTooltip;

	private EditBox entityBlacklistBox;
	private EditBox dispenserBlacklistBox;
	private EditBox hopperBlacklistBox;
	private final OptionList.LabelRef entityError = new OptionList.LabelRef();
	private final OptionList.LabelRef dispenserError = new OptionList.LabelRef();
	private final OptionList.LabelRef hopperError = new OptionList.LabelRef();

	private OptionList optionList;
	private int rowWidth;

	public BucketOfConfigScreen(Screen parent) {
		super(Component.translatable("bucketof.config.title"));
		this.parent = parent;

		Config config = Config.get();
		this.dispensersEnabled = config.dispensers.enabled;
		this.hoppersEnabled = config.hoppers.enabled;
	}

	@Override
	protected void init() {
		Config config = Config.get();

		String entityText = entityBlacklistBox != null
				? entityBlacklistBox.getValue()
				: String.join(", ", config.bucketing.blacklist);
		String dispenserText = dispenserBlacklistBox != null
				? dispenserBlacklistBox.getValue()
				: String.join(", ", config.dispensers.blacklist);
		String hopperText = hopperBlacklistBox != null
				? hopperBlacklistBox.getValue()
				: String.join(", ", config.hoppers.blacklist);

		int footerY = height - 28;
		int listWidth = Math.min(340, width - 24);
		int listX = (width - listWidth) / 2;
		int listY = 34;
		int listHeight = Math.max(40, footerY - 6 - listY);
		rowWidth = Math.max(120, listWidth - 16);

		optionList = new OptionList(minecraft, listWidth, listHeight, listY, ROW_HEIGHT);
		optionList.updateSizeAndPosition(listWidth, listHeight, listX, listY);
		addRenderableWidget(optionList);

		entityBlacklistBox = new EditBox(font, 0, 0, rowWidth, ROW_HEIGHT,
				Component.translatable("bucketof.config.hint.entity_list"));
		entityBlacklistBox.setMaxLength(512);
		entityBlacklistBox.setValue(entityText);
		entityBlacklistBox.setResponder(value -> validateBox(entityBlacklistBox, "bucketof.tooltip.entity_blacklist", entityError));
		validateBox(entityBlacklistBox, "bucketof.tooltip.entity_blacklist", entityError);

		dispenserBlacklistBox = new EditBox(font, 0, 0, rowWidth, ROW_HEIGHT,
				Component.translatable("bucketof.config.hint.entity_list"));
		dispenserBlacklistBox.setMaxLength(512);
		dispenserBlacklistBox.setValue(dispenserText);
		dispenserBlacklistBox.setResponder(value -> validateBox(dispenserBlacklistBox, "bucketof.tooltip.dispenser_blacklist", dispenserError));
		validateBox(dispenserBlacklistBox, "bucketof.tooltip.dispenser_blacklist", dispenserError);

		hopperBlacklistBox = new EditBox(font, 0, 0, rowWidth, ROW_HEIGHT,
				Component.translatable("bucketof.config.hint.entity_list"));
		hopperBlacklistBox.setMaxLength(512);
		hopperBlacklistBox.setValue(hopperText);
		hopperBlacklistBox.setResponder(value -> validateBox(hopperBlacklistBox, "bucketof.tooltip.hopper_blacklist", hopperError));
		validateBox(hopperBlacklistBox, "bucketof.tooltip.hopper_blacklist", hopperError);

		refreshList();

		// Footer buttons.
		int[] widths = width >= 380 ? new int[] { 112, 70, 70 } : new int[] { 94, 60, 60 };
		int gap = 6;
		int total = widths[0] + widths[1] + widths[2] + gap * 2;
		int x = (width - total) / 2;

		Button resetButton = Button.builder(Component.translatable("bucketof.config.reset_defaults"), button -> confirmResetDefaults())
				.bounds(x, footerY, widths[0], ROW_HEIGHT)
				.build();
		resetButton.setTooltip(Tooltip.create(Component.translatable("bucketof.tooltip.reset_defaults")));
		addRenderableWidget(resetButton);
		x += widths[0] + gap;

		addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> saveAndClose())
				.bounds(x, footerY, widths[1], ROW_HEIGHT)
				.build());
		x += widths[1] + gap;

		addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), button -> onClose())
				.bounds(x, footerY, widths[2], ROW_HEIGHT)
				.build());
	}

	private void confirmResetDefaults() {
		if (minecraft == null) {
			return;
		}

		ConfirmScreen confirm = new ConfirmScreen(confirmed -> {
			minecraft.setScreenAndShow(this);

			if (confirmed) {
				resetDefaults();
			}
		}, Component.translatable("bucketof.config.reset_confirm.title"),
				Component.translatable("bucketof.config.reset_confirm.message"),
				Component.translatable("bucketof.config.reset_confirm.yes"),
				Component.translatable("bucketof.config.reset_confirm.no"));
		minecraft.setScreenAndShow(confirm);
	}

	private void resetDefaults() {
		Config.Bucketing bucketing = new Config.Bucketing();
		Config.Feature dispensers = new Config.Feature();
		Config.Feature hoppers = new Config.Feature();
		dispensersEnabled = dispensers.enabled;
		hoppersEnabled = hoppers.enabled;
		entityBlacklistBox.setValue(String.join(", ", bucketing.blacklist));
		dispenserBlacklistBox.setValue(String.join(", ", dispensers.blacklist));
		hopperBlacklistBox.setValue(String.join(", ", hoppers.blacklist));
		resetTooltip = true;
		refreshList();
	}

	private void refreshList() {
		if (optionList == null) {
			return;
		}

		List<OptionRow> rows = new ArrayList<>();

		// Tooltip entry point.
		Button tooltipButton = Button.builder(Component.translatable("bucketof.config.tooltip_settings"), button -> {
			if (minecraft != null) {
				minecraft.setScreenAndShow(new BucketOfTooltipConfigScreen(this));
			}
		})
				.bounds(0, 0, rowWidth, ROW_HEIGHT)
				.tooltip(Tooltip.create(Component.translatable("bucketof.tooltip.tooltip_settings")))
				.build();
		rows.add(OptionRow.widget(tooltipButton));

		// Bucketing.
		rows.add(OptionRow.gap(8));
		rows.add(OptionRow.label(Component.translatable("bucketof.config.entity_blacklist"), HEADER_COLOR));
		rows.add(OptionRow.widget(entityBlacklistBox));
		rows.add(OptionRow.dynamicLabel(entityError));
		rows.add(OptionRow.label(Component.translatable("bucketof.config.note.default_blocked"), LABEL_COLOR));

		// Dispensers.
		rows.add(OptionRow.gap(8));
		rows.add(OptionRow.label(Component.translatable("bucketof.config.dispensers"), HEADER_COLOR));

		CycleButton<Boolean> dispensersButton = CycleButton.onOffBuilder(dispensersEnabled)
				.create(0, 0, rowWidth, ROW_HEIGHT,
						Component.translatable("bucketof.config.dispensers_enabled"),
						(button, value) -> dispensersEnabled = value);
		dispensersButton.setTooltip(Tooltip.create(Component.translatable("bucketof.tooltip.dispensers")));
		rows.add(OptionRow.widget(dispensersButton));
		rows.add(OptionRow.label(Component.translatable("bucketof.config.blocked_ids"), LABEL_COLOR));
		rows.add(OptionRow.widget(dispenserBlacklistBox));
		rows.add(OptionRow.dynamicLabel(dispenserError));

		// Hoppers.
		rows.add(OptionRow.gap(8));
		rows.add(OptionRow.label(Component.translatable("bucketof.config.hoppers"), HEADER_COLOR));

		CycleButton<Boolean> hoppersButton = CycleButton.onOffBuilder(hoppersEnabled)
				.create(0, 0, rowWidth, ROW_HEIGHT,
						Component.translatable("bucketof.config.hoppers_enabled"),
						(button, value) -> hoppersEnabled = value);
		hoppersButton.setTooltip(Tooltip.create(Component.translatable("bucketof.tooltip.hoppers")));
		rows.add(OptionRow.widget(hoppersButton));
		rows.add(OptionRow.label(Component.translatable("bucketof.config.blocked_ids"), LABEL_COLOR));
		rows.add(OptionRow.widget(hopperBlacklistBox));
		rows.add(OptionRow.dynamicLabel(hopperError));

		optionList.setRows(rows);
	}

	private static void validateBox(EditBox box, String tipKey, OptionList.LabelRef errorRef) {
		List<String> invalid = invalidIds(box.getValue());

		if (invalid.isEmpty()) {
			box.setTextColor(NORMAL_TEXT_COLOR);
			box.setTooltip(Tooltip.create(Component.translatable(tipKey)));
			errorRef.set(Component.empty());
		} else {
			box.setTextColor(ERROR_TEXT_COLOR);
			box.setTooltip(Tooltip.create(Component.translatable("bucketof.tooltip.blacklist_invalid", String.join(", ", invalid))
					.append("\n")
					.append(Component.translatable(tipKey))));
			StringBuilder detail = new StringBuilder();

			for (int i = 0; i < invalid.size(); i++) {
				if (i > 0) {
					detail.append(", ");
				}

				detail.append(invalid.get(i));
				String suggestion = closestId(invalid.get(i));

				if (suggestion != null) {
					detail.append(Component.translatable("bucketof.config.blacklist_did_you_mean", suggestion).getString());
				}
			}

			errorRef.set(Component.translatable("bucketof.config.blacklist_error", detail.toString()));
		}
	}

	private static String closestId(String raw) {
		String id = raw.trim().toLowerCase(Locale.ROOT);

		if (!id.contains(":")) {
			id = "minecraft:" + id;
		}

		String best = null;
		int bestDistance = Integer.MAX_VALUE;

		for (Identifier key : BuiltInRegistries.ENTITY_TYPE.keySet()) {
			String candidate = key.toString();
			int distance = editDistance(id, candidate);

			if (distance < bestDistance) {
				bestDistance = distance;
				best = candidate;
			}
		}

		int limit = Math.max(1, Math.min(3, id.length() / 3));

		if (best != null && bestDistance <= limit && !best.equals(raw.trim())) {
			return best;
		}

		return null;
	}

	private static int editDistance(String a, String b) {
		int[] previous = new int[b.length() + 1];
		int[] current = new int[b.length() + 1];

		for (int j = 0; j <= b.length(); j++) {
			previous[j] = j;
		}

		for (int i = 1; i <= a.length(); i++) {
			current[0] = i;

			for (int j = 1; j <= b.length(); j++) {
				int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
				current[j] = Math.min(Math.min(current[j - 1] + 1, previous[j] + 1), previous[j - 1] + cost);
			}

			int[] swap = previous;
			previous = current;
			current = swap;
		}

		return previous[b.length()];
	}

	private static List<String> invalidIds(String value) {
		List<String> invalid = new ArrayList<>();

		for (String id : parseList(value)) {
			Identifier identifier = Identifier.tryParse(id);

			if (identifier == null || BuiltInRegistries.ENTITY_TYPE.getOptional(identifier).isEmpty()) {
				invalid.add(id);
			}
		}

		return invalid;
	}

	private void saveAndClose() {
		Config config = Config.get();
		config.dispensers.enabled = dispensersEnabled;
		config.hoppers.enabled = hoppersEnabled;
		config.bucketing.blacklist = parseList(entityBlacklistBox.getValue());
		config.dispensers.blacklist = parseList(dispenserBlacklistBox.getValue());
		config.hoppers.blacklist = parseList(hopperBlacklistBox.getValue());

		if (resetTooltip) {
			config.tooltip = new Config.TooltipSettings();
		}

		Config.save();
		onClose();
	}

	private static List<String> parseList(String value) {
		List<String> list = new ArrayList<>();

		if (value == null || value.isBlank()) {
			return list;
		}

		for (String part : value.split(",")) {
			String id = part.trim();

			if (!id.isEmpty()) {
				list.add(id);
			}
		}

		return list;
	}

	@Override
	public void onClose() {
		if (minecraft != null) {
			minecraft.setScreenAndShow(parent);
		}
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);

		graphics.drawCenteredString(font, title, width / 2, 12, TEXT_COLOR);
	}
}
