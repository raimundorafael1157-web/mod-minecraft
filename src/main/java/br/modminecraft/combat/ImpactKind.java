package br.modminecraft.combat;

/** Famílias de efeito de um golpe. A esquiva limpa só tem som. */
public enum ImpactKind {
    LIGHT, GUARD, HEAVY, WALL, MISS;

    private static final float FULL_RATIO = 0.25F;

    public static ImpactKind of(AttackType attack, HitResult result) {
        return switch (result) {
            case EVADED -> MISS;
            case BLOCKED -> GUARD;
            case GUARD_BROKEN, KNOCKOUT -> HEAVY;
            case HIT -> attack == AttackType.CHARGED || attack == AttackType.FINISHER ? HEAVY : LIGHT;
        };
    }

    /**
     * Diâmetro do clarão, em blocos. O limite é só do desenho.
     *
     * @param ratio dano efetivo dividido pela vida máxima
     */
    public static float diameter(float ratio) {
        return 0.6F + 1.6F * weight(ratio);
    }

    /** Peso visual do golpe, de 0 a 1. */
    public static float weight(float ratio) {
        return Math.min(1, Math.max(0, ratio) / FULL_RATIO);
    }
}
