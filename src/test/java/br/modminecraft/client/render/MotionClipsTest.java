package br.modminecraft.client.render;

import br.modminecraft.combat.AttackType;
import br.modminecraft.combat.Fighter;
import br.modminecraft.combat.FighterState;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class MotionClipsTest {
    @Test
    void theWholeLibraryIsHere() {
        assertEquals(Set.of("guarda", "direto_esq", "cruzado_dir", "chute", "finalizador", "carregado", "defesa", "esquiva",
                "recuo", "agarrar", "arremesso", "lancado", "parede", "voo", "queda"), MotionClips.all().keySet());
        MotionClips.all().forEach((name, clip) -> {
            assertEquals(0, clip.times()[0], name);
            assertEquals(clip.ticks(), clip.times()[clip.times().length - 1], name);
            for (int i = 0; i < clip.times().length; i++) {
                assertArrayEquals(clip.keys()[i], clip.at(clip.times()[i]), 1.0e-3F, name + " no tick " + clip.times()[i]);
            }
        });
    }

    /** O auge do desenho cai no primeiro tick em que o servidor aceita o acerto, e não antes. */
    @Test
    void contactMatchesTheServer() {
        for (AttackType attack : AttackType.values()) {
            Fighter fighter = new Fighter();
            for (int i = 0; i < ordinalInChain(attack); i++) {
                strike(fighter);
                while (fighter.state() == FighterState.ATTACKING) {
                    fighter.tick(true);
                }
            }
            fighter.pressAttack();
            for (int i = 0; attack == AttackType.CHARGED && i < 12; i++) {
                fighter.tick(true);
            }
            fighter.releaseAttack();
            assertEquals(attack, fighter.attack());
            while (!fighter.isStriking()) {
                fighter.tick(true);
            }
            assertEquals(fighter.stateTicks(), FighterPose.contact(attack));
            MotionClips.Clip clip = FighterPose.motionOf(attack);
            assertArrayEquals(clip.at(clip.sync()),
                    clip.synced(fighter.stateTicks(), 0, FighterPose.contact(attack), attack.duration() + 1), 1.0e-4F, attack.name());
        }
    }

    private static int ordinalInChain(AttackType attack) {
        return attack == AttackType.CHARGED ? 0 : attack.ordinal();
    }

    private static void strike(Fighter fighter) {
        fighter.pressAttack();
        fighter.releaseAttack();
    }

    /** Os golpes são rápidos, mas nenhuma peça dá uma volta de um quadro para o outro, a 30, 60 ou 120 por segundo. */
    @Test
    void motionIsSmoothAtAnyFrameRate() {
        for (int fps : new int[]{30, 60, 120}) {
            float step = 20F / fps;
            for (AttackType attack : AttackType.values()) {
                FighterPose last = null;
                for (float t = 0; t <= attack.duration() + 1; t += step) {
                    FighterPose pose = FighterPose.of(FighterState.ATTACKING, attack, t, 0, 0, 0);
                    if (last != null) {
                        assertTrue(Math.abs(pose.rightArm().x() - last.rightArm().x()) < 3.2 * step
                                && Math.abs(pose.leftLeg().x() - last.leftLeg().x()) < 3.2 * step, attack + " salta em " + t + " a " + fps);
                    }
                    last = pose;
                }
            }
        }
    }
}
