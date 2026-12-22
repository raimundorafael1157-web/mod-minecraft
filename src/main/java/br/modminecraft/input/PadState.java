package br.modminecraft.input;

import java.util.EnumSet;
import java.util.Set;

/** Leitura instantânea de um controle: botões pressionados e analógicos brutos (-1 a 1, Y positivo para baixo). */
public record PadState(Set<PadButton> buttons, float leftX, float leftY, float rightX, float rightY) {
    public static final PadState EMPTY = new PadState(EnumSet.noneOf(PadButton.class), 0, 0, 0, 0);

    public boolean isDown(PadButton button) {
        return buttons.contains(button);
    }
}
