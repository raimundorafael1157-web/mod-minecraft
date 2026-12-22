package br.modminecraft.transformation;

import java.util.Arrays;

/** Matiz da aura em cada forma, em graus; {@link #DEFAULT} usa a cor original dela. */
public final class AuraHues {
    public static final int DEFAULT = -1;
    public static final int MAX = 359;
    public static final int COUNT = SaiyanForm.values().length;

    private AuraHues() {}

    public static int[] defaults() {
        int[] hues = new int[COUNT];
        Arrays.fill(hues, DEFAULT);
        return hues;
    }

    /** Cópia segura do que veio de fora: valores fora da faixa voltam ao original. */
    public static int[] sanitize(int[] hues) {
        int[] safe = defaults();
        for (int i = 0; i < Math.min(COUNT, hues.length); i++) {
            safe[i] = hues[i] < 0 || hues[i] > MAX ? DEFAULT : hues[i];
        }
        return safe;
    }
}
