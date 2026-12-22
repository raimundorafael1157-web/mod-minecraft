package br.modminecraft.transformation;

import javax.annotation.Nullable;

/**
 * Transformação de um jogador, contada em ticks. O gasto de Ki vem de {@link FormConfig}.
 */
public final class Transformation {
    public static final int MAX_KI = 100;
    public static final int PREPARATION_TICKS = 20;
    /** O visual troca antes do fim da preparação. */
    public static final int CHANGE_TICK = 15;
    private static final int SECOND = 20;

    /** O que aconteceu em um tick. */
    public enum Step { NONE, PREPARING, CHANGED, READY, DRAINED, EXHAUSTED }

    private SaiyanForm form = SaiyanForm.BASE;
    /** Forma em preparação; continua preenchida entre a troca do visual e o fim da preparação. */
    @Nullable
    private SaiyanForm target;
    private int timer;
    private int ki = MAX_KI;

    public SaiyanForm form() {
        return form;
    }

    public int ki() {
        return ki;
    }

    @Nullable
    public SaiyanForm target() {
        return target;
    }

    public boolean isIdle() {
        return form == SaiyanForm.BASE && target == null;
    }

    /** Começa a preparar a forma seguinte. @return falso se já está preparando ou na última */
    public boolean raise() {
        if (target != null || form.isLast()) {
            return false;
        }
        target = form.next();
        timer = 0;
        return true;
    }

    /** Volta à base na hora e recupera o Ki. */
    public void release() {
        form = SaiyanForm.BASE;
        target = null;
        timer = 0;
        ki = MAX_KI;
    }

    public Step tick() {
        if (isIdle()) {
            return Step.NONE;
        }
        timer++;
        if (target != null) {
            if (timer == CHANGE_TICK) {
                form = target;
                return Step.CHANGED;
            }
            if (timer == PREPARATION_TICKS) {
                target = null;
                timer = 0;
                return Step.READY;
            }
            return Step.PREPARING;
        }
        if (timer < SECOND) {
            return Step.NONE;
        }
        timer = 0;
        ki -= FormConfig.of(form).kiPerSecond();
        if (ki <= 0) {
            release();
            return Step.EXHAUSTED;
        }
        return Step.DRAINED;
    }
}
