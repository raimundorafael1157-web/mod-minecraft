package br.modminecraft.combat;

/** Estados de um lutador, com quanto ele consegue andar em cada um. */
public enum FighterState {
    IDLE(1.0F),
    /** Botão de ataque pressionado; vira golpe rápido ou carregado conforme o tempo. */
    CHARGING(0.4F),
    ATTACKING(0.1F),
    GUARDING(0.3F),
    DODGING(0),
    HIT_STUN(0),
    LAUNCHED(0),
    GUARD_BROKEN(0),
    KNOCKED_OUT(0);

    public final float moveFactor;

    FighterState(float moveFactor) {
        this.moveFactor = moveFactor;
    }

    /** Atordoado por um golpe: é o que mantém a contagem de combo do adversário. */
    public boolean isReeling() {
        return this == HIT_STUN || this == LAUNCHED || this == GUARD_BROKEN;
    }

    public boolean canJump() {
        return this == IDLE;
    }
}
