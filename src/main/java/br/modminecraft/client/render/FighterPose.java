package br.modminecraft.client.render;

import br.modminecraft.combat.AttackType;
import br.modminecraft.combat.CombatBalance;
import br.modminecraft.combat.FighterState;
import net.minecraft.util.Mth;

/**
 * Postura completa de um lutador, em radianos. Cada estado de combate vira uma postura e a passagem de
 * uma para outra é só interpolação.
 *
 * <p>Convenções do modelo: x negativo leva braço ou perna para a frente; no tronco, x positivo inclina para a
 * frente e y positivo recua o ombro direito. A base de luta é a de um destro: perna e mão esquerdas à frente.</p>
 *
 * @param fall quanto o corpo está deitado de costas, de 0 a 1
 * @param freeArms quanto os braços acompanham a corrida, de 0 a 1
 * @param freeLegs quanto as pernas acompanham a caminhada, de 0 a 1
 */
record FighterPose(Angles torso, Angles head, Angles rightArm, Angles leftArm, Angles rightLeg, Angles leftLeg,
                   float fall, float freeArms, float freeLegs) {
    record Angles(float x, float y, float z) {
        static final Angles ZERO = new Angles(0, 0, 0);

        Angles plus(float dx, float dy, float dz) {
            return new Angles(x + dx, y + dy, z + dz);
        }

        Angles towards(Angles to, float p) {
            return new Angles(Mth.lerp(p, x, to.x), Mth.lerp(p, y, to.y), Mth.lerp(p, z, to.z));
        }
    }

    private static final int FALL_TICKS = 6;
    /** O arremesso dura 10 ticks; depois disso o corpo assenta no chão. */
    private static final int LANDING_TICKS = 4;
    private static final int GUARD_OPENING_TICKS = 5;

    private static final FighterPose STANCE = standing(a(0.12F, 0.45F, 0), Angles.ZERO,
            a(-1.05F, -0.55F, 0), a(-1.4F, 0.2F, 0), a(0.4F, 0.3F, 0), a(-0.35F, 0, 0)).free(1, 1);
    private static final FighterPose CHARGE = standing(a(0.3F, 0.85F, 0), Angles.ZERO,
            a(0.95F, 0.25F, 0.35F), a(-1.35F, -0.1F, 0), a(0.6F, 0.3F, 0), a(-0.55F, 0, 0)).free(0, 1);

    private static final FighterPose JAB_READY = standing(a(0.1F, 0.1F, 0), Angles.ZERO,
            a(-1.2F, -0.6F, 0), a(-0.7F, 0.4F, 0), a(0.4F, 0.3F, 0), a(-0.3F, 0, 0));
    private static final FighterPose JAB_HIT = standing(a(0.25F, 0.8F, 0), Angles.ZERO,
            a(-1.3F, -0.7F, 0), a(-1.57F, 0.05F, 0), a(0.55F, 0.3F, 0), a(-0.55F, 0, 0));
    private static final FighterPose CROSS_READY = standing(a(0.1F, 0.7F, 0), Angles.ZERO,
            a(-0.4F, -0.1F, 0.2F), a(-1.3F, 0.4F, 0), a(0.4F, 0.3F, 0), a(-0.4F, 0, 0));
    private static final FighterPose CROSS_HIT = standing(a(0.3F, -0.85F, 0), Angles.ZERO,
            a(-1.57F, -0.05F, 0), a(-1.1F, 0.9F, 0), a(0.65F, 0, 0), a(-0.55F, 0, 0));
    private static final FighterPose KICK_READY = standing(a(0.1F, 0.4F, 0), Angles.ZERO,
            a(-1, -0.5F, 0), a(-1.2F, 0.4F, 0), a(0.6F, 0, 0), a(-0.1F, 0, 0));
    private static final FighterPose KICK_HIT = standing(a(-0.55F, -0.35F, 0), a(0.2F, 0, 0),
            a(0.5F, 0, 0.7F), a(-0.9F, 0.3F, -0.5F), a(-1.75F, 0.25F, 0), a(0.15F, 0, 0));
    private static final FighterPose FINISHER_READY = standing(a(0.55F, 0.7F, 0), a(-0.2F, 0, 0),
            a(0.6F, 0, 0.3F), a(-1.2F, 0.4F, 0), a(0.65F, 0.2F, 0), a(-0.65F, 0, 0));
    private static final FighterPose FINISHER_HIT = standing(a(-0.12F, -0.6F, 0), a(-0.35F, 0, 0),
            a(-2.35F, 0, 0), a(0.6F, 0, -0.5F), a(-1.1F, 0, 0), a(0.2F, 0, 0));
    private static final FighterPose CHARGED_HIT = standing(a(0.5F, -1, 0), a(-0.1F, 0, 0),
            a(-1.57F, 0, 0), a(0.9F, 0, -0.5F), a(0.85F, 0, 0), a(-0.8F, 0, 0));

    private static final FighterPose GUARD = standing(a(0.2F, 0, 0), a(0.2F, 0, 0),
            a(-1.75F, -0.65F, 0), a(-2.05F, 0.65F, 0), a(0.35F, 0.2F, 0), a(-0.35F, 0, 0)).free(0, 1);
    private static final FighterPose HIT = standing(a(-0.5F, 0.35F, 0), a(-0.5F, 0.3F, 0),
            a(-0.7F, 0, 1), a(-0.5F, 0, -1.1F), a(0.35F, 0, 0), a(-0.45F, 0, 0));
    private static final FighterPose HIT_RECOVERY = standing(a(0.25F, 0.2F, 0), a(0.25F, 0, 0),
            a(-0.4F, 0, 0.15F), a(-0.5F, 0, -0.15F), a(0.3F, 0, 0), a(-0.3F, 0, 0));
    private static final FighterPose GUARD_OPENED = standing(a(-0.4F, 0, 0), a(-0.4F, 0, 0),
            a(-2.6F, 0, -0.7F), a(-2.6F, 0, 0.7F), a(0.35F, 0, 0), a(-0.35F, 0, 0));
    private static final FighterPose DAZED = standing(a(0.5F, 0, 0), a(0.45F, 0, 0),
            a(-0.1F, 0, 0.12F), a(-0.1F, 0, -0.12F), a(0.1F, 0.2F, 0.22F), a(-0.1F, -0.2F, -0.22F));
    /** Dobrado pelo impacto, com braços e pernas ficando para trás no voo. */
    private static final FighterPose FLYING = standing(a(0.35F, 0, 0), a(0.3F, 0, 0),
            a(-1.4F, 0, 0.25F), a(-1.4F, 0, -0.25F), a(-0.75F, 0, 0.1F), a(-0.5F, 0, -0.1F)).lying();
    private static final FighterPose LYING = standing(Angles.ZERO, a(0.2F, 0.4F, 0),
            a(0, 0, 1.25F), a(0, 0, -0.8F), a(0, 0, 0.3F), a(-0.12F, 0, -0.12F)).lying();

    /**
     * @param ticks tempo no estado, já com a fração do quadro
     * @param age tempo contínuo da entidade, para respiração e tremor
     * @param forward velocidade para a frente e {@code right} para a direita, em blocos por tick
     */
    static FighterPose of(FighterState state, AttackType attack, float ticks, float age, float forward, float right) {
        return switch (state) {
            case IDLE -> STANCE.moveArms(Mth.sin(age * 0.12F) * 0.05F);
            case CHARGING -> CHARGE.moveArms(Mth.sin(age * 2.6F) * (ticks >= CombatBalance.CHARGE_TICKS ? 0.12F : 0.03F));
            case ATTACKING -> attack(attack, ticks);
            case GUARDING -> GUARD;
            case DODGING -> dodge(forward, right);
            case HIT_STUN -> HIT.towards(HIT_RECOVERY, smooth(ticks / 12));
            case LAUNCHED, KNOCKED_OUT -> STANCE.towards(FLYING, smooth(ticks / FALL_TICKS))
                    .towards(LYING, smooth((ticks - CombatBalance.LAUNCH_MOTION_TICKS) / LANDING_TICKS));
            case GUARD_BROKEN -> GUARD_OPENED.towards(dazed(age), smooth((ticks - GUARD_OPENING_TICKS) / GUARD_OPENING_TICKS));
        };
    }

    private static FighterPose attack(AttackType attack, float ticks) {
        FighterPose ready = switch (attack) {
            case JAB -> JAB_READY;
            case CROSS -> CROSS_READY;
            case KICK -> KICK_READY;
            case FINISHER -> FINISHER_READY;
            case CHARGED -> CHARGE;
        };
        FighterPose hit = switch (attack) {
            case JAB -> JAB_HIT;
            case CROSS -> CROSS_HIT;
            case KICK -> KICK_HIT;
            case FINISHER -> FINISHER_HIT;
            case CHARGED -> CHARGED_HIT;
        };
        if (ticks < attack.startup) {
            float p = ticks / attack.startup;
            return ready.towards(hit, p * p);
        }
        return hit.towards(STANCE.free(0, 0), smooth((ticks - attack.startup - attack.active) / attack.recovery));
    }

    /** O corpo se joga para o lado do deslocamento e as pernas ficam para trás. */
    private static FighterPose dodge(float forward, float right) {
        float speed = Math.max(0.05F, Mth.sqrt(forward * forward + right * right));
        float f = forward / speed;
        float r = -right / speed;
        return standing(a(0.2F + 0.45F * f, 0, 0.5F * r), a(0, 0, -0.25F * r),
                a(-0.6F + 1.1F * f, 0, 0.35F + 0.4F * r), a(-0.6F + 1.1F * f, 0, -0.35F + 0.4F * r),
                a(0.6F * f, 0, 0.12F + 0.45F * r), a(-0.3F * f, 0, -0.12F + 0.45F * r));
    }

    private static FighterPose dazed(float age) {
        float sway = Mth.sin(age * 0.3F);
        return new FighterPose(DAZED.torso.plus(0, 0, 0.12F * sway), DAZED.head.plus(0, 0, 0.3F * sway),
                DAZED.rightArm.plus(0.1F * sway, 0, 0), DAZED.leftArm.plus(-0.1F * sway, 0, 0),
                DAZED.rightLeg, DAZED.leftLeg, 0, 0, 0);
    }

    FighterPose towards(FighterPose to, float p) {
        return new FighterPose(torso.towards(to.torso, p), head.towards(to.head, p),
                rightArm.towards(to.rightArm, p), leftArm.towards(to.leftArm, p),
                rightLeg.towards(to.rightLeg, p), leftLeg.towards(to.leftLeg, p),
                Mth.lerp(p, fall, to.fall), Mth.lerp(p, freeArms, to.freeArms), Mth.lerp(p, freeLegs, to.freeLegs));
    }

    static float smooth(float p) {
        float t = Mth.clamp(p, 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static Angles a(float x, float y, float z) {
        return new Angles(x, y, z);
    }

    private static FighterPose standing(Angles torso, Angles head, Angles rightArm, Angles leftArm, Angles rightLeg, Angles leftLeg) {
        return new FighterPose(torso, head, rightArm, leftArm, rightLeg, leftLeg, 0, 0, 0);
    }

    private FighterPose free(float arms, float legs) {
        return new FighterPose(torso, head, rightArm, leftArm, rightLeg, leftLeg, fall, arms, legs);
    }

    private FighterPose lying() {
        return new FighterPose(torso, head, rightArm, leftArm, rightLeg, leftLeg, 1, 0, 0);
    }

    private FighterPose moveArms(float x) {
        return new FighterPose(torso, head, rightArm.plus(x, 0, 0), leftArm.plus(-x, 0, 0), rightLeg, leftLeg, fall, freeArms, freeLegs);
    }
}
