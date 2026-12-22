package br.modminecraft.client.render;

import br.modminecraft.client.duel.ClientDuel;
import br.modminecraft.combat.AttackType;
import br.modminecraft.combat.FighterState;
import br.modminecraft.network.DuelStatePacket.FighterView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/** Modelo humanoide com as poses de combate, usado pelo jogador e pelo rival durante o duelo. */
public final class FighterModel<T extends LivingEntity> extends PlayerModel<T> {
    public FighterModel(ModelPart root, boolean slim) {
        super(root, slim);
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        super.setupAnim(entity, limbSwing, limbSwingAmount, age, headYaw, headPitch);
        FighterView view = ClientDuel.viewOf(entity);
        if (view == null) {
            return;
        }
        float ticks = view.stateTicks() + Minecraft.getInstance().getFrameTime();
        switch (view.state()) {
            case IDLE -> stance(limbSwingAmount, age);
            case CHARGING -> charging(ticks, age);
            case ATTACKING -> attack(view.attack(), ticks);
            case GUARDING -> guard();
            case DODGING -> lean(0.45F);
            case HIT_STUN -> hitStun(ticks);
            case LAUNCHED -> tumble(age);
            case GUARD_BROKEN -> dazed(age);
            case KNOCKED_OUT -> { }
        }
        leftSleeve.copyFrom(leftArm);
        rightSleeve.copyFrom(rightArm);
        leftPants.copyFrom(leftLeg);
        rightPants.copyFrom(rightLeg);
        jacket.copyFrom(body);
        hat.copyFrom(head);
    }

    /** Guarda de luta parada; some conforme o lutador corre. */
    private void stance(float moving, float age) {
        float amount = 1 - Math.min(1, moving);
        float breath = Mth.sin(age * 0.12F) * 0.04F;
        rightArm.xRot = Mth.lerp(amount, rightArm.xRot, -1.1F + breath);
        rightArm.yRot = Mth.lerp(amount, rightArm.yRot, -0.35F);
        leftArm.xRot = Mth.lerp(amount, leftArm.xRot, -1.45F - breath);
        leftArm.yRot = Mth.lerp(amount, leftArm.yRot, 0.35F);
        rightLeg.xRot += 0.25F * amount;
        leftLeg.xRot -= 0.25F * amount;
    }

    private void charging(float ticks, float age) {
        float p = Math.min(1, ticks / 4);
        float shake = Mth.sin(age * 2.6F) * 0.05F;
        twist(0.55F * p);
        rightArm.xRot = 0.9F * p + shake;
        rightArm.zRot = 0.25F * p;
        leftArm.xRot = -1.3F * p;
        leftArm.yRot = 0.3F;
        rightLeg.xRot = 0.35F * p;
        leftLeg.xRot = -0.35F * p;
    }

    private void attack(AttackType attack, float ticks) {
        float p = extension(attack, ticks);
        switch (attack) {
            case JAB -> {
                twist(-0.45F * p);
                rightArm.xRot = Mth.lerp(p, -0.6F, -1.6F);
                rightArm.yRot = -0.1F;
                leftArm.xRot = -1.2F;
                leftArm.yRot = 0.5F;
            }
            case CROSS -> {
                twist(0.45F * p);
                leftArm.xRot = Mth.lerp(p, -0.6F, -1.6F);
                leftArm.yRot = 0.1F;
                rightArm.xRot = -1.2F;
                rightArm.yRot = -0.5F;
            }
            case KICK -> {
                lean(-0.35F * p);
                rightLeg.xRot = -1.65F * p;
                leftLeg.xRot = 0.2F * p;
                rightArm.xRot = 0.5F * p;
                leftArm.xRot = -0.9F;
                rightArm.zRot = 0.6F * p;
                leftArm.zRot = -0.6F * p;
            }
            case FINISHER -> {
                twist(-0.6F * p);
                rightArm.xRot = Mth.lerp(p, 0.6F, -2.7F);
                leftArm.xRot = 0.5F * p;
                leftArm.zRot = -0.5F * p;
                rightLeg.xRot = -0.8F * p;
                leftLeg.xRot = 0.3F * p;
            }
            case CHARGED -> {
                twist(-0.7F * p);
                lean(0.3F * p);
                rightArm.xRot = Mth.lerp(p, 0.9F, -1.65F);
                leftArm.xRot = 0.6F * p;
                leftArm.zRot = -0.4F * p;
                rightLeg.xRot = 0.7F * p;
                leftLeg.xRot = -0.6F * p;
            }
        }
    }

    /** 0 em repouso, 1 com o golpe estendido. */
    private static float extension(AttackType attack, float ticks) {
        if (ticks < attack.startup) {
            float t = ticks / attack.startup;
            return t * t;
        }
        float after = ticks - attack.startup - attack.active;
        return after <= 0 ? 1 : 1 - Math.min(1, after / attack.recovery);
    }

    private void guard() {
        rightArm.xRot = -1.75F;
        rightArm.yRot = -0.75F;
        leftArm.xRot = -1.6F;
        leftArm.yRot = 0.75F;
        head.xRot = 0.25F;
        rightLeg.xRot = 0.3F;
        leftLeg.xRot = -0.3F;
    }

    private void hitStun(float ticks) {
        float p = Math.max(0, 1 - ticks / 12);
        lean(-0.4F * p);
        head.xRot = -0.6F * p;
        rightArm.xRot = -0.7F * p;
        leftArm.xRot = -0.7F * p;
        rightArm.zRot = 0.9F * p;
        leftArm.zRot = -0.9F * p;
    }

    private void tumble(float age) {
        float wave = Mth.sin(age * 0.6F) * 0.2F;
        rightArm.xRot = -2.2F + wave;
        leftArm.xRot = -2.2F - wave;
        rightLeg.xRot = -0.5F + wave;
        leftLeg.xRot = -0.3F - wave;
    }

    private void dazed(float age) {
        head.zRot = Mth.sin(age * 0.35F) * 0.3F;
        head.xRot = 0.4F;
        lean(0.2F);
        rightArm.xRot = 0.1F;
        leftArm.xRot = 0.1F;
    }

    /** Gira o tronco levando os ombros junto. */
    private void twist(float angle) {
        body.yRot = angle;
        rightArm.z = Mth.sin(angle) * 5;
        rightArm.x = -Mth.cos(angle) * 5;
        leftArm.z = -Mth.sin(angle) * 5;
        leftArm.x = Mth.cos(angle) * 5;
    }

    /** Inclina o tronco a partir do quadril; positivo para a frente. */
    private void lean(float angle) {
        float shoulderZ = -Mth.sin(angle) * 12;
        float drop = (1 - Mth.cos(angle)) * 12;
        body.xRot = angle;
        body.z = shoulderZ;
        body.y = drop;
        head.z = shoulderZ;
        head.y = drop;
        rightArm.z += shoulderZ;
        leftArm.z += shoulderZ;
        rightArm.y = 2 + drop;
        leftArm.y = 2 + drop;
    }

    static boolean isLyingDown(FighterView view) {
        return view.state() == FighterState.LAUNCHED || view.state() == FighterState.KNOCKED_OUT;
    }
}
