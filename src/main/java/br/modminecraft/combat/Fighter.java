package br.modminecraft.combat;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Máquina de estados de um lutador. Não depende do Minecraft: jogador e IA usam exatamente
 * esta classe, com as mesmas regras e números.
 *
 * <p>Ordem por tick: comandos, {@link #tick(boolean)}, checagem de acertos.</p>
 */
public final class Fighter {
    private float health = CombatBalance.MAX_HEALTH;
    private FighterState state = FighterState.IDLE;
    private int stateTicks;
    private int age;

    private AttackType attack = AttackType.JAB;
    private int attackSerial;
    private boolean strikeSpent;
    private boolean attackHeld;
    private boolean lightQueued;
    private int comboStep;
    private int comboWindow;
    private int stunDuration;

    private boolean guardHeld;
    private int invulnerable;
    private int dodgeCooldown;
    private final Deque<Integer> chargedBlocks = new ArrayDeque<>();

    // ---- Comandos ----

    public void pressAttack() {
        attackHeld = true;
        if (state == FighterState.IDLE || state == FighterState.GUARDING) {
            enter(FighterState.CHARGING);
        }
    }

    public void releaseAttack() {
        if (!attackHeld) {
            return;
        }
        attackHeld = false;
        if (state == FighterState.CHARGING) {
            if (stateTicks >= CombatBalance.CHARGE_TICKS) {
                startAttack(AttackType.CHARGED);
            } else {
                startAttack(AttackType.light(comboStep));
            }
        } else if (state == FighterState.ATTACKING) {
            lightQueued = true;
        }
    }

    /** Desiste da carga sem golpear; a defesa mantida volta a valer. */
    public void cancelAttack() {
        attackHeld = false;
        if (state == FighterState.CHARGING) {
            enter(guardHeld ? FighterState.GUARDING : FighterState.IDLE);
        }
    }

    public void setGuard(boolean held) {
        guardHeld = held;
        if (held && canCancel()) {
            leaveAttack();
            enter(FighterState.GUARDING);
        } else if (!held && state == FighterState.GUARDING) {
            enter(FighterState.IDLE);
        }
    }

    /** @return verdadeiro se a esquiva começou; quem chama aplica o deslocamento */
    public boolean dodge() {
        if (dodgeCooldown > 0 || !canCancel()) {
            return false;
        }
        leaveAttack();
        lightQueued = false;
        dodgeCooldown = CombatBalance.DODGE_COOLDOWN;
        // Um a mais porque o tick seguinte já desconta um antes de checar os acertos.
        invulnerable = Math.max(invulnerable, CombatBalance.DODGE_INVULNERABILITY + 1);
        enter(FighterState.DODGING);
        return true;
    }

    /** Solta todos os comandos mantidos (controle desconectado, menu aberto, fim de luta). */
    public void releaseAll() {
        attackHeld = false;
        lightQueued = false;
        guardHeld = false;
        if (state == FighterState.CHARGING || state == FighterState.GUARDING) {
            enter(FighterState.IDLE);
        }
    }

    private boolean canCancel() {
        return switch (state) {
            case IDLE, CHARGING, GUARDING -> true;
            // O golpe final não se cancela: errá-lo de propósito recomeçaria a sequência antes de o alvo se recuperar.
            case ATTACKING -> attack != AttackType.FINISHER && stateTicks > attack.startup + attack.active;
            default -> false;
        };
    }

    // ---- Tempo ----

    public void tick(boolean onGround) {
        age++;
        stateTicks++;
        invulnerable = Math.max(0, invulnerable - 1);
        dodgeCooldown = Math.max(0, dodgeCooldown - 1);
        // A janela para durante o aperto: vale o momento em que o botão foi pressionado.
        if (state != FighterState.ATTACKING && state != FighterState.CHARGING && comboWindow > 0 && --comboWindow == 0) {
            comboStep = 0;
        }
        switch (state) {
            case IDLE -> resumeHeldInput();
            case CHARGING -> {
                if (stateTicks >= CombatBalance.MAX_CHARGE_TICKS) {
                    releaseAttack();
                }
            }
            case ATTACKING -> {
                if (stateTicks > attack.duration()) {
                    finishAttack();
                }
            }
            case DODGING -> endAfter(CombatBalance.DODGE_TICKS);
            case HIT_STUN, GUARD_BROKEN -> endAfter(stunDuration);
            case LAUNCHED -> {
                if (stateTicks >= CombatBalance.LAUNCH_MAX_TICKS || onGround && stateTicks >= CombatBalance.LAUNCH_MIN_TICKS) {
                    invulnerable = CombatBalance.WAKE_UP_INVULNERABILITY;
                    recover();
                }
            }
            case GUARDING, KNOCKED_OUT -> { }
        }
    }

    private void endAfter(int ticks) {
        if (stateTicks >= ticks) {
            recover();
        }
    }

    private void recover() {
        enter(FighterState.IDLE);
        resumeHeldInput();
    }

    /** Botão que continua pressionado depois de um golpe ou atordoamento volta a valer. */
    private void resumeHeldInput() {
        if (guardHeld) {
            enter(FighterState.GUARDING);
        } else if (attackHeld) {
            enter(FighterState.CHARGING);
        }
    }

    private void startAttack(AttackType type) {
        attack = type;
        attackSerial++;
        strikeSpent = false;
        // Quem ataca abre mão da proteção de quem acabou de levantar.
        invulnerable = 0;
        lightQueued = false;
        enter(FighterState.ATTACKING);
    }

    private void finishAttack() {
        advanceChain(0);
        if (lightQueued) {
            startAttack(AttackType.light(comboStep));
            stateTicks = 1;
        } else {
            recover();
        }
    }

    /**
     * Recuperação cancelada por defesa ou esquiva: a sequência continua de onde estava e a janela termina no mesmo
     * tick que terminaria sem o cancelamento. Se voltasse ao primeiro golpe, o combo seria infinito.
     */
    private void leaveAttack() {
        if (state == FighterState.ATTACKING) {
            advanceChain(attack.duration() + 1 - stateTicks);
        }
    }

    private void advanceChain(int recoveryLeft) {
        boolean chainContinues = attack != AttackType.CHARGED && attack != AttackType.FINISHER;
        comboStep = chainContinues ? (comboStep + 1) % AttackType.chainLength() : 0;
        comboWindow = CombatBalance.COMBO_WINDOW + recoveryLeft;
    }

    private void enter(FighterState next) {
        state = next;
        stateTicks = 0;
    }

    // ---- Acertos ----

    /** Golpe em janela ativa e que ainda não acertou ninguém. */
    public boolean isStriking() {
        return state == FighterState.ATTACKING && !strikeSpent
                && stateTicks > attack.startup && stateTicks <= attack.startup + attack.active;
    }

    /** Consome o golpe atual: ele não causa dano outra vez. */
    public void spendStrike() {
        strikeSpent = true;
    }

    /** @param frontal se o atacante está à frente deste lutador */
    public HitResult receive(AttackType incoming, boolean frontal) {
        return receive(incoming, frontal, 1);
    }

    /** @param damageFactor multiplica o dano do golpe: força de quem bate dividida pela defesa de quem recebe */
    public HitResult receive(AttackType incoming, boolean frontal, float damageFactor) {
        if (state == FighterState.KNOCKED_OUT || invulnerable > 0) {
            return HitResult.EVADED;
        }
        boolean blocked = state == FighterState.GUARDING && frontal;
        health = Math.max(0, health - incoming.damage * damageFactor * (blocked ? 1 - CombatBalance.GUARD_DAMAGE_REDUCTION : 1));
        if (health <= 0) {
            enter(FighterState.KNOCKED_OUT);
            return HitResult.KNOCKOUT;
        }
        if (blocked) {
            if (incoming == AttackType.CHARGED && addGuardPressure()) {
                interrupt(FighterState.GUARD_BROKEN, CombatBalance.GUARD_BREAK_STUN);
                return HitResult.GUARD_BROKEN;
            }
            return HitResult.BLOCKED;
        }
        if (state == FighterState.LAUNCHED) {
            // No ar o golpe causa dano, mas não prolonga a queda; contra a parede isso prenderia o alvo para sempre.
            return HitResult.HIT;
        }
        interrupt(incoming.launches ? FighterState.LAUNCHED : FighterState.HIT_STUN, incoming.hitStun);
        return HitResult.HIT;
    }

    private boolean addGuardPressure() {
        chargedBlocks.addLast(age);
        while (chargedBlocks.getFirst() < age - CombatBalance.GUARD_BREAK_WINDOW) {
            chargedBlocks.removeFirst();
        }
        if (chargedBlocks.size() < CombatBalance.GUARD_BREAK_HITS) {
            return false;
        }
        chargedBlocks.clear();
        return true;
    }

    private void interrupt(FighterState next, int duration) {
        lightQueued = false;
        comboStep = 0;
        stunDuration = duration;
        enter(next);
    }

    // ---- Leitura ----

    public float health() {
        return health;
    }

    public FighterState state() {
        return state;
    }

    public int stateTicks() {
        return stateTicks;
    }

    public AttackType attack() {
        return attack;
    }

    /** Muda a cada golpe novo; serve para detectar o início de um ataque. */
    public int attackSerial() {
        return attackSerial;
    }

    @Nullable
    public AttackType currentAttack() {
        return state == FighterState.ATTACKING ? attack : null;
    }

    public boolean isInvulnerable() {
        return invulnerable > 0;
    }

    /** Invulnerável por causa de uma esquiva, e não por ter acabado de levantar. */
    public boolean isDodgeProtected() {
        return invulnerable > 0 && dodgeCooldown >= CombatBalance.DODGE_COOLDOWN - CombatBalance.DODGE_INVULNERABILITY;
    }

    public int dodgeCooldown() {
        return dodgeCooldown;
    }

    public boolean isKnockedOut() {
        return state == FighterState.KNOCKED_OUT;
    }
}
