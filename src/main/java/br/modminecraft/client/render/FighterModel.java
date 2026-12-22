package br.modminecraft.client.render;

import br.modminecraft.client.duel.ClientDuel;
import br.modminecraft.client.render.FighterPose.Angles;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Modelo humanoide com as poses de combate, usado pelo jogador e pelo rival durante o duelo. */
public final class FighterModel<T extends LivingEntity> extends PlayerModel<T> {
    /** Medidas do modelo, em pixels: y cresce para baixo e a frente é z negativo. */
    private static final float PIXELS = 16;
    private static final float HIP_HEIGHT = 12;
    private static final float SHOULDER_DROP = 2;
    private static final float HIP_WIDTH = 1.9F;
    private static final float LEG_LENGTH = 12;
    private static final float LEG_HALF_DEPTH = 2;
    private static final float RUNNING_LEAN = 0.9F;

    private final float shoulderWidth;

    public FighterModel(ModelPart root, boolean slim) {
        super(root, slim);
        shoulderWidth = Math.abs(leftArm.getInitialPose().x);
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        // O modelo é reaproveitado a cada quadro e o vanilla não zera tudo o que as poses mudam.
        bodyParts().forEach(ModelPart::resetPose);
        head.resetPose();
        super.setupAnim(entity, limbSwing, limbSwingAmount, age, headYaw, headPitch);
        if (ClientDuel.viewOf(entity) != null) {
            apply(FighterAnimator.pose(entity, age), Math.min(1, limbSwingAmount), FighterAnimator.forwardSpeed(entity));
        }
    }

    /** Aplica a postura sobre a caminhada vanilla, mantendo pescoço, ombros e quadril ligados ao tronco. */
    void apply(FighterPose pose, float moving, float forwardSpeed) {
        float arms = pose.freeArms() * moving;
        float legs = pose.freeLegs() * moving;
        Angles torso = pose.torso().towards(new Angles(Mth.clamp(forwardSpeed * RUNNING_LEAN, -0.1F, 0.3F), 0, 0), arms);
        blend(rightArm, pose.rightArm(), arms);
        blend(leftArm, pose.leftArm(), arms);
        blend(rightLeg, pose.rightLeg(), legs);
        blend(leftLeg, pose.leftLeg(), legs);
        body.setRotation(torso.x(), torso.y(), torso.z());
        float keepLook = 1 - pose.fall();
        head.setRotation(head.xRot * keepLook + pose.head().x(), head.yRot * keepLook + pose.head().y(), pose.head().z());

        // Quem abre as pernas abaixa o quadril até o pé mais baixo tocar o chão.
        float sink = (LEG_LENGTH - Math.max(reach(rightLeg), reach(leftLeg))) * pose.planted() * (1 - legs);
        // Agachar no movimento já conta o que as pernas abertas abaixam; saltar soma.
        float rise = pose.shift().y() * PIXELS;
        sink = rise > 0 ? sink - rise : Math.max(sink, -rise);
        // Tronco inclinado levanta uma borda da cintura; o tronco desce um pouco para não abrir uma fresta.
        float tuck = 2 * Math.abs(Mth.sin(torso.x())) + 3 * Math.abs(Mth.sin(torso.z()));
        Quaternionf turn = new Quaternionf().rotationZYX(torso.z(), torso.y(), torso.x());
        Vector3f neck = turn.transform(new Vector3f(0, -HIP_HEIGHT, 0)).add(pose.shift().x() * PIXELS, HIP_HEIGHT + sink + tuck, -pose.shift().z() * PIXELS);
        place(body, neck);
        place(head, neck);
        place(rightArm, turn.transform(new Vector3f(-shoulderWidth, SHOULDER_DROP, 0)).add(neck));
        place(leftArm, turn.transform(new Vector3f(shoulderWidth, SHOULDER_DROP, 0)).add(neck));
        Vector3f hips = new Vector3f(pose.shift().x() * PIXELS, HIP_HEIGHT + sink, -pose.shift().z() * PIXELS);
        place(rightLeg, new Vector3f(-HIP_WIDTH, 0, 0).add(hips));
        place(leftLeg, new Vector3f(HIP_WIDTH, 0, 0).add(hips));

        leftSleeve.copyFrom(leftArm);
        rightSleeve.copyFrom(rightArm);
        leftPants.copyFrom(leftLeg);
        rightPants.copyFrom(rightLeg);
        jacket.copyFrom(body);
        hat.copyFrom(head);
    }

    /** Altura que a perna alcança abaixo do quadril, contando a quina do pé. */
    private static float reach(ModelPart leg) {
        return (LEG_LENGTH * Mth.cos(leg.xRot) + LEG_HALF_DEPTH * Math.abs(Mth.sin(leg.xRot))) * Mth.cos(leg.zRot)
                + LEG_HALF_DEPTH * Math.abs(Mth.sin(leg.zRot));
    }

    private static void blend(ModelPart part, Angles pose, float walking) {
        part.setRotation(Mth.lerp(walking, pose.x(), part.xRot), Mth.lerp(walking, pose.y(), part.yRot),
                Mth.lerp(walking, pose.z(), part.zRot));
    }

    private static void place(ModelPart part, Vector3f at) {
        part.setPos(at.x, at.y, at.z);
    }
}
