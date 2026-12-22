package br.modminecraft.appearance;

/** De onde vem a textura do corpo: da conta do jogador, do visual completo do Saiyajin ou de um traje de treino do mod. */
public enum SkinSource {
    ACCOUNT, MOD, JADE, BRASA, NEVOA;

    /** Traje que qualquer raça pode vestir. */
    public boolean isOutfit() {
        return ordinal() >= JADE.ordinal();
    }
}
