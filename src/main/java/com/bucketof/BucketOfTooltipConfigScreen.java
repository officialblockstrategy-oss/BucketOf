package com.bucketof;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import com.bucketof.OptionList.OptionRow;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Tooltip settings, with a General tab and a Per-mob tab.
 */
public class BucketOfTooltipConfigScreen extends Screen {
	private static final int TEXT_COLOR = 0xFFFFFFFF;
	private static final int HEADER_COLOR = 0xFFFFAA00;
	private static final int NOTE_COLOR = 0xFFA0A0A0;
	private static final int ROW_HEIGHT = 20;

	private final Screen parent;

	private Tab tab = Tab.GENERAL;
	private TooltipMode tooltipMode;
	private Config.General working;
	private Map<String, List<String>> workingMob;
	private final Map<String, Boolean> expandedMobs = new HashMap<>();
	private String search = "";
	private boolean enabledOnly;

	private static final String[] MOB_GROUPS = { "animals", "monsters", "bosses", "other" };

	private OptionList optionList;
	private EditBox searchBox;

	private enum Tab {
		GENERAL,
		MOB
	}

	private enum TooltipMode {
		ALWAYS("bucketof.config.tooltip.always", "always"),
		HOLD_KEY("bucketof.config.tooltip.hold_key", "hold_key"),
		NEVER("bucketof.config.tooltip.never", "never");

		private final String labelKey;
		private final String configValue;

		TooltipMode(String labelKey, String configValue) {
			this.labelKey = labelKey;
			this.configValue = configValue;
		}

		Component label() {
			return Component.translatable(labelKey);
		}

		static TooltipMode fromConfig(String value) {
			if (value == null) {
				return ALWAYS;
			}

			String lower = value.toLowerCase().trim();

			for (TooltipMode mode : values()) {
				if (mode.configValue.equals(lower)) {
					return mode;
				}
			}

			return ALWAYS;
		}
	}

	public BucketOfTooltipConfigScreen(Screen parent) {
		super(Component.translatable("bucketof.tooltip_screen.title"));
		this.parent = parent;

		Config config = Config.get();
		this.tooltipMode = TooltipMode.fromConfig(config.tooltip.mode);
		this.working = config.tooltip.general.copy();
		this.workingMob = new LinkedHashMap<>();

		if (config.tooltip.perMob != null) {
			for (Map.Entry<String, List<String>> entry : config.tooltip.perMob.entrySet()) {
				MobTooltipData.Mob mob = MobTooltipData.forEntity(entry.getKey());

				if (mob == null || entry.getValue() == null) {
					continue;
				}

				List<String> fields = new ArrayList<>();

				for (MobTooltipData.Field field : mob.fields()) {
					if (entry.getValue().contains(field.key())) {
						fields.add(field.key());
					}
				}

				if (!fields.isEmpty()) {
					this.workingMob.put(mob.key(), fields);
				}
			}
		}
	}

	@Override
	protected void init() {
		int footerY = height - 28;
		int listWidth = Math.min(340, width - 24);
		int listX = (width - listWidth) / 2;

		// The mob tooltip mode button stays at the top of both pages.
		int modeWidth = Math.min(240, width - 24);
		CycleButton<TooltipMode> modeButton = CycleButton.builder(TooltipMode::label)
				.withValues(TooltipMode.values())
				.withInitialValue(tooltipMode)
				.create((width - modeWidth) / 2, 26, modeWidth, ROW_HEIGHT,
						Component.translatable("bucketof.config.tooltip_mode"),
						(button, value) -> tooltipMode = value);
		modeButton.setTooltip(Tooltip.create(Component.translatable("bucketof.tooltip.tooltip_mode")));
		addRenderableWidget(modeButton);

		if (tab == Tab.GENERAL) {
			int listY = 68;
			int listHeight = Math.max(40, footerY - 6 - listY);
			optionList = new OptionList(minecraft, listWidth, listHeight, listY, ROW_HEIGHT);
			optionList.updateSizeAndPosition(listWidth, listHeight, listY);
			addRenderableWidget(optionList);
			refreshList();
		} else {
			int searchWidth = Math.min(220, width - 24);
			searchBox = new EditBox(font, (width - searchWidth) / 2, 66, searchWidth, ROW_HEIGHT,
					Component.translatable("bucketof.config.search_mobs"));
			searchBox.setMaxLength(64);
			searchBox.setValue(search);
			searchBox.setResponder(value -> {
				search = value;
				refreshList();
			});
			addRenderableWidget(searchBox);

			int buttonWidth = 84;
			int buttonGap = 6;
			int filterWidth = 96;
			int rowTotal = filterWidth + buttonGap + buttonWidth * 2 + buttonGap;
			int rowX = (width - rowTotal) / 2;
			Checkbox enabledOnlyBox = Checkbox.builder(Component.translatable("bucketof.config.enabled_only"), font)
					.pos(rowX, 90)
					.maxWidth(filterWidth)
					.selected(enabledOnly)
					.onValueChange((checkbox, value) -> {
						enabledOnly = value;
						scheduleRefresh();
					})
					.build();
			enabledOnlyBox.setTooltip(Tooltip.create(Component.translatable("bucketof.tooltip.enabled_only")));
			addRenderableWidget(enabledOnlyBox);
			int buttonX = rowX + filterWidth + buttonGap;
			Button allOn = Button.builder(Component.translatable("bucketof.config.all_on"), button -> setAllMatched(true))
					.bounds(buttonX, 90, buttonWidth, ROW_HEIGHT)
					.build();
			allOn.setTooltip(Tooltip.create(Component.translatable("bucketof.tooltip.all_on")));
			addRenderableWidget(allOn);
			Button allOff = Button.builder(Component.translatable("bucketof.config.all_off"), button -> setAllMatched(false))
					.bounds(buttonX + buttonWidth + buttonGap, 90, buttonWidth, ROW_HEIGHT)
					.build();
			allOff.setTooltip(Tooltip.create(Component.translatable("bucketof.tooltip.all_off")));
			addRenderableWidget(allOff);

			int listY = 116;
			int listHeight = Math.max(40, footerY - 6 - listY);
			optionList = new OptionList(minecraft, listWidth, listHeight, listY, ROW_HEIGHT);
			optionList.updateSizeAndPosition(listWidth, listHeight, listY);
			addRenderableWidget(optionList);
			refreshList();
		}

		addFooter(footerY);
	}

	private void addFooter(int footerY) {
		String leftKey = tab == Tab.GENERAL ? "bucketof.config.goto_mob" : "bucketof.config.goto_general";
		int[] widths = width >= 380 ? new int[] { 112, 70, 70 } : new int[] { 94, 60, 60 };
		int gap = 6;
		int total = widths[0] + widths[1] + widths[2] + gap * 2;
		int x = (width - total) / 2;

		addRenderableWidget(Button.builder(Component.translatable(leftKey), button -> switchTab(tab == Tab.GENERAL ? Tab.MOB : Tab.GENERAL))
				.bounds(x, footerY, widths[0], ROW_HEIGHT)
				.build());
		x += widths[0] + gap;

		addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> saveAndClose())
				.bounds(x, footerY, widths[1], ROW_HEIGHT)
				.build());
		x += widths[1] + gap;

		addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), button -> onClose())
				.bounds(x, footerY, widths[2], ROW_HEIGHT)
				.build());
	}

	private void switchTab(Tab newTab) {
		tab = newTab;
		if (minecraft != null) {
			rebuildWidgets();
		}
	}

	private void saveAndClose() {
		Config config = Config.get();
		config.tooltip.mode = tooltipMode.configValue;
		config.tooltip.general = working;
		config.tooltip.perMob = new LinkedHashMap<>();

		for (Map.Entry<String, List<String>> entry : workingMob.entrySet()) {
			if (!entry.getValue().isEmpty()) {
				config.tooltip.perMob.put(entry.getKey(), new ArrayList<>(entry.getValue()));
			}
		}

		Config.save();
		onClose();
	}

	@Override
	public void onClose() {
		if (minecraft != null) {
			minecraft.setScreen(parent);
		}
	}

	private void scheduleRefresh() {
		if (minecraft != null) {
			minecraft.execute(this::refreshList);
		}
	}

	private static String queryText(String search) {
		return search == null ? "" : search.trim().toLowerCase();
	}

	private static boolean nameMatchesSearch(MobTooltipData.Mob mob, String query) {
		return query.isEmpty()
				|| mob.name().getString().toLowerCase().contains(query)
				|| mob.key().toLowerCase().contains(query);
	}

	private static boolean fieldMatchesSearch(MobTooltipData.Mob mob, String query) {
		if (query.isEmpty() || nameMatchesSearch(mob, query)) {
			return false;
		}

		for (MobTooltipData.Field field : mob.fields()) {
			if (field.label().getString().toLowerCase().contains(query) || field.key().toLowerCase().contains(query)) {
				return true;
			}
		}

		return false;
	}

	private static boolean matchesSearch(MobTooltipData.Mob mob, String query) {
		return nameMatchesSearch(mob, query) || fieldMatchesSearch(mob, query);
	}

	private boolean visibleMob(MobTooltipData.Mob mob, String query) {
		if (!matchesSearch(mob, query)) {
			return false;
		}

		List<String> fields = workingMob.get(mob.key());
		return !enabledOnly || (fields != null && !fields.isEmpty());
	}

	private void setAllMatched(boolean on) {
		String query = queryText(search);

		for (MobTooltipData.Mob mob : MobTooltipData.MOBS) {
			if (!visibleMob(mob, query)) {
				continue;
			}

			if (on) {
				List<String> keys = new ArrayList<>();

				for (MobTooltipData.Field field : mob.fields()) {
					keys.add(field.key());
				}

				workingMob.put(mob.key(), keys);
			} else {
				workingMob.remove(mob.key());
			}
		}

		scheduleRefresh();
	}

	private void refreshList() {
		if (optionList == null) {
			return;
		}

		List<OptionRow> rows = new ArrayList<>();

		if (tab == Tab.GENERAL) {
			buildGeneralRows(rows);
		} else {
			buildMobRows(rows);
		}

		optionList.setRows(rows);
	}

	private void buildGeneralRows(List<OptionRow> rows) {
		rows.add(OptionRow.insetLabel(Component.translatable("bucketof.config.core_header"), HEADER_COLOR));

		rows.add(checkboxRow("custom_name", working.customName, 8, 300, value -> working.customName = value));
		rows.add(checkboxRow("health", working.health, 8, 300, value -> working.health = value));
		rows.add(checkboxRow("age", working.age, 8, 300, value -> working.age = value));
		rows.add(checkboxRow("villager_profession", working.villagerProfession, 8, 300, value -> working.villagerProfession = value));
		rows.add(checkboxRow("equipment", working.equipment, 8, 316, value -> working.equipment = value));
		rows.add(checkboxRow("effects", working.effects, 8, 300, value -> working.effects = value));
		rows.add(checkboxRow("state", working.state, 8, 316, value -> working.state = value));

		rows.add(OptionRow.gap(6));
		rows.add(OptionRow.insetLabel(Component.translatable("bucketof.config.optional_header"), HEADER_COLOR));

		rows.add(checkboxRow("hide_empty", working.hideEmpty, 8, 316, value -> working.hideEmpty = value));
		rows.add(checkboxRow("inventory", working.inventory, 8, 316, value -> working.inventory = value));
		rows.add(checkboxRow("extra_status", working.extraStatus, 8, 316, value -> working.extraStatus = value));
		rows.add(checkboxRow("raw_nbt", working.rawNbt, 8, 316, value -> working.rawNbt = value));

		rows.add(OptionRow.gap(8));
		rows.add(OptionRow.insetLabel(Component.translatable("bucketof.config.note.empty_none"), NOTE_COLOR));
		rows.add(OptionRow.insetLabel(Component.translatable("bucketof.config.note.equipment_hidden"), NOTE_COLOR));
	}

	private OptionRow checkboxRow(String optionKey, boolean selected, int offset, int maxWidth, Consumer<Boolean> onChange) {
		Checkbox box = Checkbox.builder(Component.translatable("bucketof.config.option." + optionKey), font)
				.pos(0, 0)
				.maxWidth(maxWidth)
				.selected(selected)
				.onValueChange((checkbox, value) -> onChange.accept(value))
				.build();
		box.setTooltip(Tooltip.create(Component.translatable("bucketof.tooltip.option." + optionKey)));
		return OptionRow.row(List.of(new OptionRow.Item(box, offset)));
	}

	private void buildMobRows(List<OptionRow> rows) {
		String query = queryText(search);
		boolean any = false;

		for (String group : MOB_GROUPS) {
			boolean headerAdded = false;

			for (MobTooltipData.Mob mob : MobTooltipData.MOBS) {
				if (!group.equals(MobTooltipData.groupKey(mob.key()))) {
					continue;
				}

				if (!visibleMob(mob, query)) {
					continue;
				}

				if (!headerAdded) {
					rows.add(OptionRow.insetLabel(Component.translatable("bucketof.config.group." + group), HEADER_COLOR));
					headerAdded = true;
				}

				any = true;
				boolean defaultExpanded = fieldMatchesSearch(mob, query);
				boolean expanded = expandedMobs.getOrDefault(mob.key(), defaultExpanded);
				boolean enabled = workingMob.containsKey(mob.key());
				List<String> active = workingMob.getOrDefault(mob.key(), List.of());
				boolean hasDefaultFields = false;

				for (MobTooltipData.Field field : mob.fields()) {
					if (field.defaultOn()) {
						hasDefaultFields = true;
					}
				}

				List<OptionRow.Item> items = new ArrayList<>();
				Button arrow = Button.builder(Component.literal(expanded ? "v" : ">"), button -> {
					expandedMobs.put(mob.key(), !expandedMobs.getOrDefault(mob.key(), defaultExpanded));
					scheduleRefresh();
				}).bounds(0, 0, 16, ROW_HEIGHT).build();
				items.add(new OptionRow.Item(arrow, 4));

				final boolean defaults = hasDefaultFields;
				Checkbox master = Checkbox.builder(Component.translatable("bucketof.config.mob_show_details", mob.name()), font)
						.pos(0, 0)
						.maxWidth(286)
						.selected(enabled)
						.onValueChange((checkbox, value) -> {
							if (value) {
								List<String> keys = new ArrayList<>();
								for (MobTooltipData.Field field : mob.fields()) {
									if (field.defaultOn()) {
										keys.add(field.key());
									}
								}
								workingMob.put(mob.key(), keys);
							} else {
								workingMob.remove(mob.key());
							}
							scheduleRefresh();
						})
						.build();
				master.setTooltip(Tooltip.create(Component.translatable(defaults ? "bucketof.tooltip.mob_default" : "bucketof.tooltip.mob_no_default")));
				items.add(new OptionRow.Item(master, 24));
				rows.add(OptionRow.row(items));

				if (expanded) {
					for (MobTooltipData.Field field : mob.fields()) {
						boolean fieldEnabled = active.contains(field.key());
						Checkbox fieldBox = Checkbox.builder(field.label(), font)
								.pos(0, 0)
								.maxWidth(286)
								.selected(fieldEnabled)
								.onValueChange((checkbox, value) -> {
									List<String> list = workingMob.computeIfAbsent(mob.key(), ignored -> new ArrayList<>());

									if (value) {
										if (!list.contains(field.key())) {
											list.add(field.key());
										}
									} else {
										list.remove(field.key());
									}

									if (list.isEmpty()) {
										workingMob.remove(mob.key());
									}

									scheduleRefresh();
								})
								.build();
						fieldBox.setTooltip(Tooltip.create(Component.translatable("bucketof.tooltip.mob_field." + field.key())));
						rows.add(OptionRow.row(List.of(new OptionRow.Item(fieldBox, 30))));
					}
				}
			}
		}

		if (!any) {
			rows.add(OptionRow.insetLabel(Component.translatable("bucketof.config.no_mobs"), NOTE_COLOR));
		}
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);

		graphics.drawCenteredString(font, title, width / 2, 10, TEXT_COLOR);

		if (tab == Tab.GENERAL) {
			graphics.drawCenteredString(font, Component.translatable("bucketof.config.hold_key_note"), width / 2, 52, NOTE_COLOR);
		} else {
			graphics.drawCenteredString(font, Component.translatable("bucketof.config.note.per_mob"), width / 2, 52, NOTE_COLOR);
		}
	}
}
