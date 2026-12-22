package br.modminecraft.combat;

/**
 * Golpes disponíveis. Cada um tem preparação, janela ativa e recuperação próprias.
 * O atordoamento é justo: cobre toques humanos com atraso de rede, mas sobra tempo livre antes de um recomeço da
 * sequência (ver docs/COMBATE.md e ComboSearchTest antes de mudar).
 */
public enum AttackType {
    JAB(4, 2, 2, 4, 13, 0.35, false),
    CROSS(4, 2, 2, 5, 14, 0.35, false),
    KICK(6, 3, 2, 5, 14, 0.5, false),
    FINISHER(10, 4, 2, 9, 0, CombatBalance.LAUNCH_DISTANCE, true),
    CHARGED(15, 3, 3, 11, 14, 2.5, false);

    private static final AttackType[] LIGHT_CHAIN = {JAB, CROSS, KICK, FINISHER};

    public final float damage;
    public final int startup;
    public final int active;
    public final int recovery;
    public final int hitStun;
    /** Distância que o alvo é empurrado, em blocos. */
    public final double knockback;
    public final boolean launches;

    AttackType(float damage, int startup, int active, int recovery, int hitStun, double knockback, boolean launches) {
        this.damage = damage;
        this.startup = startup;
        this.active = active;
        this.recovery = recovery;
        this.hitStun = hitStun;
        this.knockback = knockback;
        this.launches = launches;
    }

    public int duration() {
        return startup + active + recovery;
    }

    static AttackType light(int step) {
        return LIGHT_CHAIN[step % LIGHT_CHAIN.length];
    }

    static int chainLength() {
        return LIGHT_CHAIN.length;
    }
}
