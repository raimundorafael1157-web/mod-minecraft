package br.modminecraft.combat;

public enum HitResult {
    /** Alvo invulnerável (esquiva ou recuperação). */
    EVADED,
    BLOCKED,
    GUARD_BROKEN,
    HIT,
    KNOCKOUT;

    public boolean isClean() {
        return this == HIT || this == KNOCKOUT;
    }
}
