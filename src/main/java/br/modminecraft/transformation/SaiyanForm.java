package br.modminecraft.transformation;

/** Formas do Saiyajin, da mais fraca à mais forte. */
public enum SaiyanForm {
    BASE(FormStats.BASE), SSJ(FormStats.draining(2)), SSJ2(FormStats.draining(4)), SSJ3(FormStats.draining(8));

    private final FormStats defaults;

    SaiyanForm(FormStats defaults) {
        this.defaults = defaults;
    }

    /** Números de fábrica; em jogo valem os de {@link FormConfig}. */
    FormStats defaults() {
        return defaults;
    }

    public boolean isLast() {
        return ordinal() == values().length - 1;
    }

    /** @return se dá para chegar a esta forma direto da outra */
    public boolean follows(SaiyanForm other) {
        return ordinal() == other.ordinal() + 1;
    }

    SaiyanForm next() {
        return isLast() ? this : values()[ordinal() + 1];
    }
}
