package br.modminecraft.input;

/**
 * Decide quando passar para outro controle conectado: só quando ele começa a ser usado. Um botão
 * preso ou um eixo descalibrado já presente na primeira leitura não conta como uso.
 */
public final class PadSwitcher {
    private static final float STICK_ACTIVE = 0.5F;
    private final boolean[] busy;

    public PadSwitcher(int slots) {
        busy = new boolean[slots];
        reset();
    }

    public void reset() {
        java.util.Arrays.fill(busy, true);
    }

    /** @return verdadeiro se este controle estava em repouso e acabou de ser usado */
    public boolean startedUse(int slot, PadState state) {
        boolean now = state == null || isBusy(state);
        boolean started = state != null && now && !busy[slot];
        busy[slot] = now;
        return started;
    }

    public static boolean isBusy(PadState state) {
        return !state.buttons().isEmpty()
                || Math.hypot(state.leftX(), state.leftY()) > STICK_ACTIVE
                || Math.hypot(state.rightX(), state.rightY()) > STICK_ACTIVE;
    }
}
