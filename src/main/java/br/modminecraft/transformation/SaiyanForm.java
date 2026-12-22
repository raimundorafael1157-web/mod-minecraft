package br.modminecraft.transformation;

/** Formas do Saiyajin, da mais fraca à mais forte. Por enquanto só mudam o visual. */
public enum SaiyanForm {
    BASE(0), SSJ(2), SSJ2(4), SSJ3(8);

    private final int kiPerSecond;

    SaiyanForm(int kiPerSecond) {
        this.kiPerSecond = kiPerSecond;
    }

    public int kiPerSecond() {
        return kiPerSecond;
    }

    public boolean isLast() {
        return ordinal() == values().length - 1;
    }

    SaiyanForm next() {
        return isLast() ? this : values()[ordinal() + 1];
    }
}
