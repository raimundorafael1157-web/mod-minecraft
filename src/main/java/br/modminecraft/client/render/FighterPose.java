package br.modminecraft.client.render;

import br.modminecraft.client.render.MotionClips.Clip;
import br.modminecraft.combat.AttackType;
import br.modminecraft.combat.CombatBalance;
import br.modminecraft.combat.FighterState;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Postura completa de um lutador, em radianos. Cada estado de combate vira um instante de um movimento de
 * {@link MotionClips}, e a passagem de um para outro é só interpolação.
 *
 * <p>Convenções do modelo: x negativo leva braço ou perna para a frente; no tronco, x positivo inclina para a
 * frente e y positivo recua o ombro direito.</p>
 *
 * @param fall quanto o corpo está deitado de costas, de 0 a 1
 * @param freeArms quanto os braços acompanham a corrida, de 0 a 1
 * @param freeLegs quanto as pernas acompanham a caminhada, de 0 a 1
 * @param planted quanto o pé mais baixo se apoia no chão, de 0 a 1
 * @param shift deslocamento só do desenho, em blocos: lado esquerdo, cima e frente
 */
record FighterPose(Angles torso, Angles head, Angles rightArm, Angles leftArm, Angles rightLeg, Angles leftLeg,
                   float fall, float freeArms, float freeLegs, float planted, Angles shift) {
    record Angles(float x, float y, float z) {
        static final Angles ZERO = new Angles(0, 0, 0);

        Angles plus(float dx, float dy, float dz) {
            return new Angles(x + dx, y + dy, z + dz);
        }

        Angles towards(Angles to, float p) {
            return new Angles(Mth.lerp(p, x, to.x), Mth.lerp(p, y, to.y), Mth.lerp(p, z, to.z));
        }

        /** Ângulos na ordem em que o Minecraft gira uma peça do modelo. */
        private static Angles of(Quaternionf turn) {
            Vector3f angles = turn.getEulerAnglesZYX(new Vector3f());
            return new Angles(angles.x, angles.y, angles.z);
        }
    }

    private static final Clip GUARD_IDLE = MotionClips.get("guarda");
    private static final Clip CHARGED = MotionClips.get("carregado");
    private static final Clip BLOCK = MotionClips.get("defesa");
    private static final Clip DODGE = MotionClips.get("esquiva");
    private static final Clip RECOIL = MotionClips.get("recuo");
    private static final Clip LAUNCHED = MotionClips.get("lancado");
    private static final Clip WALL = MotionClips.get("parede");
    private static final Clip LANDING = MotionClips.get("queda");

    /** Instante de {@code carregado} em que o braço já está todo recolhido. */
    private static final int WOUND_UP = 11;
    /** Instante de {@code lancado} em que o corpo ainda voa, antes de se recompor. */
    private static final int STILL_FLYING = 12;
    /** Instante de {@code defesa} em que os braços estão fechados. */
    private static final int ARMS_CLOSED = 5;
    private static final int GUARD_OPENING_TICKS = 5;
    private static final int RECOIL_TICKS = 13;
    /** Depois do arremesso o nocauteado assenta no chão. */
    private static final int LANDING_TICKS = 4;
    static final int WALL_TICKS = WALL.ticks();
    static final int BLOCK_KICK_TICKS = 4;
    static final int LANDED_TICKS = LANDING.ticks() - LANDING.sync();

    private static final float HEAD_FOLLOW = 0.3F;
    private static final float LEG_SPREAD = 7 * Mth.DEG_TO_RAD;

    private static final FighterPose GUARD_OPENED = standing(a(-0.4F, 0, 0), a(-0.4F, 0, 0),
            a(-2.6F, 0, -0.7F), a(-2.6F, 0, 0.7F), a(0.35F, 0, 0), a(-0.35F, 0, 0));
    private static final FighterPose DAZED = standing(a(0.5F, 0, 0), a(0.45F, 0, 0),
            a(-0.1F, 0, 0.12F), a(-0.1F, 0, -0.12F), a(0.1F, 0.2F, 0.22F), a(-0.1F, -0.2F, -0.22F));
    private static final FighterPose LYING = new FighterPose(Angles.ZERO, a(0.2F, 0.4F, 0),
            a(0, 0, 1.25F), a(0, 0, -0.8F), a(0, 0, 0.3F), a(-0.12F, 0, -0.12F), 1, 0, 0, 0, Angles.ZERO);

    /**
     * @param ticks tempo no estado, já com a fração do quadro
     * @param age tempo contínuo da entidade, para respiração e tremor
     * @param forward velocidade para a frente e {@code right} para a direita, em blocos por tick
     */
    static FighterPose of(FighterState state, AttackType attack, float ticks, float age, float forward, float right) {
        return switch (state) {
            case IDLE -> clip(GUARD_IDLE.at(age % GUARD_IDLE.ticks())).free(1, 1);
            case CHARGING -> clip(CHARGED.at(WOUND_UP * Math.min(1, ticks / CombatBalance.CHARGE_TICKS))).free(0, 1)
                    .moveArms(Mth.sin(age * 2.6F) * (ticks >= CombatBalance.CHARGE_TICKS ? 0.12F : 0.03F));
            case ATTACKING -> clip(motionOf(attack).synced(ticks, attack == AttackType.CHARGED ? WOUND_UP : 0, contact(attack), attack.duration() + 1));
            case GUARDING -> clip(BLOCK.at(Math.min(ARMS_CLOSED, ticks * 2))).free(0, 1);
            case DODGING -> dodge(ticks, forward, right);
            case HIT_STUN -> clip(RECOIL.synced(ticks, 0, RECOIL.sync(), RECOIL_TICKS));
            case LAUNCHED -> flying(ticks);
            case KNOCKED_OUT -> flying(ticks).towards(LYING, smooth((ticks - CombatBalance.LAUNCH_MOTION_TICKS) / LANDING_TICKS));
            case GUARD_BROKEN -> GUARD_OPENED.towards(dazed(age), smooth((ticks - GUARD_OPENING_TICKS) / GUARD_OPENING_TICKS));
        };
    }

    /** Batida na parede, contada do aviso do servidor. */
    static FighterPose wall(float ticks) {
        return clip(WALL.at(ticks));
    }

    /** Tranco nos braços já fechados quando a defesa segura um golpe. */
    static FighterPose blocked(float ticks) {
        float kick = 1 - Math.abs(ticks / BLOCK_KICK_TICKS * 2 - 1);
        return clip(BLOCK.at(ARMS_CLOSED)).towards(clip(BLOCK.at(BLOCK.sync() - 1)), 0.6F * smooth(kick)).free(0, 1);
    }

    /** Agachado ao tocar o chão, voltando à guarda. */
    static FighterPose landed(float ticks) {
        return clip(LANDING.at(LANDING.sync() + ticks));
    }

    static Clip motionOf(AttackType attack) {
        return MotionClips.get(switch (attack) {
            case JAB -> "direto_esq";
            case CROSS -> "cruzado_dir";
            case KICK -> "chute";
            case FINISHER -> "finalizador";
            case CHARGED -> "carregado";
        });
    }

    /** Primeiro tick em que o servidor aceita o acerto. */
    static int contact(AttackType attack) {
        return attack.startup + 1;
    }

    private static FighterPose flying(float ticks) {
        return clip(LAUNCHED.at(STILL_FLYING * Math.min(1, ticks / CombatBalance.LAUNCH_MOTION_TICKS))).airborne();
    }

    /** O corpo se inclina para onde vai; o quanto e quando vêm do movimento. */
    private static FighterPose dodge(float ticks, float forward, float right) {
        float speed = Math.max(0.05F, Mth.sqrt(forward * forward + right * right));
        float f = forward / speed;
        float r = -right / speed;
        float[] motion = DODGE.at(ticks / CombatBalance.DODGE_TICKS * DODGE.sync());
        float rest = GUARD_IDLE.at(0)[MotionClips.TORSO_PITCH];
        float lean = rest - motion[MotionClips.TORSO_PITCH];
        motion[MotionClips.TORSO_PITCH] = rest + lean * f;
        // Quem anda é o corpo de verdade; o avanço do desenho somaria de novo.
        motion[MotionClips.FORWARD] = 0;
        motion[MotionClips.SIDEWAYS] = 0;
        float roll = lean * Mth.DEG_TO_RAD * r;
        FighterPose pose = clip(motion);
        return new FighterPose(pose.torso.plus(0, 0, roll), pose.head.plus(0, 0, -roll / 2), pose.rightArm.plus(0, 0, roll),
                pose.leftArm.plus(0, 0, roll), pose.rightLeg.plus(0, 0, roll * 0.8F), pose.leftLeg.plus(0, 0, roll * 0.8F),
                0, 0, 0, 1, pose.shift);
    }

    /**
     * Do estudo para o modelo do Minecraft: lá braços e cabeça são filhos do tronco; aqui cada peça gira por conta
     * própria, então a rotação do tronco entra uma vez em cada uma.
     */
    private static FighterPose clip(float[] c) {
        float yaw = rad(c[MotionClips.TORSO_YAW]);
        Quaternionf torso = new Quaternionf().rotateX(rad(c[MotionClips.TORSO_PITCH])).rotateY(yaw);
        Quaternionf head = new Quaternionf(torso).rotateY(-(1 - HEAD_FOLLOW) * yaw).rotateX(rad(c[MotionClips.HEAD_PITCH]));
        return new FighterPose(Angles.of(torso), Angles.of(head),
                arm(torso, c[MotionClips.RIGHT_ARM_PITCH], c[MotionClips.RIGHT_ARM_ROLL]),
                arm(torso, c[MotionClips.LEFT_ARM_PITCH], c[MotionClips.LEFT_ARM_ROLL]),
                a(rad(c[MotionClips.RIGHT_LEG_PITCH]), 0, LEG_SPREAD), a(rad(c[MotionClips.LEFT_LEG_PITCH]), 0, -LEG_SPREAD),
                0, 0, 0, 1, a(c[MotionClips.SIDEWAYS], c[MotionClips.UP], c[MotionClips.FORWARD]));
    }

    private static Angles arm(Quaternionf torso, float pitch, float roll) {
        return Angles.of(new Quaternionf(torso).rotateZ(rad(roll)).rotateX(rad(pitch)));
    }

    private static FighterPose dazed(float age) {
        float sway = Mth.sin(age * 0.3F);
        return standing(DAZED.torso.plus(0, 0, 0.12F * sway), DAZED.head.plus(0, 0, 0.3F * sway),
                DAZED.rightArm.plus(0.1F * sway, 0, 0), DAZED.leftArm.plus(-0.1F * sway, 0, 0), DAZED.rightLeg, DAZED.leftLeg);
    }

    FighterPose towards(FighterPose to, float p) {
        return new FighterPose(torso.towards(to.torso, p), head.towards(to.head, p),
                rightArm.towards(to.rightArm, p), leftArm.towards(to.leftArm, p),
                rightLeg.towards(to.rightLeg, p), leftLeg.towards(to.leftLeg, p),
                Mth.lerp(p, fall, to.fall), Mth.lerp(p, freeArms, to.freeArms), Mth.lerp(p, freeLegs, to.freeLegs),
                Mth.lerp(p, planted, to.planted), shift.towards(to.shift, p));
    }

    /** @param factor 0 enquanto o corpo já se desloca de verdade, para o avanço do desenho não somar */
    FighterPose advancing(float factor) {
        return new FighterPose(torso, head, rightArm, leftArm, rightLeg, leftLeg, fall, freeArms, freeLegs, planted,
                a(shift.x * factor, shift.y, shift.z * factor));
    }

    static float smooth(float p) {
        float t = Mth.clamp(p, 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static float rad(float degrees) {
        return degrees * Mth.DEG_TO_RAD;
    }

    private static Angles a(float x, float y, float z) {
        return new Angles(x, y, z);
    }

    private static FighterPose standing(Angles torso, Angles head, Angles rightArm, Angles leftArm, Angles rightLeg, Angles leftLeg) {
        return new FighterPose(torso, head, rightArm, leftArm, rightLeg, leftLeg, 0, 0, 0, 1, Angles.ZERO);
    }

    private FighterPose free(float arms, float legs) {
        return new FighterPose(torso, head, rightArm, leftArm, rightLeg, leftLeg, fall, arms, legs, planted, shift);
    }

    private FighterPose airborne() {
        return new FighterPose(torso, head, rightArm, leftArm, rightLeg, leftLeg, fall, freeArms, freeLegs, 0, shift);
    }

    private FighterPose moveArms(float x) {
        return new FighterPose(torso, head, rightArm.plus(x, 0, 0), leftArm.plus(-x, 0, 0), rightLeg, leftLeg, fall, freeArms, freeLegs, planted, shift);
    }
}
