package br.modminecraft.rpg;

import java.util.Locale;

/** Os oito atributos, na ordem horária do gráfico. */
public enum Attribute {
    FORCA, AGILIDADE, VITALIDADE, RESISTENCIA, PODER_KI, ENERGIA, CONTROLE_KI, ESPIRITO;

    /** Nome na gravação, nas traduções e no ícone. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
