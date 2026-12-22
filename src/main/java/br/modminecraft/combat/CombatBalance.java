package br.modminecraft.combat;

/** Todos os números de balanceamento do duelo. Tempos em ticks (20 por segundo), distâncias em blocos. */
public final class CombatBalance {
    public static final float MAX_HEALTH = 100;

    public static final double REACH = 3.0;
    /** Espessura do golpe em volta da linha de ataque. */
    public static final double STRIKE_RADIUS = 0.35;
    public static final double STRIKE_HEIGHT = 1.2;
    public static final int COMBO_WINDOW = 8;
    public static final int CHARGE_TICKS = 12;
    /** Segurar além disto solta o ataque carregado sozinho. */
    public static final int MAX_CHARGE_TICKS = 40;
    public static final double LAUNCH_DISTANCE = 8.0;
    public static final int LAUNCH_MOTION_TICKS = 10;
    public static final int LAUNCH_MIN_TICKS = 14;
    /** A queda normal termina perto de 14; o limite evita que golpes no ar segurem o alvo por muito tempo. */
    public static final int LAUNCH_MAX_TICKS = 24;
    public static final int WAKE_UP_INVULNERABILITY = 10;

    public static final float GUARD_DAMAGE_REDUCTION = 0.75F;
    public static final int GUARD_BREAK_HITS = 3;
    public static final int GUARD_BREAK_WINDOW = 100;
    public static final int GUARD_BREAK_STUN = 40;

    public static final double DODGE_DISTANCE = 3.0;
    public static final int DODGE_TICKS = 4;
    public static final int DODGE_INVULNERABILITY = 4;
    public static final int DODGE_COOLDOWN = 15;

    public static final int COUNTDOWN_TICKS = 60;
    public static final int KNOCKOUT_TICKS = 60;
    public static final double START_DISTANCE = 10.0;
    public static final int ARENA_SIZE = 48;
    public static final int ARENA_HEIGHT = 40;

    public static final double LOCK_ON_RANGE = 40.0;
    public static final double CAMERA_DEFAULT_DISTANCE = 5.0;
    public static final double CAMERA_MIN_DISTANCE = 3.0;
    public static final double CAMERA_MAX_DISTANCE = 10.0;

    public static final int AI_DECISION_INTERVAL = 5;
    public static final int AI_MIN_REACTION = 6;
    public static final int AI_MAX_REACTION = 12;
    public static final float AI_GUARD_CHANCE = 0.30F;
    public static final float AI_DODGE_CHANCE = 0.15F;
    /** Chance de errar a continuação do combo a cada golpe. */
    public static final float AI_COMBO_DROP_CHANCE = 0.15F;

    private CombatBalance() {}
}
