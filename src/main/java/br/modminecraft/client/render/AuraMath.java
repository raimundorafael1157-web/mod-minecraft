package br.modminecraft.client.render;

/** Contas da aura que não dependem do jogo: tudo sai do tempo desde que ela acendeu, igual para quem chega depois. */
public final class AuraMath {
    public static final int RISE_TICKS = 16;
    public static final int FADE_TICKS = 7;
    static final int FRAMES = 16;
    private static final int FRAMES_PER_SECOND = 16;
    private static final int TICKS_PER_SECOND = 20;
    static final int RING_TICKS = 16;
    private static final float RING_START = 0.8F;
    private static final float RING_END = 5.4F;
    static final int BOLT_TICKS = 2;
    /** Dois raios por ciclo, com 7 a 12 ticks entre o começo de um e o do seguinte. */
    static final int BOLT_CYCLE = 19;
    private static final int BOLT_MIN_GAP = 7;
    private static final int BOLT_GAP_RANGE = 6;
    private static final float[] SIDES = {3.70F, 3.79F, 3.88F, 3.97F};

    /** Quanto desenhar: planos do corpo, faíscas, pedras e anéis ao mesmo tempo. */
    public enum Quality {
        LOW(1, 4, 0, 0), MEDIUM(2, 12, 3, 1), HIGH(2, 24, 6, 2);

        final int bodyQuads;
        final int sparks;
        final int stones;
        final int rings;

        Quality(int bodyQuads, int sparks, int stones, int rings) {
            this.bodyQuads = bodyQuads;
            this.sparks = sparks;
            this.stones = stones;
            this.rings = rings;
        }

        /** O perfil escolhido só vale de perto. */
        Quality at(double distance) {
            if (distance <= 16) {
                return this;
            }
            return distance <= 32 && this != LOW ? MEDIUM : LOW;
        }
    }

    private AuraMath() {}

    /** @param form número da forma, com a base em zero */
    static float side(int form, float age, boolean calm) {
        float grown = calm ? 1 : 0.8F + 0.2F * clamp(age / RISE_TICKS);
        return SIDES[form] * grown;
    }

    public static int frame(float age) {
        return Math.floorMod((int) Math.floor(age * FRAMES_PER_SECOND / TICKS_PER_SECOND), FRAMES);
    }

    static float ringDiameter(float progress) {
        return RING_START + (RING_END - RING_START) * progress;
    }

    /** @return começo do raio aceso neste instante, ou -1 */
    static int boltStart(float age, long seed) {
        int tick = (int) Math.floor(age);
        int cycle = Math.floorDiv(tick, BOLT_CYCLE) * BOLT_CYCLE;
        int second = cycle + BOLT_MIN_GAP + Math.floorMod(hash(seed, cycle), BOLT_GAP_RANGE);
        int start = tick >= second ? second : cycle;
        return tick >= 0 && tick - start < BOLT_TICKS ? start : -1;
    }

    /** O som acompanha só o primeiro raio de cada ciclo. */
    public static boolean isBoltCycleStart(int age) {
        return age >= 0 && age % BOLT_CYCLE == 0;
    }

    static int hash(long seed, long value) {
        long h = (seed ^ value * 0x9E3779B97F4A7C15L) * 0xBF58476D1CE4E5B9L;
        return (int) ((h ^ h >>> 29) * 0x94D049BB133111EBL >>> 33);
    }

    /** @return número de 0 a 1, sempre o mesmo para os mesmos valores */
    static float random(long seed, long value) {
        return (hash(seed, value) & 0xFFFF) / 65535F;
    }

    static float clamp(float value) {
        return Math.max(0, Math.min(1, value));
    }
}
