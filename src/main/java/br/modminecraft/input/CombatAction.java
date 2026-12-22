package br.modminecraft.input;

/** Ações comuns a teclado, mouse e controle. As reservadas ainda não têm mecânica nesta versão. */
public enum CombatAction {
    ATTACK("attack", PadButton.X, false),
    KI_BLAST("ki_blast", PadButton.Y, true),
    GUARD("guard", PadButton.B, false),
    DODGE("dodge", PadButton.A, false),
    CHARGE_KI("charge_ki", PadButton.LT, false),
    TRANSFORM("transform", PadButton.RT, false),
    ASCEND("ascend", PadButton.RB, false),
    DESCEND("descend", PadButton.LB, false),
    LOCK_ON("lock_on", PadButton.RS, false),
    FLIGHT("flight", PadButton.LS, true),
    SHORTCUTS("shortcuts", PadButton.DPAD_UP, false),
    SCROLL("scroll", PadButton.BACK, false),
    MENU("menu", PadButton.START, false);

    private final String id;
    private final PadButton defaultButton;
    private final boolean reserved;

    CombatAction(String id, PadButton defaultButton, boolean reserved) {
        this.id = id;
        this.defaultButton = defaultButton;
        this.reserved = reserved;
    }

    public String id() {
        return id;
    }

    public PadButton defaultButton() {
        return defaultButton;
    }

    public boolean isReserved() {
        return reserved;
    }

    public String translationKey() {
        return "action.modminecraft." + id;
    }
}
