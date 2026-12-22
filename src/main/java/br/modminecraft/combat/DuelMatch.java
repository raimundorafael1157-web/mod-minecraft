package br.modminecraft.combat;

import javax.annotation.Nullable;

/** Regras de uma partida: contagem, luta, nocaute, resultado e estatísticas. */
public final class DuelMatch {
    public enum Phase { COUNTDOWN, FIGHTING, KNOCKOUT, RESULTS }

    public enum Outcome { VICTORY, DEFEAT, DRAW }

    /** Estatísticas de ataque de um dos lados. */
    public static final class Stats {
        private float damage;
        private int combo;
        private int maxCombo;

        public float damage() {
            return damage;
        }

        public int combo() {
            return combo;
        }

        public int maxCombo() {
            return maxCombo;
        }
    }

    private final Fighter player = new Fighter();
    private final Fighter rival = new Fighter();
    private final Stats playerStats = new Stats();
    private final Stats rivalStats = new Stats();
    private Phase phase = Phase.COUNTDOWN;
    private int phaseTicks;
    private int fightTicks;
    @Nullable
    private Outcome outcome;

    /** Avança os dois lutadores e o relógio; chamar uma vez por tick, antes de resolver acertos. */
    public void tick(boolean playerOnGround, boolean rivalOnGround) {
        phaseTicks++;
        player.tick(playerOnGround);
        rival.tick(rivalOnGround);
        switch (phase) {
            case COUNTDOWN -> {
                if (phaseTicks >= CombatBalance.COUNTDOWN_TICKS) {
                    enter(Phase.FIGHTING);
                }
            }
            case FIGHTING -> {
                fightTicks++;
                if (!rival.state().isReeling()) {
                    playerStats.combo = 0;
                }
                if (!player.state().isReeling()) {
                    rivalStats.combo = 0;
                }
            }
            case KNOCKOUT -> {
                if (phaseTicks >= CombatBalance.KNOCKOUT_TICKS) {
                    enter(Phase.RESULTS);
                }
            }
            case RESULTS -> { }
        }
    }

    /** Aplica um golpe que já passou pela checagem geométrica. */
    public HitResult land(boolean byPlayer, AttackType attack, boolean frontal) {
        return land(byPlayer, attack, frontal, 1);
    }

    public HitResult land(boolean byPlayer, AttackType attack, boolean frontal, float damageFactor) {
        Fighter attacker = byPlayer ? player : rival;
        Fighter victim = byPlayer ? rival : player;
        Stats stats = byPlayer ? playerStats : rivalStats;
        float before = victim.health();
        attacker.spendStrike();
        HitResult result = victim.receive(attack, frontal, damageFactor);
        stats.damage += before - victim.health();
        if (result.isClean()) {
            stats.combo++;
            stats.maxCombo = Math.max(stats.maxCombo, stats.combo);
        }
        return result;
    }

    /**
     * Encerra a luta se alguém caiu. Chamar depois de resolver os acertos dos dois lados.
     *
     * @return verdadeiro só no tick em que a luta acaba
     */
    public boolean checkKnockout() {
        if (phase != Phase.FIGHTING || !player.isKnockedOut() && !rival.isKnockedOut()) {
            return false;
        }
        if (player.isKnockedOut() && rival.isKnockedOut()) {
            outcome = Outcome.DRAW;
        } else {
            outcome = rival.isKnockedOut() ? Outcome.VICTORY : Outcome.DEFEAT;
        }
        player.releaseAll();
        rival.releaseAll();
        enter(Phase.KNOCKOUT);
        return true;
    }

    private void enter(Phase next) {
        phase = next;
        phaseTicks = 0;
    }

    public boolean acceptsInput() {
        return phase == Phase.FIGHTING;
    }

    public Fighter player() {
        return player;
    }

    public Fighter rival() {
        return rival;
    }

    public Stats playerStats() {
        return playerStats;
    }

    public Stats rivalStats() {
        return rivalStats;
    }

    public Phase phase() {
        return phase;
    }

    public int phaseTicks() {
        return phaseTicks;
    }

    public int fightTicks() {
        return fightTicks;
    }

    @Nullable
    public Outcome outcome() {
        return outcome;
    }
}
