package better_end_sky.render;

import better_end_sky.Mod;
import better_end_sky.util.BackgroundInfo;
import better_end_sky.util.MHelper;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SkyRenderer.SkyElement;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;

public class EndSkyRenderer implements AutoCloseable {

    @FunctionalInterface
    interface BufferFunction {
        void make(BufferBuilder bufferBuilder, float minSize, float maxSize, int count, long seed);
    }

    public static final int COLOR = 0xff_ffffff;
    private static final Identifier NEBULA_1_LOCATION = Mod.id("textures/sky/nebula_2.png");
    private static final Identifier NEBULA_2_LOCATION = Mod.id("textures/sky/nebula_3.png");
    private static final Identifier HORIZON_LOCATION = Mod.id("textures/sky/nebula_1.png");
    private static final Identifier STARS_LOCATION = Mod.id("textures/sky/stars.png");

    @Nullable
    private TextureHandle nebula1Texture;
    @Nullable
    private TextureHandle nebula2Texture;
    @Nullable
    private TextureHandle horizonTexture;
    @Nullable
    private TextureHandle starsTexture;

    private final IndexedBuffer nebula1;
    private final IndexedBuffer nebula2;
    private final IndexedBuffer horizon;
    private final IndexedBuffer stars1;
    private final IndexedBuffer stars2;
    private final IndexedBuffer stars3;
    private final IndexedBuffer stars4;
    private final Vector3f axis1;
    private final Vector3f axis2;
    private final Vector3f axis3;
    private final Vector3f axis4;

    private final Minecraft client;

    private final RenderSystem.AutoStorageIndexBuffer quadIndices;

    public record IndexedBuffer(GpuBuffer buffer, int indexCount) { }

    public EndSkyRenderer() {
        quadIndices = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
        client = Minecraft.getInstance();
        stars1 = buildBuffer(0.1f, 0.30f, 3500, 41315, DefaultVertexFormat.POSITION, this::makeStars);
        stars2 = buildBuffer(0.1f, 0.35f, 2000, 35151, DefaultVertexFormat.POSITION, this::makeStars);
        stars3 = buildBuffer(0.4f, 1.2f, 1000, 61354, this::makeUVStars);
        stars4 = buildBuffer(0.4f, 1.2f, 1000, 61355, this::makeUVStars);
        nebula1 = buildBuffer(40, 60, 30, 11515, this::makeFarFog);
        nebula2 = buildBuffer(40, 60, 10, 14151, this::makeFarFog);
        horizon = buildBufferHorizon();

        RandomSource random = RandomSource.createThreadLocalInstance();
        axis1 = new Vector3f(random.nextFloat(), random.nextFloat(), random.nextFloat());
        axis2 = new Vector3f(random.nextFloat(), random.nextFloat(), random.nextFloat());
        axis3 = new Vector3f(random.nextFloat(), random.nextFloat(), random.nextFloat());
        axis4 = new Vector3f(random.nextFloat(), random.nextFloat(), random.nextFloat());
        axis1.normalize();
        axis2.normalize();
        axis3.normalize();
        axis4.normalize();
    }

    public void initTextures(TextureManager manager) {
        nebula1Texture = manager.getTexture(NEBULA_1_LOCATION);
        nebula2Texture = manager.getTexture(NEBULA_2_LOCATION);
        horizonTexture = manager.getTexture(HORIZON_LOCATION);
        starsTexture = manager.getTexture(STARS_LOCATION);
    }

    public void extractRenderState(Level world, EndSkyRenderState state) {
        state.time = ((world.getDefaultClockTime() + client.getDeltaTracker().getRealtimeDeltaTicks()) % 360000) * 0.000017453292f;
        state.darknessModifier = 1F - BackgroundInfo.darknessModifier;
    }

    @SuppressWarnings("DataFlowIssue")
    public void render(EndSkyRenderState state, RenderPass renderPass) {
        PoseStack matrices = new PoseStack();
        matrices.mulPose(RenderSystem.getModelViewStack());

        float time = state.time;
        float time2 = time * 2;

        float darkModifier = state.darknessModifier;
        float darkMod2 = darkModifier * 0.2f;
        float darkMod6 = darkModifier * 0.6f;

        if (darkModifier > 0) {
            matrices.pushPose();
            matrices.rotate(new Quaternionf().rotationXYZ(0, time, 0));
            renderBuffer(renderPass, matrices, horizonTexture, horizon, SkyElement.END_SKY, 0.77f, 0.31f, 0.73f, 0.7f * darkModifier);
            matrices.popPose();

            matrices.pushPose();
            matrices.rotate(new Quaternionf().rotationXYZ(0, -time, 0));
            renderBuffer(renderPass, matrices, nebula1Texture, nebula1, SkyElement.END_SKY, 0.77f, 0.31f, 0.73f, darkMod2);
            matrices.popPose();

            matrices.pushPose();
            matrices.rotate(new Quaternionf().rotationXYZ(0, time2, 0));
            renderBuffer(renderPass, matrices, nebula2Texture, nebula2, SkyElement.END_SKY, 0.77f, 0.31f, 0.73f, darkMod2);
            matrices.popPose();


            matrices.pushPose();
            matrices.rotate(new Quaternionf().setAngleAxis(time, axis3.x, axis3.y, axis3.z));
            renderBuffer(renderPass, matrices, starsTexture, stars3, SkyElement.END_SKY, 0.77f, 0.31f, 0.73f, darkMod6);
            matrices.popPose();

            matrices.pushPose();
            matrices.rotate(new Quaternionf().setAngleAxis(time2, axis4.x, axis4.y, axis4.z));
            renderBuffer(renderPass, matrices, starsTexture, stars4, SkyElement.END_SKY, 1F, 1F, 1F, darkMod6);
            matrices.popPose();

            matrices.pushPose();
            matrices.rotate(new Quaternionf().setAngleAxis(time * 3, axis1.x, axis1.y, axis1.z));
            renderBuffer(renderPass, matrices, horizonTexture, stars1, SkyElement.STARS, 1, 1, 1, darkMod6);
            matrices.popPose();

            matrices.pushPose();
            matrices.rotate(new Quaternionf().setAngleAxis(time2, axis2.x, axis2.y, axis2.z));
            renderBuffer(renderPass, matrices, horizonTexture, stars2, SkyElement.STARS, 0.95f, 0.64f, 0.93f, darkMod6);
            matrices.popPose();
        }

        BackgroundInfo.darknessModifier = 0f;
    }

    private void renderBuffer(
            RenderPass renderPass,
            PoseStack matrices,
            TextureHandle texture,
            IndexedBuffer vertexBuffer,
            SkyElement skyElement,
            float r,
            float g,
            float b,
            float a
    ) {
        GpuBuffer indexBuffer = quadIndices.getBuffer(vertexBuffer.indexCount());
        var dynamicTransforms = RenderSystem.getDynamicUniforms()
                .writeTransform(matrices.last().pose(), new Vector4f(r, g, b, a));

        renderPass.pushDebugGroup(() -> "Better End sky");
        renderPass.setPipeline(
                RenderSystem.getCompiledPipeline(RenderPipelines.sky(new RenderPipelines.SkyParameters(skyElement)), renderPass.activeSubpass())
        );
        RenderSystem.bindDefaultUniforms(renderPass);
        renderPass.setUniform("DynamicTransforms", dynamicTransforms);
        renderPass.setUniform("Sampler0", texture.textureView(), texture.sampler());
        renderPass.setVertexBuffer(0, vertexBuffer.buffer.slice());
        renderPass.setIndexBuffer(indexBuffer, quadIndices.type());
        renderPass.drawIndexed(vertexBuffer.indexCount(), 1, 0, 0, 0);
        renderPass.popDebugGroup();
    }

    private IndexedBuffer buildBuffer(
            float minSize,
            float maxSize,
            int count,
            long seed,
            VertexFormat format,
            BufferFunction fkt
    ) {
        var primitive = PrimitiveTopology.QUADS;
        IndexedBuffer buffer;
        try (ByteBufferBuilder byteBufferBuilder = new ByteBufferBuilder(primitive.primitiveLength * count * 4)) {
            BufferBuilder bufferBuilder = new BufferBuilder(byteBufferBuilder, primitive, format);
            fkt.make(bufferBuilder, minSize, maxSize, count, seed);
            try (MeshData meshData = bufferBuilder.buildOrThrow()) {
                var indices = meshData.drawState().indexCount();
                buffer = new IndexedBuffer(
                        RenderSystem.getDevice().createBuffer(() -> "Better End Sky vertex buffer", 40, meshData.vertexBuffer()),
                        indices
                );
            }
        }
        return buffer;
    }

    private IndexedBuffer buildBuffer(
            float minSize, float maxSize, int count, long seed, BufferFunction fkt
    ) {
        return buildBuffer(minSize, maxSize, count, seed, DefaultVertexFormat.POSITION_TEX_COLOR, fkt);
    }

    private IndexedBuffer buildBufferHorizon() {
        return buildBuffer(
                0, 0, 0, 0,
                (_builder, _minSize, _maxSize, _count, _seed) -> makeCylinder(_builder, 16, 50, 180)
        );

    }

    private void makeStars(BufferBuilder buffer, float minSize, float maxSize, int count, long seed) {
        RandomSource random = new LegacyRandomSource(seed);

        for (int i = 0; i < count; ++i) {
            float posX = random.nextFloat() * 2.0f - 1.0f;
            float posY = random.nextFloat() * 2.0f - 1.0f;
            float posZ = random.nextFloat() * 2.0f - 1.0f;
            float size = MHelper.randRange(minSize, maxSize, random);
            float length = posX * posX + posY * posY + posZ * posZ;

            if (length < 1.0f && length > 0.001f) {
                length = 1.0f / (float) Math.sqrt(length);
                posX *= length;
                posY *= length;
                posZ *= length;

                float px = posX * 100.0f;
                float py = posY * 100.0f;
                float pz = posZ * 100.0f;

                float angle = (float) Math.atan2(posX, posZ);
                float sin1 = (float) Math.sin(angle);
                float cos1 = (float) Math.cos(angle);
                angle = (float) Math.atan2(Math.sqrt(posX * posX + posZ * posZ), posY);
                float sin2 = (float) Math.sin(angle);
                float cos2 = (float) Math.cos(angle);
                angle = random.nextFloat() * (float) Math.PI * 2.0f;
                float sin3 = (float) Math.sin(angle);
                float cos3 = (float) Math.cos(angle);

                for (int index = 0; index < 4; ++index) {
                    float x = (float) ((index & 2) - 1) * size;
                    float y = (float) ((index + 1 & 2) - 1) * size;
                    float aa = x * cos3 - y * sin3;
                    float ab = y * cos3 + x * sin3;
                    float dy = aa * sin2 + 0.0f * cos2;
                    float ae = 0.0f * sin2 - aa * cos2;
                    float dx = ae * sin1 - ab * cos1;
                    float dz = ab * sin1 + ae * cos1;
                    buffer.addVertex(px + dx, py + dy, pz + dz).setColor(COLOR);
                }
            }
        }
    }

    private void makeUVStars(BufferBuilder buffer, float minSize, float maxSize, int count, long seed) {
        RandomSource random = new LegacyRandomSource(seed);

        for (int i = 0; i < count; ++i) {
            float posX = random.nextFloat() * 2.0f - 1.0f;
            float posY = random.nextFloat() * 2.0f - 1.0f;
            float posZ = random.nextFloat() * 2.0f - 1.0f;
            float size = MHelper.randRange(minSize, maxSize, random);
            float length = posX * posX + posY * posY + posZ * posZ;

            if (length < 1.0f && length > 0.001f) {
                length = 1.0f / (float) Math.sqrt(length);
                posX *= length;
                posY *= length;
                posZ *= length;

                float px = posX * 100.0f;
                float py = posY * 100.0f;
                float pz = posZ * 100.0f;

                float angle = (float) Math.atan2(posX, posZ);
                float sin1 = (float) Math.sin(angle);
                float cos1 = (float) Math.cos(angle);
                angle = (float) Math.atan2(Math.sqrt(posX * posX + posZ * posZ), posY);
                float sin2 = (float) Math.sin(angle);
                float cos2 = (float) Math.cos(angle);
                angle = random.nextFloat() * (float) Math.PI * 2.0f;
                float sin3 = (float) Math.sin(angle);
                float cos3 = (float) Math.cos(angle);

                float minV = random.nextInt(4) / 4F;
                for (int index = 0; index < 4; ++index) {
                    float x = (float) ((index & 2) - 1) * size;
                    float y = (float) ((index + 1 & 2) - 1) * size;
                    float aa = x * cos3 - y * sin3;
                    float ab = y * cos3 + x * sin3;
                    float dy = aa * sin2 + 0.0f * cos2;
                    float ae = 0.0f * sin2 - aa * cos2;
                    float dx = ae * sin1 - ab * cos1;
                    float dz = ab * sin1 + ae * cos1;
                    float texU = (index >> 1) & 1;
                    float texV = (((index + 1) >> 1) & 1) / 4F + minV;
                    buffer.addVertex(px + dx, py + dy, pz + dz).setUv(texU, texV).setColor(COLOR);
                }
            }
        }
    }

    private void makeFarFog(BufferBuilder buffer, float minSize, float maxSize, int count, long seed) {
        RandomSource random = new LegacyRandomSource(seed);

        for (int i = 0; i < count; ++i) {
            float posX = random.nextFloat() * 2.0f - 1.0f;
            float posY = random.nextFloat() - 0.5f;
            float posZ = random.nextFloat() * 2.0f - 1.0f;
            float size = MHelper.randRange(minSize, maxSize, random);
            float length = posX * posX + posY * posY + posZ * posZ;
            float distance = 2.0f;

            if (length < 1.0f && length > 0.001f) {
                length = distance / (float) Math.sqrt(length);
                size *= distance;
                posX *= length;
                posY *= length;
                posZ *= length;

                float px = posX * 100.0f;
                float py = posY * 100.0f;
                float pz = posZ * 100.0f;

                float angle = (float) Math.atan2(posX, posZ);
                float sin1 = (float) Math.sin(angle);
                float cos1 = (float) Math.cos(angle);
                angle = (float) Math.atan2(Math.sqrt(posX * posX + posZ * posZ), posY);
                float sin2 = (float) Math.sin(angle);
                float cos2 = (float) Math.cos(angle);
                angle = random.nextFloat() * (float) Math.PI * 2.0f;
                float sin3 = (float) Math.sin(angle);
                float cos3 = (float) Math.cos(angle);

                for (int index = 0; index < 4; ++index) {
                    float x = (float) ((index & 2) - 1) * size;
                    float y = (float) ((index + 1 & 2) - 1) * size;
                    float aa = x * cos3 - y * sin3;
                    float ab = y * cos3 + x * sin3;
                    float dy = aa * sin2 + 0.0f * cos2;
                    float ae = 0.0f * sin2 - aa * cos2;
                    float dx = ae * sin1 - ab * cos1;
                    float dz = ab * sin1 + ae * cos1;
                    float texU = (index >> 1) & 1;
                    float texV = ((index + 1) >> 1) & 1;
                    buffer.addVertex(px + dx, py + dy, pz + dz).setUv(texU, texV).setColor(COLOR);
                }
            }
        }
    }

    @SuppressWarnings("SameParameterValue")
    private void makeCylinder(BufferBuilder buffer, int segments, float height, float radius) {
        for (int i = 0; i < segments; i++) {
            float a1 = (float) i * (float) Math.PI * 2.0f / (float) segments;
            float a2 = (float) (i + 1) * (float) Math.PI * 2.0f / (float) segments;
            float px1 = (float) Math.sin(a1) * radius;
            float pz1 = (float) Math.cos(a1) * radius;
            float px2 = (float) Math.sin(a2) * radius;
            float pz2 = (float) Math.cos(a2) * radius;

            float u0 = (float) i / (float) segments;
            float u1 = (float) (i + 1) / (float) segments;

            buffer.addVertex(px1, -height, pz1).setUv(u0, 0).setColor(COLOR);
            buffer.addVertex(px1, height, pz1).setUv(u0, 1).setColor(COLOR);
            buffer.addVertex(px2, height, pz2).setUv(u1, 1).setColor(COLOR);
            buffer.addVertex(px2, -height, pz2).setUv(u1, 0).setColor(COLOR);
        }
    }

    @Override
    public void close() {
        nebula1.buffer.close();
        nebula2.buffer.close();
        horizon.buffer.close();
        stars1.buffer.close();
        stars2.buffer.close();
        stars3.buffer.close();
        stars4.buffer.close();
    }

}