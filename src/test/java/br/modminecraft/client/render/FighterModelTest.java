package br.modminecraft.client.render;

import br.modminecraft.combat.AttackType;
import br.modminecraft.combat.FighterState;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Medidas em pixels do modelo: y para baixo, frente em z negativo. */
class FighterModelTest {
    private final FighterModel<LivingEntity> model = new FighterModel<>(
            LayerDefinition.create(PlayerModel.createMesh(CubeDeformation.NONE, false), 64, 64).bakeRoot(), false);

    private void pose(FighterState state, AttackType attack, float ticks) {
        model.apply(FighterPose.of(state, attack, ticks, 40, 0, 0.7F), 0, 0);
    }

    private static Vector3f point(ModelPart part, float x, float y, float z) {
        PoseStack stack = new PoseStack();
        part.translateAndRotate(stack);
        return stack.last().pose().transformPosition(new Vector3f(x / 16, y / 16, z / 16)).mul(16);
    }

    @Test
    void limbsStayAttachedToTheTorso() {
        for (FighterState state : FighterState.values()) {
            for (AttackType attack : AttackType.values()) {
                for (float ticks = 0; ticks < 20; ticks += 0.5F) {
                    pose(state, attack, ticks);
                    String when = state + " " + attack + " " + ticks;
                    assertEquals(0, point(model.rightArm, 0, 0, 0).distance(point(model.body, -5, 2, 0)), 0.01, when);
                    assertEquals(0, point(model.leftArm, 0, 0, 0).distance(point(model.body, 5, 2, 0)), 0.01, when);
                    assertEquals(0, point(model.head, 0, 0, 0).distance(point(model.body, 0, 0, 0)), 0.01, when);
                    Vector3f hips = point(model.rightLeg, 0, 0, 0).add(point(model.leftLeg, 0, 0, 0)).mul(0.5F);
                    assertTrue(hips.distance(point(model.body, 0, 12, 0)) < 3, when);
                }
            }
        }
    }

    @Test
    void strikingLimbReachesForward() {
        for (AttackType attack : AttackType.values()) {
            pose(FighterState.ATTACKING, attack, attack.startup + 1);
            ModelPart limb = switch (attack) {
                case JAB -> model.leftArm;
                case CROSS, FINISHER, CHARGED -> model.rightArm;
                case KICK -> model.rightLeg;
            };
            float reach = -point(limb, 0, 10, 0).z;
            assertTrue(reach > (attack == AttackType.FINISHER ? 6 : 9), attack + " alcança " + reach);
        }
    }

    @Test
    void sleevesFollowTheArms() {
        pose(FighterState.ATTACKING, AttackType.CHARGED, 4);
        assertEquals(0, point(model.rightSleeve, 0, 10, 0).distance(point(model.rightArm, 0, 10, 0)), 0.001);
        assertEquals(0, point(model.jacket, 3, 10, 1).distance(point(model.body, 3, 10, 1)), 0.001);
        assertEquals(0, point(model.leftPants, 0, 12, 0).distance(point(model.leftLeg, 0, 12, 0)), 0.001);
    }
}
