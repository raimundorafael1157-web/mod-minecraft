package br.modminecraft.client.geo;

import br.modminecraft.ModMinecraft;
import br.modminecraft.entity.MasterEntity;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.GsonHelper;
import org.joml.Vector3f;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;

/** Desenha um mestre com o modelo e a animação de repouso dele. O jogo refaz este objeto ao recarregar os recursos. */
public final class MasterRenderer extends MobRenderer<MasterEntity, MasterRenderer.Model> {
    /** A mesma escala do jogador. */
    private static final float SCALE = 0.9375F;
    private final ResourceLocation texture;

    public MasterRenderer(EntityRendererProvider.Context context, String name) {
        super(context, new Model(context.getResourceManager(), name), 0.5F);
        texture = new ResourceLocation(ModMinecraft.MOD_ID, "textures/entity/" + name + ".png");
    }

    @Override
    public ResourceLocation getTextureLocation(MasterEntity entity) {
        return texture;
    }

    @Override
    protected void scale(MasterEntity entity, PoseStack pose, float partialTick) {
        pose.scale(SCALE, SCALE, SCALE);
    }

    static final class Model extends EntityModel<MasterEntity> {
        private final GeoModel geometry;
        private final GeoAnimation idle;
        private float seconds;
        private float headYaw;
        private float headPitch;

        private Model(ResourceManager resources, String name) {
            geometry = GeoModel.parse(read(resources, name + ".geo.json"));
            idle = GeoAnimation.parse(read(resources, name + ".animation.json"), "animation." + name + ".idle");
        }

        private static JsonObject read(ResourceManager resources, String file) {
            try (Reader reader = resources.openAsReader(new ResourceLocation(ModMinecraft.MOD_ID, "geo/" + file))) {
                return GsonHelper.parse(reader);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }

        @Override
        public void setupAnim(MasterEntity entity, float limbSwing, float limbSwingAmount, float age, float yaw, float pitch) {
            seconds = age / 20;
            headYaw = yaw;
            headPitch = pitch;
        }

        private Vector3f rotationOf(String bone) {
            Vector3f rotation = idle.rotation(bone, seconds);
            return bone.equals("head") ? rotation.add(headPitch, headYaw, 0) : rotation;
        }

        @Override
        public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha) {
            geometry.render(pose, buffer, light, overlay, red, green, blue, alpha, this::rotationOf);
        }
    }
}
