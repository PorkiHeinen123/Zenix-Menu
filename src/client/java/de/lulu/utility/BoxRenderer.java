package de.lulu.utility;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;
import java.util.OptionalInt;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryUtil;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MappableRingBuffer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;

/**
 * Zeichnet halbtransparente Boxen DURCH Waende fuer Player ESP, Block ESP, Ancient Finder und Stash Finder.
 * Aufbau nach dem Fabric-Docs-Beispiel "Custom Render Pipeline" fuer 1.21.11.
 */
public final class BoxRenderer {
	private static final RenderPipeline FILLED_THROUGH_WALLS = RenderPipelines.register(
			RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
					.withLocation(Identifier.fromNamespaceAndPath("lulu", "pipeline/filled_box_through_walls"))
					.withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
					.build());

	private static final ByteBufferBuilder ALLOCATOR = new ByteBufferBuilder(RenderType.SMALL_BUFFER_SIZE);
	private static final Vector4f COLOR_MODULATOR = new Vector4f(1f, 1f, 1f, 1f);
	private static final Vector3f MODEL_OFFSET = new Vector3f();
	private static final Matrix4f TEXTURE_MATRIX = new Matrix4f();
	private static final int MAX_BOXES = 4000;

	private static MappableRingBuffer vertexBuffer;

	private record Entry(AABB box, float r, float g, float b) {}

	private BoxRenderer() {}

	public static void init() {
		WorldRenderEvents.BEFORE_TRANSLUCENT.register(BoxRenderer::onRender);
	}

	private static void onRender(WorldRenderContext context) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null) {
			return;
		}

		List<Entry> entries = new ArrayList<>();

		if (Settings.playerEsp) {
			for (AbstractClientPlayer p : mc.level.players()) {
				if (p != mc.player) {
					entries.add(new Entry(p.getBoundingBox(), 1f, 0.15f, 0.15f));
				}
			}
		}
		if (Settings.blockEsp) {
			for (BlockPos pos : Finder.espBlocks) {
				entries.add(new Entry(new AABB(pos), 0.1f, 1f, 0.2f));
			}
		}
		if (Settings.ancientFinder) {
			for (BlockPos pos : Finder.ancientDebris) {
				entries.add(new Entry(new AABB(pos), 1f, 0.55f, 0f));
			}
		}
		if (Settings.stashFinder) {
			for (BlockPos pos : Finder.stashes) {
				entries.add(new Entry(new AABB(pos), 0.8f, 0.2f, 1f));
			}
		}

		if (entries.isEmpty()) {
			return;
		}
		if (entries.size() > MAX_BOXES) {
			entries = entries.subList(0, MAX_BOXES);
		}

		PoseStack matrices = context.matrices();
		Vec3 camera = context.worldState().cameraRenderState.pos;

		matrices.pushPose();
		matrices.translate(-camera.x, -camera.y, -camera.z);

		BufferBuilder buffer = new BufferBuilder(ALLOCATOR, FILLED_THROUGH_WALLS.getVertexFormatMode(),
				FILLED_THROUGH_WALLS.getVertexFormat());

		Matrix4fc pose = matrices.last().pose();
		for (Entry e : entries) {
			AABB b = e.box();
			addBox(pose, buffer, (float) b.minX, (float) b.minY, (float) b.minZ,
					(float) b.maxX, (float) b.maxY, (float) b.maxZ, e.r(), e.g(), e.b(), 0.4f);
		}

		matrices.popPose();

		drawThroughWalls(mc, buffer);
	}

	private static void addBox(Matrix4fc m, BufferBuilder buffer, float minX, float minY, float minZ,
			float maxX, float maxY, float maxZ, float r, float g, float b, float a) {
		// Front
		buffer.addVertex(m, minX, minY, maxZ).setColor(r, g, b, a);
		buffer.addVertex(m, maxX, minY, maxZ).setColor(r, g, b, a);
		buffer.addVertex(m, maxX, maxY, maxZ).setColor(r, g, b, a);
		buffer.addVertex(m, minX, maxY, maxZ).setColor(r, g, b, a);
		// Back
		buffer.addVertex(m, maxX, minY, minZ).setColor(r, g, b, a);
		buffer.addVertex(m, minX, minY, minZ).setColor(r, g, b, a);
		buffer.addVertex(m, minX, maxY, minZ).setColor(r, g, b, a);
		buffer.addVertex(m, maxX, maxY, minZ).setColor(r, g, b, a);
		// Left
		buffer.addVertex(m, minX, minY, minZ).setColor(r, g, b, a);
		buffer.addVertex(m, minX, minY, maxZ).setColor(r, g, b, a);
		buffer.addVertex(m, minX, maxY, maxZ).setColor(r, g, b, a);
		buffer.addVertex(m, minX, maxY, minZ).setColor(r, g, b, a);
		// Right
		buffer.addVertex(m, maxX, minY, maxZ).setColor(r, g, b, a);
		buffer.addVertex(m, maxX, minY, minZ).setColor(r, g, b, a);
		buffer.addVertex(m, maxX, maxY, minZ).setColor(r, g, b, a);
		buffer.addVertex(m, maxX, maxY, maxZ).setColor(r, g, b, a);
		// Top
		buffer.addVertex(m, minX, maxY, maxZ).setColor(r, g, b, a);
		buffer.addVertex(m, maxX, maxY, maxZ).setColor(r, g, b, a);
		buffer.addVertex(m, maxX, maxY, minZ).setColor(r, g, b, a);
		buffer.addVertex(m, minX, maxY, minZ).setColor(r, g, b, a);
		// Bottom
		buffer.addVertex(m, minX, minY, minZ).setColor(r, g, b, a);
		buffer.addVertex(m, maxX, minY, minZ).setColor(r, g, b, a);
		buffer.addVertex(m, maxX, minY, maxZ).setColor(r, g, b, a);
		buffer.addVertex(m, minX, minY, maxZ).setColor(r, g, b, a);
	}

	private static void drawThroughWalls(Minecraft client, BufferBuilder buffer) {
		MeshData builtBuffer = buffer.buildOrThrow();
		MeshData.DrawState drawParameters = builtBuffer.drawState();
		VertexFormat format = drawParameters.format();

		GpuBuffer vertices = upload(drawParameters, format, builtBuffer);
		draw(client, FILLED_THROUGH_WALLS, builtBuffer, drawParameters, vertices, format);

		vertexBuffer.rotate();
	}

	private static GpuBuffer upload(MeshData.DrawState drawParameters, VertexFormat format, MeshData builtBuffer) {
		int vertexBufferSize = drawParameters.vertexCount() * format.getVertexSize();

		if (vertexBuffer == null || vertexBuffer.size() < vertexBufferSize) {
			if (vertexBuffer != null) {
				vertexBuffer.close();
			}
			vertexBuffer = new MappableRingBuffer(() -> "lulu box pipeline",
					GpuBuffer.USAGE_VERTEX | GpuBuffer.USAGE_MAP_WRITE, vertexBufferSize);
		}

		CommandEncoder commandEncoder = RenderSystem.getDevice().createCommandEncoder();

		try (GpuBuffer.MappedView mappedView = commandEncoder.mapBuffer(
				vertexBuffer.currentBuffer().slice(0, builtBuffer.vertexBuffer().remaining()), false, true)) {
			MemoryUtil.memCopy(builtBuffer.vertexBuffer(), mappedView.data());
		}

		return vertexBuffer.currentBuffer();
	}

	private static void draw(Minecraft client, RenderPipeline pipeline, MeshData builtBuffer,
			MeshData.DrawState drawParameters, GpuBuffer vertices, VertexFormat format) {
		GpuBuffer indices;
		VertexFormat.IndexType indexType;

		if (pipeline.getVertexFormatMode() == VertexFormat.Mode.QUADS) {
			builtBuffer.sortQuads(ALLOCATOR, RenderSystem.getProjectionType().vertexSorting());
			indices = pipeline.getVertexFormat().uploadImmediateIndexBuffer(builtBuffer.indexBuffer());
			indexType = builtBuffer.drawState().indexType();
		} else {
			RenderSystem.AutoStorageIndexBuffer shapeIndexBuffer = RenderSystem.getSequentialBuffer(pipeline.getVertexFormatMode());
			indices = shapeIndexBuffer.getBuffer(drawParameters.indexCount());
			indexType = shapeIndexBuffer.type();
		}

		GpuBufferSlice dynamicTransforms = RenderSystem.getDynamicUniforms()
				.writeTransform(RenderSystem.getModelViewMatrix(), COLOR_MODULATOR, MODEL_OFFSET, TEXTURE_MATRIX);

		try (RenderPass renderPass = RenderSystem.getDevice()
				.createCommandEncoder()
				.createRenderPass(() -> "lulu box pipeline rendering",
						client.getMainRenderTarget().getColorTextureView(), OptionalInt.empty(),
						client.getMainRenderTarget().getDepthTextureView(), OptionalDouble.empty())) {
			renderPass.setPipeline(pipeline);

			RenderSystem.bindDefaultUniforms(renderPass);
			renderPass.setUniform("DynamicTransforms", dynamicTransforms);

			renderPass.setVertexBuffer(0, vertices);
			renderPass.setIndexBuffer(indices, indexType);

			renderPass.drawIndexed(0 / format.getVertexSize(), 0, drawParameters.indexCount(), 1);
		}

		builtBuffer.close();
	}
}
