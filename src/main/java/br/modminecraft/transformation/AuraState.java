package br.modminecraft.transformation;

/** O que a aura de um jogador mostra. */
public enum AuraState {
    OFF,
    /** Segurando a carga de Ki. */
    CHARGING,
    /** Reserva cheia: um pulso e acaba. */
    FULL,
    /** Reunindo energia para a próxima forma, já com a cor dela. */
    PREPARING,
    /** A forma acabou de trocar: um impacto e acaba junto com a preparação. */
    CHANGED;

    /** Se a aura continua acesa neste estado. */
    public boolean isLit() {
        return this == CHARGING || this == PREPARING || this == CHANGED;
    }
}
