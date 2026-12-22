package br.modminecraft.campaign;

/** O que conta para uma missão. */
public enum QuestEvent {
    /** Bloquear um golpe pela frente, sem ter a guarda quebrada. */
    GUARD,
    /** Escapar, durante a esquiva, de um golpe que teria acertado. */
    DODGE,
    /** Os quatro golpes da sequência, todos limpos e em seguida. */
    COMBO4,
    CHARGE,
    /** Acertar logo depois de uma esquiva confirmada. */
    COUNTER,
    INSPECT,
    KO,
    BASE_KO,
    SSJ_KO;

    /** Provas de nocaute terminam com o duelo; as outras contam gestos e a rodada recomeça sozinha. */
    public boolean isKnockout() {
        return this == KO || this == BASE_KO || this == SSJ_KO;
    }
}
