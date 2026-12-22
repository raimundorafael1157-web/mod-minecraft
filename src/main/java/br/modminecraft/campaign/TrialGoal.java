package br.modminecraft.campaign;

import br.modminecraft.combat.AttackType;
import br.modminecraft.combat.DuelMatch;
import br.modminecraft.combat.HitResult;
import br.modminecraft.transformation.SaiyanForm;

/** Reconhece, nos golpes de um duelo, o gesto que a missão pede. Cada método devolve quanto contar. */
final class TrialGoal {
    static final int COUNTER_WINDOW = 20;
    private final QuestEvent event;
    private int comboStep;
    private int lastSerial;
    private int counterLeft;
    private boolean alwaysBase = true;

    TrialGoal(QuestEvent event) {
        this.event = event;
    }

    void newRound() {
        comboStep = 0;
        counterLeft = 0;
        alwaysBase = true;
    }

    /** Uma vez por tick, antes dos acertos dele. */
    void tick(SaiyanForm form) {
        counterLeft = Math.max(0, counterLeft - 1);
        alwaysBase &= form == SaiyanForm.BASE;
    }

    /** @param serial número do golpe; dois golpes seguidos têm números seguidos */
    int onPlayerStrike(AttackType attack, int serial, HitResult result) {
        boolean counters = counterLeft > 0;
        boolean continues = comboStep > 0 && serial == lastSerial + 1 && attack.ordinal() == comboStep;
        lastSerial = serial;
        comboStep = !result.isClean() ? 0 : continues ? comboStep + 1 : attack == AttackType.JAB ? 1 : 0;
        if (!result.isClean()) {
            return 0;
        }
        counterLeft = 0;
        boolean combo = attack == AttackType.FINISHER && comboStep == AttackType.FINISHER.ordinal() + 1;
        return switch (event) {
            case CHARGE -> attack == AttackType.CHARGED ? 1 : 0;
            case COUNTER -> counters ? 1 : 0;
            case COMBO4 -> combo ? 1 : 0;
            default -> 0;
        };
    }

    /** @param dodging se foi a esquiva, e não a proteção de quem acabou de levantar, que anulou o golpe */
    int onRivalStrike(HitResult result, boolean dodging) {
        boolean dodged = result == HitResult.EVADED && dodging;
        if (dodged) {
            // Um a mais porque o próximo tick já desconta um.
            counterLeft = COUNTER_WINDOW + 1;
        }
        return event == QuestEvent.GUARD && result == HitResult.BLOCKED || event == QuestEvent.DODGE && dodged ? 1 : 0;
    }

    int onFinish(DuelMatch.Outcome outcome, SaiyanForm form) {
        if (outcome != DuelMatch.Outcome.VICTORY) {
            return 0;
        }
        return switch (event) {
            case KO -> 1;
            case BASE_KO -> alwaysBase ? 1 : 0;
            case SSJ_KO -> form == SaiyanForm.SSJ ? 1 : 0;
            default -> 0;
        };
    }
}
