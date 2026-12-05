package de.lulu.utility;

import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;

public class LuluClient implements ClientModInitializer {
	private static KeyMapping menuKey;

	// Zustand fuer Auto D-Tap / Triple Tap
	private static int remaining = 0;   // noch auszufuehrende Place+Break-Zyklen
	private static boolean placing = true;
	private static int wait = 0;
	private static int timeout = 0;
	private static boolean armed = true; // erst nach Loslassen der Angriffstaste neu ausloesbar
	private static BlockPos base = BlockPos.ZERO;

	@Override
	public void onInitializeClient() {
		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("lulu", "main"));
		menuKey = KeyBindingHelper.registerKeyBinding(
				new KeyMapping("key.lulu.menu", InputConstants.Type.KEYSYM, InputConstants.KEY_RSHIFT, category));

		BoxRenderer.init();

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (menuKey.consumeClick()) {
				if (client.player != null && client.screen == null) {
					client.setScreen(new LuluScreen());
				}
			}
			if (client.player == null || client.level == null || client.gameMode == null) {
				remaining = 0;
				return;
			}
			Finder.tick(client);
			crystalTick(client);
		});
	}

	/**
	 * Auto D-Tap (1 Zusatzzyklus) / Triple Tap (2 Zusatzzyklen):
	 * Schlaegst du einen End-Crystal kaputt, wird auf demselben Block automatisch
	 * erneut ein Crystal gesetzt und zerstoert. Dafuer muss ein End-Crystal in der Haupthand sein.
	 */
	private static void crystalTick(Minecraft mc) {
		if (!Settings.autoDTap && !Settings.autoTripleTap) {
			remaining = 0;
			return;
		}

		boolean attackDown = mc.options.keyAttack.isDown();

		if (remaining == 0) {
			if (!attackDown) {
				armed = true;
			}
			if (attackDown && armed && mc.screen == null
					&& mc.hitResult instanceof EntityHitResult hit
					&& hit.getEntity() instanceof EndCrystal crystal) {
				armed = false;
				base = crystal.blockPosition().below();
				remaining = Settings.autoTripleTap ? 2 : 1;
				placing = true;
				wait = 2;
				timeout = 0;
			}
			return;
		}

		if (mc.screen != null) {
			remaining = 0;
			return;
		}
		if (--wait > 0) {
			return;
		}

		if (placing) {
			if (!mc.player.getMainHandItem().is(Items.END_CRYSTAL)) {
				remaining = 0;
				return;
			}
			BlockHitResult place = new BlockHitResult(Vec3.atCenterOf(base).add(0, 0.5, 0), Direction.UP, base, false);
			mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, place);
			mc.player.swing(InteractionHand.MAIN_HAND);
			placing = false;
			wait = 2;
			timeout = 0;
		} else {
			List<EndCrystal> crystals = mc.level.getEntitiesOfClass(EndCrystal.class, new AABB(base.above()));
			if (!crystals.isEmpty()) {
				mc.gameMode.attack(mc.player, crystals.get(0));
				mc.player.swing(InteractionHand.MAIN_HAND);
				remaining--;
				placing = true;
				wait = 2;
			} else if (++timeout > 8) {
				remaining = 0;
			} else {
				wait = 1;
			}
		}
	}
}
