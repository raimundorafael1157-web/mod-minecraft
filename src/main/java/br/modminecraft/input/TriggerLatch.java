package br.modminecraft.input;

/** Converte um gatilho analógico em botão, com histerese para não oscilar perto do limite. */
public final class TriggerLatch {
    private static final float PRESS = 0.6F;
    private static final float RELEASE = 0.4F;
    private boolean down;

    /** @param rawAxis eixo do GLFW, de -1 (solto) a 1 (pressionado) */
    public boolean update(float rawAxis) {
        float amount = (rawAxis + 1.0F) / 2.0F;
        down = down ? amount > RELEASE : amount > PRESS;
        return down;
    }

    public void reset() {
        down = false;
    }
}
