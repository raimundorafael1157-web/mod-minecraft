package br.modminecraft.transformation;

import javax.annotation.Nullable;

/**
 * Forma e reserva de Ki de um jogador, contadas em ticks. O gasto vem de {@link FormConfig} e o ganho só da carga:
 * trocar de forma nunca enche a reserva.
 */
public final class Transformation {
    public static final int MAX_KI = 100;
    /** O Ki é guardado em milésimos para que ganho e gasto por tick não acumulem erro. */
    public static final int UNIT = 1000;
    public static final int FULL = MAX_KI * UNIT;
    public static final int PREPARATION_TICKS = 20;
    /** O visual troca antes do fim da preparação. */
    public static final int CHANGE_TICK = 15;
    private static final int TICKS_PER_SECOND = 20;

    /** O que aconteceu em um tick. */
    public enum Step { NONE, PREPARING, CHANGED, READY, EXHAUSTED }

    private SaiyanForm form = SaiyanForm.BASE;
    /** Forma em preparação; continua preenchida entre a troca do visual e o fim da preparação. */
    @Nullable
    private SaiyanForm target;
    private int timer;
    private int reserve;

    /** @param reserve Ki inicial, em milésimos */
    public Transformation(int reserve) {
        this.reserve = Math.max(0, Math.min(FULL, reserve));
    }

    public SaiyanForm form() {
        return form;
    }

    /** Ki mostrado ao jogador; só chega a zero quando acaba de verdade. */
    public int ki() {
        return (reserve + UNIT - 1) / UNIT;
    }

    /** Ki em milésimos. */
    public int reserve() {
        return reserve;
    }

    public boolean isFull() {
        return reserve == FULL;
    }

    @Nullable
    public SaiyanForm target() {
        return target;
    }

    public boolean isIdle() {
        return form == SaiyanForm.BASE && target == null;
    }

    /** Começa a preparar a forma seguinte. @return falso se já está preparando, na última ou sem Ki */
    public boolean raise() {
        if (target != null || form.isLast() || reserve == 0) {
            return false;
        }
        target = form.next();
        timer = 0;
        return true;
    }

    /** Desiste da preparação enquanto o visual ainda é o de origem. @return falso se não havia o que desistir */
    public boolean cancel() {
        if (target == null || form == target) {
            return false;
        }
        target = null;
        timer = 0;
        return true;
    }

    /** Volta à base na hora, com o Ki que sobrou. */
    public void release() {
        form = SaiyanForm.BASE;
        target = null;
        timer = 0;
    }

    /** @param gain Ki reunido neste tick, em milésimos; o gasto da forma sai da mesma conta */
    public Step tick(int gain) {
        if (target != null) {
            timer++;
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
        int drain = FormConfig.of(form).kiPerSecond() * UNIT / TICKS_PER_SECOND;
        reserve = Math.max(0, Math.min(FULL, reserve + gain - drain));
        if (reserve == 0 && form != SaiyanForm.BASE) {
            release();
            return Step.EXHAUSTED;
        }
        return Step.NONE;
    }
}
