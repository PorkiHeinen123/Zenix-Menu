package de.lulu.utility;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class LuluScreen extends Screen {
	public LuluScreen() {
		super(Component.literal("Lulu Utility"));
	}

	@Override
	protected void init() {
		int x = this.width / 2 - 100;
		int y = this.height / 2 - 75;
		addToggle("Player ESP", () -> Settings.playerEsp, v -> Settings.playerEsp = v, x, y);
		addToggle("Ancient Finder", () -> Settings.ancientFinder, v -> Settings.ancientFinder = v, x, y + 24);
		addToggle("Block ESP", () -> Settings.blockEsp, v -> Settings.blockEsp = v, x, y + 48);
		addToggle("Stash Finder", () -> Settings.stashFinder, v -> Settings.stashFinder = v, x, y + 72);
		addToggle("Auto D-Tap", () -> Settings.autoDTap, v -> Settings.autoDTap = v, x, y + 96);
		addToggle("Auto Triple Tap", () -> Settings.autoTripleTap, v -> Settings.autoTripleTap = v, x, y + 120);
	}

	private void addToggle(String name, BooleanSupplier getter, Consumer<Boolean> setter, int x, int y) {
		Button button = Button.builder(label(name, getter.getAsBoolean()), btn -> {
			setter.accept(!getter.getAsBoolean());
			btn.setMessage(label(name, getter.getAsBoolean()));
		}).bounds(x, y, 200, 20).build();
		this.addRenderableWidget(button);
	}

	private static Component label(String name, boolean on) {
		return Component.literal(name + ": " + (on ? "\u00a7aAN" : "\u00a7cAUS"));
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		super.render(graphics, mouseX, mouseY, delta);
		graphics.drawString(this.font, "Lulu Utility", this.width / 2 - this.font.width("Lulu Utility") / 2,
				this.height / 2 - 75 - this.font.lineHeight - 8, 0xFFFFFFFF, true);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
