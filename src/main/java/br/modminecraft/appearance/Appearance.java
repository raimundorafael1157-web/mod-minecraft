package br.modminecraft.appearance;

/**
 * Aparência escolhida para o personagem. Só visual: não muda vida, dano, colisão nem o perfil da conta.
 * As combinações que a raça não permite são corrigidas ao criar, no cliente e no servidor.
 */
public record Appearance(Race race, SkinSource skin, HairFit fit, boolean tail) {
    public static final Appearance HUMAN = new Appearance(Race.HUMAN, SkinSource.ACCOUNT, HairFit.STANDARD, false);

    public Appearance {
        if (race == Race.HUMAN) {
            // O visual completo do mod é de Saiyajin; os trajes de treino servem em qualquer um.
            skin = skin.isOutfit() ? skin : SkinSource.ACCOUNT;
            fit = HairFit.STANDARD;
            tail = false;
        } else if (skin == SkinSource.MOD) {
            // A skin do mod é o visual completo do Saiyajin; a cauda faz parte dele.
            tail = true;
        }
    }

    public boolean usesModSkin() {
        return skin != SkinSource.ACCOUNT;
    }

    /** A cauda já vem no visual completo do Saiyajin. */
    public boolean tailIsFixed() {
        return skin == SkinSource.MOD;
    }

    public boolean hasHair() {
        return race == Race.SAIYAN;
    }

    public boolean canTransform() {
        return race == Race.SAIYAN;
    }

    public Appearance withRace(Race value) {
        return new Appearance(value, skin, fit, tail);
    }

    /** Voltar para a skin da conta desliga a cauda, que nela é opcional. */
    public Appearance withSkin(SkinSource value) {
        return new Appearance(race, value, fit, false);
    }

    public Appearance withFit(HairFit value) {
        return new Appearance(race, skin, value, tail);
    }

    public Appearance withTail(boolean value) {
        return new Appearance(race, skin, fit, value);
    }
}
