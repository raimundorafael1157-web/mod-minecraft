package br.modminecraft.gametest;

import br.modminecraft.ModMinecraft;
import br.modminecraft.campaign.QuestEvent;
import br.modminecraft.combat.BodySpacing;
import br.modminecraft.combat.DuelMatch;
import br.modminecraft.combat.Fighter;
import br.modminecraft.combat.FighterState;
import br.modminecraft.combat.ScriptedMotion;
import br.modminecraft.duel.DuelManager;
import br.modminecraft.duel.DuelSession;
import br.modminecraft.input.CombatAction;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Random;
import java.util.UUID;

/**
 * Jogador simulado para os testes: usa os mesmos comandos do controle, anda nas velocidades do jogo,
 * executa os empurrões que o servidor manda e só enxerga o rival com atraso humano.
 */
final class SimulatedDuelist {
    /** Suposições sobre jogadores de carne e osso; tempos em ticks. */
    enum Skill {
        /** Iniciante: reage tarde, aperta fora do ritmo, hesita e quase não se defende. */
        WEAK(12, 18, 5, 12, 0.10, 0.03, 0.05, 0.30, 0.8, false),
        /** Já conhece os botões e completa combos, com erros. */
        MEDIUM(8, 12, 4, 8, 0.30, 0.10, 0.15, 0.12, 0.4, false),
        /** Lê o rival, mantém o ritmo e pune aberturas. */
        GOOD(6, 9, 3, 6, 0.55, 0.15, 0.20, 0.03, 0.15, true);

        final int minReaction;
        final int maxReaction;
        final int minGap;
        final int maxGap;
        final double guard;
        final double dodge;
        final double charge;
        final double hesitate;
        /** Erro ao julgar a distância, em blocos. */
        final double rangeError;
        /** Solta a defesa assim que o rival termina e responde na hora com o combo inteiro. */
        final boolean punishes;

        Skill(int minReaction, int maxReaction, int minGap, int maxGap, double guard, double dodge, double charge,
              double hesitate, double rangeError, boolean punishes) {
            this.minReaction = minReaction;
            this.maxReaction = maxReaction;
            this.minGap = minGap;
            this.maxGap = maxGap;
            this.guard = guard;
            this.dodge = dodge;
            this.charge = charge;
            this.hesitate = hesitate;
            this.rangeError = rangeError;
            this.punishes = punishes;
        }
    }

    private enum Plan { WAIT, ADVANCE, STRIKE, CHARGE, GUARD, BACK_OFF }

    private record View(int threat, boolean guarding) {}

    /** Posição de MotionPacket no registro de ModNetwork. */
    private static final int MOTION_PACKET_ID = 3;
    private static final double SPRINT_SPEED = 0.28;
    private static final double WALK_SPEED = 0.216;

    private final ServerPlayer player;
    private final EmbeddedChannel channel;
    private final Skill skill;
    private final Random random;
    private DuelSession session;

    @Nullable
    private ScriptedMotion motion;
    private int motionTick;
    private double fallSpeed;
    private int motionsReceived;

    private final Deque<View> memory = new ArrayDeque<>();
    private Plan plan = Plan.ADVANCE;
    private int planTicks;
    private int presses;
    private int pressTimer;
    private int answeredThreat;
    private QuestEvent goal = QuestEvent.KO;
    private int counterTicks;
    private int reaction;
    private double strikeRange = 2.5;
    private float strafe = 1;
    private boolean guardDown;
    private boolean attackDown;

    SimulatedDuelist(GameTestHelper helper, Skill skill, Random random) {
        this.skill = skill;
        this.random = random;
        reaction = between(skill.minReaction, skill.maxReaction);
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        channel = new EmbeddedChannel(connection);
        UUID id = UUID.randomUUID();
        player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(),
                new GameProfile(id, "s" + id.toString().substring(0, 8)));
        // O servidor de testes simula só o chunk do jogador; um servidor real nunca usa menos de 5.
        if (player.server.getPlayerList().getSimulationDistance() != 5) {
            player.server.getPlayerList().setViewDistance(5);
            player.server.getPlayerList().setSimulationDistance(5);
        }
        player.server.getPlayerList().placeNewPlayer(connection, player);
        player.setGameMode(GameType.SURVIVAL);
        Vec3 home = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 1, 1)));
        player.teleportTo(helper.getLevel(), home.x, home.y, home.z, 0, 0);
    }

    DuelSession start(GameTestHelper helper) {
        helper.assertTrue(DuelManager.start(player) == DuelManager.StartResult.STARTED, "o duelo não começou");
        return follow();
    }

    /** Assume um duelo que outra parte do jogo começou. */
    DuelSession follow() {
        session = DuelManager.get(player);
        arrive();
        return session;
    }

    /** O gesto que ele tenta fazer: quem treina defesa espera o golpe, em vez de lutar para vencer. */
    void aimFor(QuestEvent event) {
        goal = event;
    }

    /** Confirma a chegada à arena, como o cliente faria, e zera a cabeça para uma luta nova. */
    void arrive() {
        player.hasChangedDimension();
        readPackets();
        motion = null;
        memory.clear();
        guardDown = false;
        attackDown = false;
        answeredThreat = 0;
        counterTicks = 0;
        change(Plan.ADVANCE, 0);
    }

    void leave() {
        // Se o pacote de deslocamento mudar, o teste deixaria de sentir empurrões sem ninguém notar.
        if (motionsReceived == 0) {
            throw new GameTestAssertException("o jogador simulado não recebeu deslocamentos");
        }
        close();
    }

    void close() {
        DuelManager.leave(player);
        player.server.getPlayerList().remove(player);
        channel.releaseOutbound();
    }

    ServerPlayer player() {
        return player;
    }

    /** Identifica cada ataque de um lutador desde o primeiro sinal visível; zero se não há ataque. */
    static int threatOf(Fighter fighter) {
        return switch (fighter.state()) {
            case CHARGING -> fighter.attackSerial() + 1;
            case ATTACKING -> fighter.attackSerial();
            default -> 0;
        };
    }

    void tick() {
        readPackets();
        DuelMatch match = session.match();
        Fighter self = match.player();
        Vec3 gap = session.rival().position().subtract(player.position());
        double distance = gap.horizontalDistance();
        boolean conscious = match.acceptsInput() && !self.state().isReeling();
        if (conscious && distance > 0.1) {
            // A trava de mira do cliente mantém o jogador virado para o rival.
            player.setYRot((float) Math.toDegrees(Math.atan2(-gap.x, gap.z)));
        }
        float[] stick = {0, 0};
        if (match.acceptsInput()) {
            memory.addFirst(new View(threatOf(match.rival()), match.rival().state() == FighterState.GUARDING));
            while (memory.size() > skill.maxReaction + 1) {
                memory.removeLast();
            }
            stick = conscious ? play(self, distance) : stunned();
        }
        walk(gap, stick, match.acceptsInput() ? self.state().moveFactor : 0);
    }

    // ---- Decisões ----

    private float[] stunned() {
        press(false);
        guard(false);
        change(Plan.ADVANCE, 0);
        return new float[]{0, 0};
    }

    /** @return alavanca: lado e frente */
    private float[] play(Fighter self, double distance) {
        planTicks--;
        if (goal == QuestEvent.GUARD) {
            guard(true);
            return new float[]{0, distance > 2.5 ? 1 : 0};
        }
        View view = delayedView();
        if (goal == QuestEvent.DODGE || goal == QuestEvent.COUNTER) {
            return waitAndDodge(view, distance);
        }
        if (view.threat != 0 && view.threat != answeredThreat && distance < 5) {
            answeredThreat = view.threat;
            reaction = between(skill.minReaction, skill.maxReaction);
            double roll = random.nextDouble();
            if (roll < skill.guard) {
                press(false);
                guard(true);
                change(Plan.GUARD, between(10, 24));
            } else if (roll < skill.guard + skill.dodge) {
                strafe = random.nextBoolean() ? 1 : -1;
                session.onAction(CombatAction.DODGE, true, strafe, 0);
            }
        }
        switch (plan) {
            case ADVANCE -> {
                if (distance > strikeRange) {
                    return new float[]{0, 1};
                }
                choose(view);
            }
            case STRIKE -> {
                strike(self, view, distance);
                return new float[]{0, distance > 1.6 ? 1 : 0};
            }
            case CHARGE -> {
                press(true);
                if (planTicks <= 0) {
                    press(false);
                    afterAttack();
                }
                return new float[]{0, distance > 1.6 ? 1 : 0};
            }
            case GUARD -> {
                if (skill.punishes && view.threat == 0 && distance < 3.5) {
                    guard(false);
                    startStrike(4);
                } else if (planTicks <= 0) {
                    guard(false);
                    choose(view);
                }
            }
            case BACK_OFF -> {
                if (planTicks <= 0) {
                    change(Plan.ADVANCE, 0);
                }
                return new float[]{strafe * 0.6F, -0.8F};
            }
            case WAIT -> {
                if (planTicks <= 0) {
                    change(Plan.ADVANCE, 0);
                }
                return new float[]{strafe * 0.5F, 0};
            }
        }
        return new float[]{0, 0};
    }

    /** Fica por perto, desvia ao ver o golpe sair e, se treina o contra-ataque, responde. */
    private float[] waitAndDodge(View view, double distance) {
        if (view.threat != 0 && view.threat != answeredThreat && distance < 4) {
            answeredThreat = view.threat;
            reaction = skill.minReaction;
            session.onAction(CombatAction.DODGE, true, random.nextBoolean() ? 1 : -1, 0);
            counterTicks = goal == QuestEvent.COUNTER ? 20 : 0;
        }
        counterTicks--;
        press(counterTicks > 0 && counterTicks % 4 == 0);
        return new float[]{0, distance > (counterTicks > 0 ? 1.6 : 2.5) ? 1 : 0};
    }

    private void choose(View view) {
        // Os corpos são sólidos: um alcance menor que este nunca seria atingido e ele só empurraria o rival.
        strikeRange = Math.max(BodySpacing.MIN_DISTANCE + 0.3, 2.6 + random.nextGaussian() * skill.rangeError);
        double roll = random.nextDouble();
        if (roll < skill.hesitate) {
            change(Plan.WAIT, between(10, 30));
        } else if (roll < skill.hesitate + skill.charge || view.guarding && random.nextDouble() < skill.guard) {
            change(Plan.CHARGE, between(12, 20));
        } else {
            startStrike(skill.punishes ? 4 : between(2, 5));
        }
    }

    private void startStrike(int count) {
        presses = count;
        pressTimer = 0;
        change(Plan.STRIKE, 60);
    }

    private void strike(Fighter self, View view, double distance) {
        press(false);
        if (presses <= 0 || planTicks <= 0 || distance > 4.5) {
            afterAttack();
            return;
        }
        if (--pressTimer <= 0) {
            presses--;
            pressTimer = between(skill.minGap, skill.maxGap) + (self.state() == FighterState.ATTACKING ? 3 : 0);
            press(true);
        }
    }

    private void afterAttack() {
        strafe = random.nextBoolean() ? 1 : -1;
        if (random.nextDouble() < 0.4) {
            change(Plan.BACK_OFF, between(8, 20));
        } else {
            change(Plan.ADVANCE, 0);
        }
    }

    private View delayedView() {
        int index = 0;
        for (View view : memory) {
            if (index++ == reaction) {
                return view;
            }
        }
        return new View(0, false);
    }

    private void change(Plan next, int ticks) {
        plan = next;
        planTicks = ticks;
    }

    private void press(boolean down) {
        if (attackDown != down) {
            attackDown = down;
            session.onAction(CombatAction.ATTACK, down, 0, 0);
        }
    }

    private void guard(boolean down) {
        if (guardDown != down) {
            guardDown = down;
            session.onAction(CombatAction.GUARD, down, 0, 0);
        }
    }

    private int between(int min, int max) {
        return min + random.nextInt(max - min + 1);
    }

    // ---- Corpo ----

    /** Faz o papel do cliente: anda com as colisões do jogo ou segue o deslocamento imposto. */
    private void walk(Vec3 gap, float[] stick, float factor) {
        Vec3 velocity;
        boolean scripted = motion != null;
        if (motion != null) {
            velocity = motion.velocityAt(motionTick);
            fallSpeed = velocity.y;
            if (++motionTick >= motion.ticks()) {
                motion = null;
            }
        } else {
            fallSpeed = player.onGround() ? -0.08 : (fallSpeed - 0.08) * 0.98;
            Vec3 forward = gap.horizontalDistance() < 0.01 ? Vec3.ZERO : new Vec3(gap.x, 0, gap.z).normalize();
            double speed = (stick[1] > 0.8 && factor >= 1 ? SPRINT_SPEED : WALK_SPEED) * factor;
            Vec3 step = forward.scale(stick[1]).add(forward.yRot((float) Math.PI / 2).scale(stick[0])).scale(speed);
            velocity = new Vec3(step.x, fallSpeed, step.z);
        }
        DuelMatch match = session.match();
        if (BodySpacing.isSolid(match.player().state(), match.rival().state())) {
            velocity = BodySpacing.adjust(player.position(), session.rival().position(), velocity, scripted);
        }
        player.move(MoverType.SELF, velocity);
    }

    private void readPackets() {
        Object packet;
        while ((packet = channel.readOutbound()) != null) {
            if (packet instanceof ClientboundCustomPayloadPacket payload
                    && payload.getIdentifier().getNamespace().equals(ModMinecraft.MOD_ID)) {
                FriendlyByteBuf data = payload.getData();
                if (data.readUnsignedByte() == MOTION_PACKET_ID) {
                    Vec3 velocity = new Vec3(data.readDouble(), data.readDouble(), data.readDouble());
                    motion = new ScriptedMotion(velocity, data.readDouble(), data.readVarInt());
                    motionTick = 0;
                    motionsReceived++;
                }
            }
        }
    }
}
