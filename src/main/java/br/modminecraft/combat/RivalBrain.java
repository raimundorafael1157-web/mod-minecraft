package br.modminecraft.combat;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Random;

import static br.modminecraft.combat.CombatBalance.*;

/**
 * Decisões do Rival de Treinamento. Só responde a uma ameaça do adversário depois do tempo de reação
 * e age pelos mesmos comandos do jogador em {@link Fighter}.
 */
public final class RivalBrain {
    /**
     * O que a IA vê do adversário.
     *
     * @param attack número do ataque em curso, desde o primeiro sinal de carga; zero se não há ataque
     */
    public record Sight(int attack) {
        public Sight(boolean threatening) {
            this(threatening ? 1 : 0);
        }

        public static Sight of(Fighter opponent) {
            return new Sight(switch (opponent.state()) {
                case CHARGING -> opponent.attackSerial() + 1;
                case ATTACKING -> opponent.attackSerial();
                default -> 0;
            });
        }
    }

    /** Espaço livre até a barreira em cada direção, em blocos, de frente para o adversário. */
    public record Room(double left, double right, double behind) {
        public static final Room OPEN = new Room(ARENA_SIZE, ARENA_SIZE, ARENA_SIZE);
    }

    /** Movimento relativo ao adversário: forward positivo aproxima; strafe positivo circula para a esquerda. */
    public record Move(float forward, float strafe, boolean dodged) {}

    private enum Plan { APPROACH, CIRCLE, COMBO, CHARGE, GUARD, RETREAT }

    private static final double THREAT_RANGE = 4.5;
    /** O adversário partindo para cima desta distância já conta como ameaça: o golpe em si é rápido demais para reagir. */
    private static final double RUSH_RANGE = 6.5;
    /** Aproximação por tick maior que a do próprio rival andando, ou seja, o adversário também avança. */
    private static final double RUSH_SPEED = 0.36;
    /** O ataque começa a uma distância sorteada nesta faixa, para o jogador não decorar o momento. */
    private static final double MIN_ENGAGE_RANGE = 2.4;
    private static final double MAX_ENGAGE_RANGE = 3.4;
    /** Alcance do golpe somado ao avanço dele, com folga: mais longe que isto erraria. */
    private static final double LIGHT_REACH = 3.8;
    private static final double CHARGED_REACH = 4.6;
    /** Às vezes já vem carregando de longe, onde ainda dá tempo de completar a carga. */
    private static final double MIN_CHARGE_RANGE = 5.4;
    private static final double MAX_CHARGE_RANGE = 8.0;
    private static final float CHARGED_OPENING_CHANCE = 0.35F;
    private static final double WALL_MARGIN = 1.0;
    private static final int MAX_PASSIVE_TICKS = 40;
    private static final int MAX_GUARD_TICKS = 30;
    /** Desiste da carga antes que ela se solte sozinha no vazio. */
    private static final int GIVE_UP_CHARGE_TICKS = MAX_CHARGE_TICKS - 5;
    private static final float FEINT_CHANCE = 0.2F;

    private final Random random;
    /** Momento em que cada ameaça ainda não respondida apareceu. */
    private final Deque<Integer> threats = new ArrayDeque<>();
    private int clock;
    private int lastThreat;
    private double lastDistance = Double.NaN;
    private boolean rushSeen;
    private Plan plan = Plan.APPROACH;
    private int planTicks;
    private int passiveTicks;
    private int decisionTimer;
    private int comboLeft;
    private int chargeHold;
    private boolean feint;
    private int reactionDelay;
    private double engageRange;
    private float strafe = 1;

    public RivalBrain(Random random) {
        this.random = random;
        this.reactionDelay = rollReaction();
        this.engageRange = between(MIN_ENGAGE_RANGE, MAX_ENGAGE_RANGE);
    }

    public Move tick(Fighter self, Sight sight, double distance) {
        return tick(self, sight, distance, Room.OPEN);
    }

    public Move tick(Fighter self, Sight sight, double distance, Room room) {
        clock++;
        watch(self, sight, distance);
        planTicks--;
        passiveTicks = self.state() == FighterState.ATTACKING ? 0 : passiveTicks + 1;
        if (self.state().isReeling()) {
            // Perdeu a sequência: recomeça ao se recuperar, sem reagir ao que não pôde ver.
            self.releaseAll();
            threats.clear();
            if (plan != Plan.APPROACH) {
                planOpening();
            }
            change(Plan.APPROACH, 0);
            return new Move(0, 0, false);
        }
        if (--decisionTimer <= 0) {
            decisionTimer = AI_DECISION_INTERVAL;
            if (decide(self, distance, room)) {
                return new Move(0, strafe, true);
            }
        }
        float forward = act(self, distance, room);
        return new Move(forward, plan == Plan.CIRCLE || plan == Plan.APPROACH ? strafe * 0.5F : 0, false);
    }

    private void watch(Fighter self, Sight sight, double distance) {
        boolean newAttack = sight.attack() != 0 && sight.attack() != lastThreat;
        // Na primeira leitura não há velocidade: a comparação com NaN é falsa.
        boolean rush = !rushSeen && distance < RUSH_RANGE && canReact(self) && lastDistance - distance > RUSH_SPEED;
        if (newAttack || rush) {
            threats.addLast(clock);
        }
        rushSeen = distance < RUSH_RANGE && (rushSeen || rush);
        lastThreat = sight.attack();
        lastDistance = distance;
    }

    /** No meio de um golpe ou esquiva não há resposta possível; ela sairia atrasada. */
    private static boolean canReact(Fighter self) {
        return switch (self.state()) {
            case IDLE, CHARGING, GUARDING -> true;
            default -> false;
        };
    }

    /** @return verdadeiro se esquivou, para o lado de {@link #strafe} */
    private boolean decide(Fighter self, double distance, Room room) {
        if (canReact(self) && plan != Plan.COMBO && noticedThreat() && distance < THREAT_RANGE) {
            float roll = random.nextFloat();
            boolean cramped = Math.max(room.left(), room.right()) < DODGE_DISTANCE / 2;
            // Espremido no canto não há para onde esquivar: defende.
            if (roll < AI_GUARD_CHANCE || cramped && roll < AI_GUARD_CHANCE + AI_DODGE_CHANCE) {
                raiseGuard(self);
                return false;
            }
            if (roll < AI_GUARD_CHANCE + AI_DODGE_CHANCE && self.dodgeCooldown() == 0) {
                // Solta a carga ou a defesa antes, senão ela voltaria sozinha no fim da esquiva.
                self.releaseAll();
                if (self.dodge()) {
                    pickSide(room, DODGE_DISTANCE);
                    change(Plan.CIRCLE, DODGE_TICKS);
                    return true;
                }
            }
        }
        boolean busy = plan == Plan.COMBO || plan == Plan.CHARGE || planTicks > 0;
        if (busy) {
            return false;
        }
        self.setGuard(false);
        if (distance > engageRange) {
            change(Plan.APPROACH, 0);
        } else {
            chooseAttack(distance, room);
        }
        return false;
    }

    /** Cada ameaça percebida dá uma única chance de reagir, entre o mínimo e o máximo do tempo de reação. */
    private boolean noticedThreat() {
        while (!threats.isEmpty() && clock - threats.getFirst() > AI_MAX_REACTION) {
            threats.removeFirst();
        }
        if (threats.isEmpty()) {
            return false;
        }
        int age = clock - threats.getFirst();
        boolean lastChance = age + AI_DECISION_INTERVAL > AI_MAX_REACTION;
        if (age < reactionDelay && !lastChance) {
            return false;
        }
        threats.removeFirst();
        reactionDelay = rollReaction();
        return true;
    }

    private void raiseGuard(Fighter self) {
        if (self.state() != FighterState.GUARDING) {
            self.releaseAll();
            self.setGuard(true);
            change(Plan.GUARD, 12 + random.nextInt(12));
        } else if (self.stateTicks() < MAX_GUARD_TICKS) {
            planTicks = Math.max(planTicks, 8 + random.nextInt(6));
        }
    }

    private void chooseAttack(double distance, Room room) {
        float chargeChance = distance > MAX_ENGAGE_RANGE ? 1 : 0.06F;
        float roll = random.nextFloat();
        if (distance <= MAX_ENGAGE_RANGE && roll < 0.15F && passiveTicks < MAX_PASSIVE_TICKS) {
            circle(8 + random.nextInt(10), room);
        } else if (random.nextFloat() < chargeChance) {
            // Tempo variável, em geral curto: o jogador não pode decorar o momento do golpe.
            chargeHold = CHARGE_TICKS + Math.min(random.nextInt(14), random.nextInt(14));
            feint = random.nextFloat() < FEINT_CHANCE;
            change(Plan.CHARGE, 0);
        } else {
            startCombo();
        }
        planOpening();
    }

    /** Decide como será a próxima aproximação. */
    private void planOpening() {
        engageRange = random.nextFloat() < CHARGED_OPENING_CHANCE
                ? between(MIN_CHARGE_RANGE, MAX_CHARGE_RANGE)
                : between(MIN_ENGAGE_RANGE, MAX_ENGAGE_RANGE);
    }

    private void startCombo() {
        // De 2 a 4 golpes, com leve preferência pelas sequências longas; o erro de continuação ainda corta várias.
        int extra = random.nextInt(3);
        comboLeft = 2 + (random.nextInt(4) == 0 ? extra : Math.max(extra, random.nextInt(3)));
        change(Plan.COMBO, 0);
    }

    /** @return quanto avançar neste tick */
    private float act(Fighter self, double distance, Room room) {
        switch (plan) {
            case APPROACH -> {
                avoidWall(room);
                return 1;
            }
            case CIRCLE -> {
                avoidWall(room);
                return 0;
            }
            case RETREAT -> {
                if (room.behind() < WALL_MARGIN) {
                    // Encostado na barreira: sai pelo lado em vez de ficar parado.
                    circle(Math.max(planTicks, AI_DECISION_INTERVAL), room);
                }
                return -0.8F;
            }
            case CHARGE -> {
                continueCharge(self, distance, room);
                return 1;
            }
            case COMBO -> {
                continueCombo(self, distance, room);
                return 0.5F;
            }
            default -> {
                return 0;
            }
        }
    }

    private void continueCharge(Fighter self, double distance, Room room) {
        if (self.state() == FighterState.IDLE) {
            self.pressAttack();
        }
        if (self.state() != FighterState.CHARGING) {
            return;
        }
        if (feint && self.stateTicks() >= chargeHold / 2) {
            cancelCharge(self);
            startCombo();
        } else if (self.stateTicks() >= chargeHold && distance <= CHARGED_REACH) {
            self.releaseAttack();
            afterAttack(room);
        } else if (self.stateTicks() >= GIVE_UP_CHARGE_TICKS) {
            cancelCharge(self);
            change(Plan.APPROACH, 0);
        }
    }

    /** Um toque na defesa cancela a carga, como o jogador também pode fazer. */
    private static void cancelCharge(Fighter self) {
        self.releaseAll();
    }

    private void continueCombo(Fighter self, double distance, Room room) {
        boolean ready = self.state() == FighterState.IDLE
                || self.state() == FighterState.ATTACKING && self.stateTicks() == self.attack().duration();
        if (!ready) {
            return;
        }
        if (distance > LIGHT_REACH) {
            // O alvo escapou: persegue em vez de bater no vazio.
            change(Plan.APPROACH, 0);
            return;
        }
        if (comboLeft <= 0 || random.nextFloat() < AI_COMBO_DROP_CHANCE) {
            afterAttack(room);
            return;
        }
        comboLeft--;
        self.pressAttack();
        self.releaseAttack();
    }

    private void afterAttack(Room room) {
        if (random.nextBoolean()) {
            change(Plan.RETREAT, 8 + random.nextInt(12));
        } else {
            circle(6 + random.nextInt(8), room);
        }
    }

    private void circle(int ticks, Room room) {
        pickSide(room, WALL_MARGIN * 2);
        change(Plan.CIRCLE, ticks);
    }

    /** Sorteia um lado; se a barreira não deixa espaço nele, usa o mais livre. */
    private void pickSide(Room room, double needed) {
        strafe = random.nextBoolean() ? 1 : -1;
        if (Math.min(room.left(), room.right()) < needed) {
            strafe = room.left() >= room.right() ? 1 : -1;
        }
    }

    private void avoidWall(Room room) {
        if ((strafe > 0 ? room.left() : room.right()) < WALL_MARGIN) {
            strafe = room.left() >= room.right() ? 1 : -1;
        }
    }

    private double between(double min, double max) {
        return min + random.nextDouble() * (max - min);
    }

    private int rollReaction() {
        return AI_MIN_REACTION + random.nextInt(AI_MAX_REACTION - AI_MIN_REACTION + 1);
    }

    private void change(Plan next, int ticks) {
        plan = next;
        planTicks = ticks;
    }

    int reactionDelay() {
        return reactionDelay;
    }
}
