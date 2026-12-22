package br.modminecraft.transformation;

import java.math.BigInteger;

/** Carga de Ki de um jogador: cada carga pede uma pressão nova, e um golpe a interrompe por um instante. */
public final class KiCharge {
    public static final int DELAY_AFTER_HIT = 10;
    private static final int TICKS_PER_SECOND = 20;
    private static final BigInteger BASE_PER_SECOND = BigInteger.valueOf(8L * Transformation.UNIT);
    private static final BigInteger SPIRIT_PER_SECOND = BigInteger.valueOf(120);
    private static final BigInteger LIMIT = BigInteger.valueOf(Transformation.FULL);
    private boolean active;
    private int delay;

    /** @return Ki por tick, em milésimos: (8 + 0,12 x Espírito) por segundo; nunca mais que a reserva inteira */
    public static int gain(BigInteger spirit) {
        return BASE_PER_SECOND.add(SPIRIT_PER_SECOND.multiply(spirit)).divide(BigInteger.valueOf(TICKS_PER_SECOND)).min(LIMIT).intValue();
    }

    public boolean isActive() {
        return active;
    }

    public boolean isIdle() {
        return !active && delay == 0;
    }

    /** @return falso se já carrega ou ainda se recupera de um golpe */
    public boolean start() {
        if (active || delay > 0) {
            return false;
        }
        active = true;
        return true;
    }

    /** @return falso se não estava carregando */
    public boolean stop() {
        boolean before = active;
        active = false;
        return before;
    }

    /** @return verdadeiro se o golpe interrompeu uma carga */
    public boolean hurt() {
        // Um a mais porque o tick do próprio golpe já desconta um.
        delay = DELAY_AFTER_HIT + 1;
        return stop();
    }

    public void tick() {
        delay = Math.max(0, delay - 1);
    }
}
