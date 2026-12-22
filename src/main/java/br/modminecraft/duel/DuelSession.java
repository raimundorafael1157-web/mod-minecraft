package br.modminecraft.duel;

import br.modminecraft.campaign.Trial;
import br.modminecraft.combat.AttackType;
import br.modminecraft.combat.BodySpacing;
import br.modminecraft.combat.CombatBalance;
import br.modminecraft.combat.DuelMatch;
import br.modminecraft.combat.Fighter;
import br.modminecraft.combat.FighterState;
import br.modminecraft.combat.HitDetection;
import br.modminecraft.combat.HitResult;
import br.modminecraft.combat.ImpactKind;
import br.modminecraft.combat.RivalBrain;
import br.modminecraft.combat.ScriptedMotion;
import br.modminecraft.entity.RivalEntity;
import br.modminecraft.input.CombatAction;
import br.modminecraft.network.DuelStatePacket;
import br.modminecraft.network.ModNetwork;
import br.modminecraft.network.MotionPacket;
import br.modminecraft.registry.ModEntities;
import br.modminecraft.transformation.FormConfig;
import br.modminecraft.transformation.FormStats;
import br.modminecraft.transformation.TransformationManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Um duelo em andamento: liga as regras de {@link DuelMatch} às entidades do mundo. Só existe no servidor. */
public final class DuelSession {
    private static final double RIVAL_SPEED = 0.24;
    private static final double LUNGE_STOP_DISTANCE = 1.5;
    private static final double LIGHT_LUNGE = 1.0;
    private static final double CHARGED_LUNGE = 2.0;
    private static final int KNOCKBACK_TICKS = 4;
    private static final double MAX_AIM_PITCH = Math.toRadians(45);
    /** Espera máxima pelo carregamento da arena no cliente antes da contagem. */
    private static final int MAX_LOADING_TICKS = 200;

    private final ServerPlayer player;
    private final TrainingArena arena;
    private final ServerLevel level;
    /** Prova da campanha; nulo no treino livre. */
    @Nullable
    private final Trial trial;
    private DuelMatch match;
    private RivalEntity rival;
    private RivalBrain brain;
    private boolean guardHeld;
    private int loadingTicks;
    private int playerAttackSerial;
    private int rivalAttackSerial;
    private Vec3 playerAim = Vec3.ZERO;
    private Vec3 rivalAim = Vec3.ZERO;
    private Vec3 lastPlayerPos = Vec3.ZERO;
    private Vec3 lastRivalPos = Vec3.ZERO;
    private final DuelEffects effects;
    /** Corpos arremessados que ainda podem bater em algo. */
    private final List<WallCrash> crashes = new ArrayList<>();
    private int wallHits;

    DuelSession(ServerPlayer player, TrainingArena arena, ServerLevel level, @Nullable Trial trial) {
        this.player = player;
        this.arena = arena;
        this.level = level;
        this.trial = trial;
        effects = new DuelEffects(player);
    }

    void start() {
        // Desce antes de gravar: a posição sentada pode ficar dentro do chão.
        player.stopRiding();
        ReturnPoint.save(player);
        player.stopUsingItem();
        player.closeContainer();
        player.removeAllEffects();
        arena.keepLoaded(level);
        arena.ensureBuilt(level);
        beginRound();
        // Depois da viagem: ao trocar de dimensão o cliente recria o jogador com o voo do modo de jogo.
        restrain();
        player.onUpdateAbilities();
    }

    /** Vida e fome paradas, sem voo do criativo nem élitros. */
    private void restrain() {
        ReturnPoint.freezeVitals(player);
        if (player.isFallFlying()) {
            player.stopFallFlying();
        }
        if (player.getAbilities().mayfly || player.getAbilities().flying) {
            player.getAbilities().mayfly = false;
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
        }
    }

    private void beginRound() {
        match = new DuelMatch();
        if (trial != null) {
            trial.onRound();
        }
        brain = new RivalBrain(new Random(level.random.nextLong()));
        guardHeld = false;
        loadingTicks = 0;
        playerAttackSerial = 0;
        rivalAttackSerial = 0;
        crashes.clear();
        clearRivals();
        Vec3 start = arena.playerStart();
        player.teleportTo(level, start.x, start.y, start.z, 0, 0);
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0;

        rival = ModEntities.RIVAL.get().create(level);
        Vec3 rivalStart = arena.rivalStart();
        rival.moveTo(rivalStart.x, rivalStart.y, rivalStart.z, 180, 0);
        rival.command(Vec3.ZERO, 180);
        level.addFreshEntity(rival);
        rememberPositions();
        sync();
    }

    private void clearRivals() {
        if (rival != null) {
            rival.discard();
        }
        level.getEntitiesOfClass(RivalEntity.class, arena.bounds().inflate(8)).forEach(RivalEntity::discard);
    }

    /** Remove o adversário. Quem chama decide se o jogador deve ser devolvido à origem. */
    void close() {
        clearRivals();
        arena.release(level);
    }

    // ---- Comandos do jogador ----

    /** @param strafe positivo para a esquerda; @param forward positivo para a frente */
    public void onAction(CombatAction action, boolean pressed, float strafe, float forward) {
        Fighter fighter = match.player();
        if (action == CombatAction.GUARD) {
            guardHeld = pressed;
        }
        if (!match.acceptsInput()) {
            return;
        }
        switch (action) {
            case ATTACK -> {
                if (!pressed) {
                    fighter.releaseAttack();
                } else if (!TransformationManager.isCharging(player)) {
                    fighter.pressAttack();
                }
            }
            case GUARD -> fighter.setGuard(pressed);
            case DODGE -> {
                Vec3 direction = new Vec3(strafe, 0, forward);
                if (pressed && Double.isFinite(direction.lengthSqr()) && direction.lengthSqr() > 0.01 && fighter.dodge()) {
                    move(player, dodgeMotion(direction.yRot(-player.getYRot() * Mth.DEG_TO_RAD)));
                }
            }
            default -> { }
        }
    }

    /** Botão solto à força (menu, janela sem foco, controle perdido): a carga some sem virar golpe. */
    public void onCancel(CombatAction action) {
        if (action == CombatAction.ATTACK) {
            match.player().cancelAttack();
        } else {
            onAction(action, false, 0, 0);
        }
    }

    /** Só de pé, sem golpe, defesa, esquiva ou atordoamento em curso. */
    public boolean canCharge() {
        return match.acceptsInput() && match.player().state() == FighterState.IDLE;
    }

    public boolean requestRematch() {
        if (match.phase() != DuelMatch.Phase.RESULTS) {
            return false;
        }
        beginRound();
        return true;
    }

    // ---- Ciclo ----

    void tick() {
        restrain();
        if (rival.isRemoved()) {
            // Só acontece se algo externo removeu o adversário: recomeça a partida em vez de travar.
            beginRound();
            return;
        }
        if (player.isChangingDimension() && loadingTicks++ < MAX_LOADING_TICKS) {
            rival.command(Vec3.ZERO, 180);
            rememberPositions();
            sync();
            return;
        }
        keepInside();

        boolean wasFighting = match.acceptsInput();
        Vec3 walk = wasFighting ? driveRival() : Vec3.ZERO;
        match.tick(player.onGround(), rival.onGround());
        if (!wasFighting && match.acceptsInput()) {
            match.player().setGuard(guardHeld);
        }
        steerRival(walk);
        beginAttacks();
        if (trial != null && match.acceptsInput()) {
            trial.tick();
        }
        followCrashes();
        resolveStrikes();
        boolean finished = match.checkKnockout();
        if (trial != null && followTrial(finished)) {
            return;
        }
        rememberPositions();
        sync();
    }

    /** @return verdadeiro se a prova trocou a rodada ou encerrou o duelo */
    private boolean followTrial(boolean finished) {
        if (finished) {
            trial.onFinish(match.outcome());
        }
        if (trial.isOver()) {
            DuelManager.leave(player);
            return true;
        }
        if (match.phase() == DuelMatch.Phase.RESULTS && trial.restartsRound()) {
            beginRound();
            return true;
        }
        return false;
    }

    private Vec3 driveRival() {
        double distance = rival.distanceTo(player);
        Vec3 toPlayer = flatDirection(rival.position(), player.position(), rival.getYRot());
        Vec3 left = toPlayer.yRot(Mth.HALF_PI);
        RivalBrain.Room room = new RivalBrain.Room(roomTowards(left), roomTowards(left.reverse()), roomTowards(toPlayer.reverse()));
        RivalBrain.Move move = brain.tick(match.rival(), RivalBrain.Sight.of(match.player()), distance, room);
        if (move.dodged()) {
            move(rival, dodgeMotion(left.scale(move.strafe() >= 0 ? 1 : -1)));
            return Vec3.ZERO;
        }
        float forward = distance < LUNGE_STOP_DISTANCE && move.forward() > 0 ? 0 : move.forward();
        return toPlayer.scale(forward).add(left.scale(move.strafe())).scale(RIVAL_SPEED);
    }

    /** Quanto o rival pode andar nesta direção horizontal até a barreira. */
    private double roomTowards(Vec3 direction) {
        AABB inner = arena.bounds().deflate(rival.getBbWidth() / 2, 0, rival.getBbWidth() / 2);
        double x = roomOnAxis(rival.getX(), direction.x, inner.minX, inner.maxX);
        double z = roomOnAxis(rival.getZ(), direction.z, inner.minZ, inner.maxZ);
        return Math.max(0, Math.min(x, z));
    }

    private static double roomOnAxis(double position, double direction, double min, double max) {
        return Math.abs(direction) < 1.0e-3 ? CombatBalance.ARENA_SIZE : ((direction > 0 ? max : min) - position) / direction;
    }

    private void steerRival(Vec3 walk) {
        FighterState state = match.rival().state();
        Vec3 velocity = walk.scale(state.moveFactor);
        rival.avoid(BodySpacing.isSolid(state, match.player().state()) ? player.position() : null);
        boolean turns = !state.isReeling() && state != FighterState.KNOCKED_OUT && !match.rival().isStriking();
        rival.command(velocity, turns ? yawTo(rival, player) : rival.getYRot());
    }

    private void beginAttacks() {
        if (match.player().attackSerial() != playerAttackSerial) {
            playerAttackSerial = match.player().attackSerial();
            lunge(player, rival, match.player().attack(), player.getYRot());
            effects.swing(level, player, match.player().attack());
        }
        if (match.rival().attackSerial() != rivalAttackSerial) {
            rivalAttackSerial = match.rival().attackSerial();
            lunge(rival, player, match.rival().attack(), rival.getYRot());
            effects.swing(level, rival, match.rival().attack());
        }
    }

    /** Pequeno avanço durante a preparação, sem ultrapassar o alvo. */
    private void lunge(LivingEntity attacker, LivingEntity target, AttackType attack, float yaw) {
        double max = attack == AttackType.CHARGED ? CHARGED_LUNGE : LIGHT_LUNGE;
        double gap = attacker.position().subtract(target.position()).horizontalDistance() - LUNGE_STOP_DISTANCE;
        double distance = Mth.clamp(gap, 0, max);
        if (distance > 0.05) {
            move(attacker, ScriptedMotion.slide(Vec3.directionFromRotation(0, yaw), distance, attack.startup));
        }
    }

    private void resolveStrikes() {
        boolean playerLands = match.player().isStriking() && reaches(player, lastPlayerPos, rival, lastRivalPos);
        boolean rivalLands = match.rival().isStriking() && reaches(rival, lastRivalPos, player, lastPlayerPos);
        AttackType playerAttack = match.player().attack();
        AttackType rivalAttack = match.rival().attack();
        // Os dois acertos são avaliados antes de aplicar qualquer um: golpes simultâneos se trocam.
        if (playerLands) {
            land(true, playerAttack, player, rival);
        }
        if (rivalLands) {
            land(false, rivalAttack, rival, player);
        }
    }

    private boolean reaches(LivingEntity attacker, Vec3 attackerLast, LivingEntity target, Vec3 targetLast) {
        Vec3 aim = aim(attacker, target);
        var box = target.getBoundingBox();
        if (!HitDetection.strikes(attackerLast, attacker.position(), aim, CombatBalance.REACH,
                box.move(targetLast.subtract(target.position())), box)) {
            return false;
        }
        Vec3 from = attacker.position().add(0, CombatBalance.STRIKE_HEIGHT, 0);
        return level.clip(new ClipContext(from, box.getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, attacker))
                .getType() == Type.MISS;
    }

    /** Direção horizontal de quem ataca, com altura ajustada ao alvo até um limite. */
    private static Vec3 aim(LivingEntity attacker, LivingEntity target) {
        Vec3 origin = attacker.position().add(0, CombatBalance.STRIKE_HEIGHT, 0);
        Vec3 toTarget = target.getBoundingBox().getCenter().subtract(origin);
        double pitch = Mth.clamp(Math.atan2(toTarget.y, toTarget.horizontalDistance()), -MAX_AIM_PITCH, MAX_AIM_PITCH);
        Vec3 flat = Vec3.directionFromRotation(0, attacker.getYRot());
        return new Vec3(flat.x * Math.cos(pitch), Math.sin(pitch), flat.z * Math.cos(pitch));
    }

    private void land(boolean byPlayer, AttackType attack, LivingEntity attacker, LivingEntity victim) {
        boolean frontal = HitDetection.isFrontal(victim.position(), victim.getYRot(), attacker.position());
        boolean dodging = match.player().isDodgeProtected();
        Fighter target = byPlayer ? match.rival() : match.player();
        float before = target.health();
        HitResult result = match.land(byPlayer, attack, frontal, damageFactor(byPlayer));
        if (trial != null) {
            if (byPlayer) {
                trial.onPlayerStrike(attack, match.player().attackSerial(), result);
            } else {
                trial.onRivalStrike(result, dodging);
            }
        }
        float ratio = (before - target.health()) / CombatBalance.MAX_HEALTH;
        Vec3 aim = aim(attacker, victim);
        effects.impact(victim, contactPoint(attacker, victim, aim), aim.reverse(), ImpactKind.of(attack, result), ratio);
        if (result == HitResult.EVADED) {
            return;
        }
        if (result == HitResult.GUARD_BROKEN) {
            effects.guardBroken(level, victim);
        }
        if (!byPlayer) {
            TransformationManager.onHit(player);
        }
        Vec3 push = flatDirection(attacker.position(), victim.position(), attacker.getYRot());
        if (attack.launches && result.isClean() || result == HitResult.KNOCKOUT) {
            hurl(victim, ScriptedMotion.launch(push, attack.launches ? attack.knockback : attack.knockback + 1), ratio);
        } else {
            ScriptedMotion slide = ScriptedMotion.slide(push, result == HitResult.BLOCKED ? attack.knockback / 2 : attack.knockback, KNOCKBACK_TICKS);
            if (attack == AttackType.CHARGED && result.isClean()) {
                hurl(victim, slide, ratio);
            } else {
                move(victim, slide);
            }
        }
    }

    /** Onde o golpe toca o corpo: a linha do ataque até o volume do alvo. */
    private static Vec3 contactPoint(LivingEntity attacker, LivingEntity victim, Vec3 aim) {
        Vec3 from = attacker.position().add(0, CombatBalance.STRIKE_HEIGHT, 0);
        AABB box = victim.getBoundingBox();
        return box.clip(from, from.add(aim.scale(CombatBalance.REACH + 1))).orElseGet(() -> new Vec3(
                Mth.clamp(from.x, box.minX, box.maxX), Mth.clamp(from.y, box.minY, box.maxY), Mth.clamp(from.z, box.minZ, box.maxZ)));
    }

    /** Arremessa e passa a vigiar a parede. Um arremesso novo substitui o anterior. */
    private void hurl(LivingEntity victim, ScriptedMotion motion, float ratio) {
        move(victim, motion);
        crashes.removeIf(crash -> crash.victim() == victim);
        crashes.add(new WallCrash(victim, motion, ratio));
    }

    private void followCrashes() {
        crashes.removeIf(crash -> {
            WallCrash.Contact contact = crash.tick(level);
            if (contact != null) {
                wallHits++;
                effects.impact(crash.victim(), contact.point(), contact.normal(), ImpactKind.WALL, crash.ratio());
            }
            return contact != null || crash.isOver();
        });
    }

    /** Batidas na parede desde o começo do duelo. */
    public int wallHits() {
        return wallHits;
    }

    /** A forma do jogador pesa nos golpes que ele dá e nos que recebe. */
    private float damageFactor(boolean byPlayer) {
        FormStats stats = FormConfig.of(TransformationManager.formOf(player));
        return (float) (byPlayer ? stats.damage() : 1 / stats.defense());
    }

    // ---- Utilidades ----

    private void move(LivingEntity entity, ScriptedMotion motion) {
        if (entity == rival) {
            rival.play(motion);
        } else {
            ModNetwork.send(player, new MotionPacket(motion));
        }
    }

    private static ScriptedMotion dodgeMotion(Vec3 direction) {
        return ScriptedMotion.slide(direction, CombatBalance.DODGE_DISTANCE, CombatBalance.DODGE_TICKS);
    }

    private void keepInside() {
        var limits = arena.bounds().inflate(1.5);
        if (!limits.contains(player.position())) {
            Vec3 start = arena.playerStart();
            player.teleportTo(level, start.x, start.y, start.z, player.getYRot(), player.getXRot());
        }
        if (!limits.contains(rival.position())) {
            Vec3 start = arena.rivalStart();
            rival.teleportTo(start.x, start.y, start.z);
        }
    }

    private void rememberPositions() {
        lastPlayerPos = player.position();
        lastRivalPos = rival.position();
    }

    private void sync() {
        ModNetwork.send(player, DuelStatePacket.of(match, rival.getId()));
    }

    private static Vec3 flatDirection(Vec3 from, Vec3 to, float fallbackYaw) {
        Vec3 flat = new Vec3(to.x - from.x, 0, to.z - from.z);
        return flat.lengthSqr() < 1.0e-4 ? Vec3.directionFromRotation(0, fallbackYaw) : flat.normalize();
    }

    private static float yawTo(LivingEntity from, LivingEntity to) {
        Vec3 d = to.position().subtract(from.position());
        return d.horizontalDistanceSqr() < 1.0e-4 ? from.getYRot() : (float) Math.toDegrees(Math.atan2(-d.x, d.z));
    }

    public ServerPlayer player() {
        return player;
    }

    public TrainingArena arena() {
        return arena;
    }

    public DuelMatch match() {
        return match;
    }

    public RivalEntity rival() {
        return rival;
    }
}
