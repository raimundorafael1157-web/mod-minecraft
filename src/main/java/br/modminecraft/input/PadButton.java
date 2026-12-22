package br.modminecraft.input;

/**
 * Botões no layout padrão do GLFW (estilo Xbox). A ordem até DPAD_LEFT é a mesma de
 * GLFW_GAMEPAD_BUTTON_*; os gatilhos são eixos analógicos convertidos em botão.
 */
public enum PadButton {
    A, B, X, Y, LB, RB, BACK, START, GUIDE, LS, RS, DPAD_UP, DPAD_RIGHT, DPAD_DOWN, DPAD_LEFT, LT, RT;

    /** Quantidade de botões digitais informados pelo GLFW. */
    public static final int DIGITAL_COUNT = LT.ordinal();
}
