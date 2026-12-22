package br.modminecraft.gametest;

import br.modminecraft.ModMinecraft;
import br.modminecraft.combat.AttackType;
import br.modminecraft.combat.BodySpacing;
import br.modminecraft.combat.CombatBalance;
import br.modminecraft.combat.DuelMatch;
import br.modminecraft.combat.Fighter;
import br.modminecraft.combat.FighterState;
import br.modminecraft.duel.DuelSession;
import br.modminecraft.combat.ScriptedMotion;
import br.modminecraft.entity.RivalEntity;
import com.mojang.logging.LogUtils;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.function.IntConsumer;

/** Lutas completas da IA do rival contra jogadores simulados, com movimento, colisões e empurrões reais. */
@GameTestHolder(ModMinecraft.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RivalGameTests {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String EMPTY = "empty";
    /** Cada grupo roda sozinho: muitas arenas ao mesmo tempo gastam memória demais. */
    private static final String BATCH = "rival";
    private static final int TIMEOUT = 60000;
    /** Nenhuma luta normal chega perto disto (3 minutos). */
    private static final int MAX_FIGHT_TICKS = 3600;
    /** Pior caso previsto: uma defesa prolongada seguida de uma carga completa, sem sair do lugar. */
    private static final int MAX_STILL_TICKS = 100;
    private static final int ARENAS = 5;
    private static final int ROUNDS = 6;
    // Limites de vitória com cerca de 3 desvios-padrão de folga para 30 lutas: a IA não usa semente fixa no jogo.

    private RivalGameTests() {}

    @GameTest(template = EMPTY, batch = BATCH + "_fraco", timeoutTicks = TIMEOUT)
    public static void beginnerCanWin(GameTestHelper helper) {
        fight(helper, SimulatedDuelist.Skill.WEAK, 0.20, 0.78);
    }

    @GameTest(template = EMPTY, batch = BATCH + "_medio", timeoutTicks = TIMEOUT)
    public static void averagePlayerHasFairFight(GameTestHelper helper) {
        fight(helper, SimulatedDuelist.Skill.MEDIUM, 0.40, 0.95);
    }

    @GameTest(template = EMPTY, batch = BATCH + "_bom", timeoutTicks = TIMEOUT)
    public static void goodPlayerUsuallyWins(GameTestHelper helper) {
        fight(helper, SimulatedDuelist.Skill.GOOD, 0.70, 1.0);
    }

    /** Mesma luta começando no canto: esquivar, circular e recuar não podem empurrar contra a barreira. */
    @GameTest(template = EMPTY, batch = BATCH + "_canto", timeoutTicks = TIMEOUT)
    public static void rivalIsNotStuckInCorner(GameTestHelper helper) {
        fight(helper, SimulatedDuelist.Skill.MEDIUM, true, 0.35, 0.95);
    }

    /** Uma investida do rival contra um jogador parado: por fora, por dentro e encurralado na barreira. */
    @GameTest(template = EMPTY, batch = BATCH + "_corpos", timeoutTicks = 1200)
    public static void bodiesDoNotOverlap(GameTestHelper helper) {
        SimulatedDuelist duelist = new SimulatedDuelist(helper, SimulatedDuelist.Skill.WEAK, new Random(1));
        DuelSession session = duelist.start(helper);
        RivalEntity rival = session.rival();
        ServerPlayer player = duelist.player();
        Vec3 middle = player.position();
        double[] closest = {Double.MAX_VALUE};
        int[] at = {0};
        boolean[] watching = {false};
        // Conta os passos do próprio rival: ele pausa enquanto a arena termina de carregar, e o relógio do teste não.
        IntConsumer simulated = ticks -> helper.assertTrue(rival.tickCount - at[0] >= ticks,
                "rival parado: " + (rival.tickCount - at[0]) + " de " + ticks + " ticks, removido: " + rival.getRemovalReason());
        helper.onEachTick(() -> {
            if (watching[0]) {
                closest[0] = Math.min(closest[0], rival.position().subtract(player.position()).horizontalDistance());
            }
        });
        helper.startSequence().thenWaitUntil(() ->
                // O rival só anda depois que o chunk de destino começa a ser simulado.
                helper.assertTrue(rival.tickCount > 5 && player.serverLevel().isPositionEntityTicking(player.blockPosition()), "arena carregando")
        ).thenExecute(() -> {
            // Esquiva reta contra o jogador: contorna e sai do outro lado.
            rival.teleportTo(middle.x, middle.y, middle.z + 1.5);
            rival.play(ScriptedMotion.slide(new Vec3(0, 0, -1), CombatBalance.DODGE_DISTANCE, CombatBalance.DODGE_TICKS));
            watching[0] = true;
            at[0] = rival.tickCount;
        }).thenWaitUntil(() -> simulated.accept(8)).thenExecute(() -> {
            helper.assertTrue(closest[0] > 0.9, "atravessou na esquiva: " + closest[0]);
            helper.assertTrue(rival.getZ() < middle.z, "não contornou: " + rival.position() + ", removido: " + rival.getRemovalReason() + ", ticks simulados: " + (rival.tickCount - at[0]));
            // No mesmo lugar: separam-se aos poucos.
            watching[0] = false;
            rival.teleportTo(middle.x, middle.y, middle.z);
            at[0] = rival.tickCount;
        }).thenWaitUntil(() -> simulated.accept(20)).thenExecute(() -> {
            double gap = rival.position().subtract(middle).horizontalDistance();
            helper.assertTrue(gap > 0.9 && gap < 1.3, "separação: " + gap);
            // Encostado na barreira: não pode ser empurrado para fora.
            AABB bounds = session.arena().bounds();
            rival.teleportTo(bounds.maxX - 0.31, middle.y, middle.z);
            player.setPos(bounds.maxX - 0.8, middle.y, middle.z);
            at[0] = rival.tickCount;
        }).thenWaitUntil(() -> simulated.accept(20)).thenExecute(() -> {
            helper.assertTrue(rival.getX() < session.arena().bounds().maxX - 0.29, "saiu da arena: " + rival.position());
            duelist.close();
        }).thenSucceed();
    }

    private static void fight(GameTestHelper helper, SimulatedDuelist.Skill skill, double minWins, double maxWins) {
        fight(helper, skill, false, minWins, maxWins);
    }

    private static void fight(GameTestHelper helper, SimulatedDuelist.Skill skill, boolean cornered, double minWins, double maxWins) {
        Report report = new Report();
        List<Ring> rings = new ArrayList<>();
        for (int i = 0; i < ARENAS; i++) {
            rings.add(new Ring(helper, skill, new Random(skill.ordinal() * 1000L + i), cornered, report));
        }
        helper.onEachTick(() -> {
            rings.forEach(Ring::tick);
            if (!report.closed && rings.stream().allMatch(Ring::finished)) {
                report.closed = true;
                rings.forEach(Ring::close);
                LOGGER.info("[RIVAL] {}{}: {}", skill, cornered ? " no canto" : "", report);
                report.check(helper, minWins, maxWins);
                helper.succeed();
            }
        });
    }

    /** Uma arena com várias lutas seguidas. */
    private static final class Ring {
        private final SimulatedDuelist duelist;
        private final DuelSession session;
        private final boolean cornered;
        private final Report report;
        private int roundsLeft = ROUNDS;
        private Watch watch = new Watch();

        Ring(GameTestHelper helper, SimulatedDuelist.Skill skill, Random random, boolean cornered, Report report) {
            duelist = new SimulatedDuelist(helper, skill, random);
            session = duelist.start(helper);
            this.cornered = cornered;
            this.report = report;
        }

        boolean finished() {
            return roundsLeft == 0;
        }

        void close() {
            duelist.leave();
        }

        void tick() {
            if (finished()) {
                return;
            }
            DuelMatch match = session.match();
            if (match.phase() == DuelMatch.Phase.RESULTS || match.fightTicks() > MAX_FIGHT_TICKS) {
                report.add(match, watch);
                watch = new Watch();
                if (--roundsLeft > 0 && match.phase() == DuelMatch.Phase.RESULTS) {
                    session.requestRematch();
                    duelist.arrive();
                } else {
                    roundsLeft = 0;
                }
                return;
            }
            if (cornered && match.phase() == DuelMatch.Phase.COUNTDOWN) {
                AABB bounds = session.arena().bounds();
                session.rival().teleportTo(bounds.maxX - 1, bounds.minY, bounds.maxZ - 1);
                duelist.player().setPos(bounds.maxX - 6, bounds.minY, bounds.maxZ - 6);
            }
            if (match.phase() == DuelMatch.Phase.FIGHTING) {
                watch.observe(session, duelist);
            }
            duelist.tick();
            watch.noteThreat(session, duelist);
        }
    }

    /** Observa uma luta de fora, só pelo que o jogador também poderia ver. */
    private static final class Watch {
        private static final class Onset {
            final int tick;
            /** O rival estava perto e livre para responder até o fim do tempo de reação. */
            boolean open;
            boolean guarded;
            boolean dodged;

            Onset(int tick, boolean open) {
                this.tick = tick;
                this.open = open;
            }
        }

        final Map<FighterState, Integer> entries = new EnumMap<>(FighterState.class);
        final List<Onset> onsets = new ArrayList<>();
        final List<Integer> rushes = new ArrayList<>();
        int attacks;
        int charged;
        int hopeless;
        int earlyReactions;
        int longestStill;
        int longestGuard;
        int retreatTicks;
        int wallDodges;
        int strangeHits;
        double closest = Double.MAX_VALUE;

        private FighterState last = FighterState.IDLE;
        private int threat;
        private int rivalSerial;
        private int still;
        private double lastDistance;
        private float playerHealth = CombatBalance.MAX_HEALTH;
        private Vec3 lastPosition;
        private Vec3 dodgeFrom;
        private int dodgeTicks;
        private double dodged;
        private int tick;

        /** Também roda logo após os comandos do jogador: um ataque pode ser interrompido no mesmo tick. */
        void noteThreat(DuelSession session, SimulatedDuelist duelist) {
            int now = SimulatedDuelist.threatOf(session.match().player());
            if (now != 0 && now != threat) {
                onsets.add(new Onset(tick, session.rival().distanceTo(duelist.player()) < 4));
            }
            threat = now;
        }

        /** O jogador partindo para cima também é um aviso. */
        private void noteRush(double distance) {
            if (distance < 7 && lastDistance - distance > 0.3) {
                rushes.add(tick);
            }
            lastDistance = distance;
        }

        /** Ataque visto entre o mínimo e o máximo do tempo de reação (mais um tick até o resultado aparecer aqui). */
        private boolean answers(int onset) {
            int age = tick - onset - 1;
            return age >= CombatBalance.AI_MIN_REACTION && age <= CombatBalance.AI_MAX_REACTION;
        }

        void observe(DuelSession session, SimulatedDuelist duelist) {
            tick++;
            Fighter rival = session.match().rival();
            Fighter player = session.match().player();
            Vec3 position = session.rival().position();
            double distance = session.rival().distanceTo(duelist.player());

            noteThreat(session, duelist);
            noteRush(distance);
            onsets.stream().filter(o -> o.open && !o.guarded && !o.dodged && tick - o.tick <= CombatBalance.AI_MAX_REACTION + 1)
                    .forEach(o -> {
                        o.guarded = rival.state() == FighterState.GUARDING && answers(o.tick);
                        o.dodged = rival.state() == FighterState.DODGING && answers(o.tick);
                        o.open = o.guarded || o.dodged || rival.state() == FighterState.IDLE || rival.state() == FighterState.CHARGING;
                    });

            float lost = playerHealth - player.health();
            playerHealth = player.health();
            if (lost > 0 && player.health() > 0) {
                float reduced = 1 - CombatBalance.GUARD_DAMAGE_REDUCTION;
                boolean known = Arrays.stream(AttackType.values()).anyMatch(a ->
                        Math.abs(a.damage - lost) < 0.01F || Math.abs(a.damage * reduced - lost) < 0.01F);
                strangeHits += known ? 0 : 1;
            }

            FighterState state = rival.state();
            if (BodySpacing.isSolid(state, player.state()) && Math.abs(position.y - duelist.player().getY()) < 1) {
                closest = Math.min(closest, position.subtract(duelist.player().position()).horizontalDistance());
            }
            if (state != last) {
                entries.merge(state, 1, Integer::sum);
                if (state == FighterState.GUARDING || state == FighterState.DODGING) {
                    boolean explained = onsets.stream().anyMatch(o -> answers(o.tick))
                            || rushes.stream().anyMatch(t -> answers(t) || answers(t - 1));
                    earlyReactions += explained ? 0 : 1;
                }
                if (state == FighterState.DODGING) {
                    dodgeFrom = position;
                    dodgeTicks = 0;
                    dodged = 0;
                }
            }
            if (dodgeFrom != null) {
                dodged = Math.max(dodged, position.subtract(dodgeFrom).horizontalDistance());
                if (++dodgeTicks == CombatBalance.DODGE_TICKS + 2) {
                    wallDodges += dodged < CombatBalance.DODGE_DISTANCE / 2 ? 1 : 0;
                    dodgeFrom = null;
                }
            }
            if (rival.attackSerial() != rivalSerial) {
                rivalSerial = rival.attackSerial();
                attacks++;
                boolean isCharged = rival.attack() == AttackType.CHARGED;
                charged += isCharged ? 1 : 0;
                // Alcance somado ao avanço do golpe: além disto ele não acerta nem um alvo parado.
                hopeless += distance > CombatBalance.REACH + (isCharged ? 2.6 : 1.6) ? 1 : 0;
            }
            if (lastPosition != null) {
                Vec3 step = position.subtract(lastPosition);
                Vec3 toPlayer = duelist.player().position().subtract(position);
                boolean moving = step.horizontalDistance() > 0.02;
                still = moving || state == FighterState.ATTACKING || state.isReeling() ? 0 : still + 1;
                longestStill = Math.max(longestStill, still);
                if (state == FighterState.IDLE && moving && step.x * toPlayer.x + step.z * toPlayer.z < 0) {
                    retreatTicks++;
                }
            }
            if (state == FighterState.GUARDING) {
                longestGuard = Math.max(longestGuard, rival.stateTicks());
            }
            lastPosition = position;
            last = state;
        }
    }

    private static final class Report {
        boolean closed;
        int fights;
        int wins;
        int losses;
        int unfinished;
        long ticks;
        double winnerHealth;
        double playerDamage;
        double rivalDamage;
        int maxCombo;
        final List<Watch> watches = new ArrayList<>();

        void add(DuelMatch match, Watch watch) {
            fights++;
            ticks += match.fightTicks();
            if (match.outcome() == null) {
                unfinished++;
            } else {
                wins += match.outcome() == DuelMatch.Outcome.VICTORY ? 1 : 0;
                losses += match.outcome() == DuelMatch.Outcome.DEFEAT ? 1 : 0;
            }
            winnerHealth += Math.max(match.player().health(), match.rival().health());
            playerDamage += match.playerStats().damage();
            rivalDamage += match.rivalStats().damage();
            maxCombo = Math.max(maxCombo, match.rivalStats().maxCombo());
            watches.add(watch);
        }

        double winRate() {
            return wins / (double) fights;
        }

        private int sum(java.util.function.ToIntFunction<Watch> field) {
            return watches.stream().mapToInt(field).sum();
        }

        private int max(java.util.function.ToIntFunction<Watch> field) {
            return watches.stream().mapToInt(field).max().orElse(0);
        }

        private int open(java.util.function.Predicate<Watch.Onset> filter) {
            return sum(w -> (int) w.onsets.stream().filter(o -> o.open).filter(filter).count());
        }

        private int entries(FighterState state) {
            return sum(w -> w.entries.getOrDefault(state, 0));
        }

        void check(GameTestHelper helper, double minWins, double maxWins) {
            helper.assertTrue(unfinished == 0, "lutas sem fim: " + unfinished);
            helper.assertTrue(winRate() >= minWins && winRate() <= maxWins, "vitórias do jogador: " + winRate());
            helper.assertTrue(sum(w -> w.earlyReactions) == 0, "reagiu sem ver uma ameaça há 6 a 12 ticks");
            helper.assertTrue(sum(w -> w.strangeHits) == 0, "dano fora da tabela de golpes");
            helper.assertTrue(max(w -> w.longestStill) <= MAX_STILL_TICKS, "parado por " + max(w -> w.longestStill) + " ticks");
            helper.assertTrue(max(w -> w.longestGuard) <= 60, "defesa presa por " + max(w -> w.longestGuard) + " ticks");
            double closest = watches.stream().mapToDouble(w -> w.closest).min().orElse(0);
            helper.assertTrue(closest > 0.5, "corpos sobrepostos: " + closest);
            helper.assertTrue(sum(w -> w.wallDodges) == 0, "esquivas contra a barreira: " + sum(w -> w.wallDodges));
            helper.assertTrue(sum(w -> w.hopeless) * 50 <= sum(w -> w.attacks), "golpes no vazio: " + sum(w -> w.hopeless));
            helper.assertTrue(maxCombo >= 3 && sum(w -> w.charged) > 0 && sum(w -> w.retreatTicks) > 0
                    && entries(FighterState.GUARDING) > 0 && entries(FighterState.DODGING) > 0, "faltou variedade: " + this);
        }

        @Override
        public String toString() {
            return String.format(Locale.ROOT, "%d lutas, jogador vence %.0f%% (%d x %d), duração média %.1f s, vida do vencedor %.0f, "
                            + "dano jogador %.0f x rival %.0f por luta, maior combo do rival %d%n"
                            + "   menor distância %.2f, cargas iniciadas %d, golpes %d (carregados %d, sem chance de acertar %d), defesas %d, esquivas %d (presas %d), quedas %d, "
                            + "guarda quebrada %d%n   ameaças %d (com chance de reagir %d: defendeu %d, esquivou %d), reações sem causa %d, parado no máximo %d, defesa no máximo %d ticks, recuo %d ticks, inacabadas %d",
                    fights, 100 * winRate(), wins, losses, ticks / 20.0 / fights, winnerHealth / fights,
                    playerDamage / fights, rivalDamage / fights, maxCombo,
                    watches.stream().mapToDouble(w -> w.closest).min().orElse(0), entries(FighterState.CHARGING), sum(w -> w.attacks), sum(w -> w.charged), sum(w -> w.hopeless), entries(FighterState.GUARDING), entries(FighterState.DODGING),
                    sum(w -> w.wallDodges), entries(FighterState.LAUNCHED), entries(FighterState.GUARD_BROKEN),
                    sum(w -> w.onsets.size()), open(o -> true), open(o -> o.guarded), open(o -> o.dodged), sum(w -> w.earlyReactions), max(w -> w.longestStill), max(w -> w.longestGuard),
                    sum(w -> w.retreatTicks), unfinished);
        }
    }
}
