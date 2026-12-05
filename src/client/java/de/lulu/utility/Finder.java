package de.lulu.utility;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

/** Scannt geladene Chunks nach Bloecken und Container-Haeufungen (nur Daten, die der Server ohnehin sendet). */
public final class Finder {
	/** Bloecke fuer den Block ESP - hier nach Wunsch aendern. */
	public static final Set<Block> ESP_TARGETS = Set.of(
			Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE,
			Blocks.EMERALD_ORE, Blocks.DEEPSLATE_EMERALD_ORE,
			Blocks.SPAWNER);

	/** Ab so vielen Containern in einem Chunk gilt er als Stash. */
	private static final int STASH_THRESHOLD = 8;
	private static final int MAX_RADIUS_CHUNKS = 5;
	private static final int MAX_RESULTS = 2500;

	public static volatile List<BlockPos> ancientDebris = List.of();
	public static volatile List<BlockPos> espBlocks = List.of();
	public static volatile List<BlockPos> stashes = List.of();

	private static int cooldown = 0;

	private Finder() {}

	public static void tick(Minecraft mc) {
		boolean needBlocks = Settings.ancientFinder || Settings.blockEsp;
		if (!needBlocks) {
			ancientDebris = List.of();
			espBlocks = List.of();
		}
		if (!Settings.stashFinder) {
			stashes = List.of();
		}
		if (!needBlocks && !Settings.stashFinder) {
			return;
		}
		if (--cooldown > 0) {
			return;
		}
		cooldown = 60; // alle 3 Sekunden

		List<BlockPos> ancient = new ArrayList<>();
		List<BlockPos> esp = new ArrayList<>();
		List<BlockPos> stash = new ArrayList<>();

		int radius = Math.min(mc.options.renderDistance().get(), MAX_RADIUS_CHUNKS);
		ChunkPos center = mc.player.chunkPosition();

		for (int dx = -radius; dx <= radius; dx++) {
			for (int dz = -radius; dz <= radius; dz++) {
				int cx = center.x + dx;
				int cz = center.z + dz;
				if (!mc.level.hasChunk(cx, cz)) {
					continue;
				}
				LevelChunk chunk = mc.level.getChunk(cx, cz);
				try {
					if (Settings.stashFinder) {
						scanStash(chunk, stash);
					}
					if (needBlocks) {
						scanBlocks(chunk, ancient, esp);
					}
				} catch (RuntimeException ignored) {
					// Chunk wurde waehrend des Scans veraendert - naechster Durchlauf holt es nach.
				}
			}
		}

		ancientDebris = Settings.ancientFinder ? ancient : List.of();
		espBlocks = Settings.blockEsp ? esp : List.of();
		stashes = Settings.stashFinder ? stash : List.of();
	}

	private static void scanStash(LevelChunk chunk, List<BlockPos> out) {
		List<BlockPos> containers = new ArrayList<>();
		for (BlockEntity be : new ArrayList<>(chunk.getBlockEntities().values())) {
			if (be instanceof ChestBlockEntity || be instanceof BarrelBlockEntity
					|| be instanceof ShulkerBoxBlockEntity || be instanceof HopperBlockEntity) {
				containers.add(be.getBlockPos());
			}
		}
		if (containers.size() >= STASH_THRESHOLD && out.size() < MAX_RESULTS) {
			out.addAll(containers);
		}
	}

	private static void scanBlocks(LevelChunk chunk, List<BlockPos> ancient, List<BlockPos> esp) {
		LevelChunkSection[] sections = chunk.getSections();
		int minY = chunk.getMinY();
		int baseX = chunk.getPos().getMinBlockX();
		int baseZ = chunk.getPos().getMinBlockZ();

		for (int i = 0; i < sections.length; i++) {
			LevelChunkSection section = sections[i];
			if (section == null || section.hasOnlyAir()) {
				continue;
			}
			// Schnelle Vorpruefung ueber die Palette: ueberspringt Sections ohne Zielbloecke.
			boolean relevant = section.maybeHas(state ->
					(Settings.ancientFinder && state.is(Blocks.ANCIENT_DEBRIS))
							|| (Settings.blockEsp && ESP_TARGETS.contains(state.getBlock())));
			if (!relevant) {
				continue;
			}
			int baseY = minY + i * 16;
			for (int x = 0; x < 16; x++) {
				for (int y = 0; y < 16; y++) {
					for (int z = 0; z < 16; z++) {
						BlockState state = section.getBlockState(x, y, z);
						if (Settings.ancientFinder && state.is(Blocks.ANCIENT_DEBRIS)) {
							if (ancient.size() < MAX_RESULTS) {
								ancient.add(new BlockPos(baseX + x, baseY + y, baseZ + z));
							}
						} else if (Settings.blockEsp && ESP_TARGETS.contains(state.getBlock())) {
							if (esp.size() < MAX_RESULTS) {
								esp.add(new BlockPos(baseX + x, baseY + y, baseZ + z));
							}
						}
					}
				}
			}
		}
	}
}
