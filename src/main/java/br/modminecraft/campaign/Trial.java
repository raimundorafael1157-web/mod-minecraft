package br.modminecraft.campaign;

import br.modminecraft.combat.AttackType;
import br.modminecraft.combat.DuelMatch;
import br.modminecraft.combat.HitResult;
import br.modminecraft.transformation.TransformationManager;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Prova de uma missão dentro de um duelo comum. O duelo avisa o que aconteceu; ela conta, grava e avisa o jogador. */
public final class Trial {
    private static final int REMINDER_TICKS = 20;
    /** Tempo para ver o último gesto antes de voltar; menor que a pausa do nocaute. */
    private static final int LEAVE_TICKS = 40;
    private final ServerPlayer player;
    private final Quest quest;
    private final TrialGoal goal;
    private boolean practice;
    private int count;
    private int ticks;

    Trial(ServerPlayer player, Quest quest, boolean practice, int count) {
        this.player = player;
        this.quest = quest;
        this.practice = practice;
        this.count = count;
        goal = new TrialGoal(quest.event());
    }

    public void onRound() {
        goal.newRound();
        if (isComplete()) {
            // Revanche depois de vencer: vale como prática.
            practice = true;
            count = 0;
        }
    }

    public void tick() {
        goal.tick(TransformationManager.formOf(player));
        if (ticks++ % REMINDER_TICKS == 0 && !isComplete()) {
            remind();
        }
    }

    public void onPlayerStrike(AttackType attack, int serial, HitResult result) {
        gain(goal.onPlayerStrike(attack, serial, result));
    }

    public void onRivalStrike(HitResult result, boolean dodging) {
        gain(goal.onRivalStrike(result, dodging));
    }

    public void onFinish(DuelMatch.Outcome outcome) {
        gain(goal.onFinish(outcome, TransformationManager.formOf(player)));
    }

    private void gain(int amount) {
        if (amount == 0 || isComplete()) {
            return;
        }
        count = Math.min(quest.target(), count + amount);
        remind();
        if (!practice) {
            Campaign.advance(player, quest, amount);
        } else if (isComplete()) {
            player.sendSystemMessage(Component.translatable("message.modminecraft.campaign.practice_done"));
        }
        if (isComplete()) {
            ticks = 0;
        }
    }

    private void remind() {
        player.displayClientMessage(Component.translatable("message.modminecraft.campaign.progress",
                Campaign.text(quest, "goal"), count, quest.target()), true);
    }

    private boolean isComplete() {
        return count >= quest.target();
    }

    /** Treino de gestos que caiu antes da hora continua em outra rodada, sem tela de resultado. */
    public boolean restartsRound() {
        return !quest.event().isKnockout();
    }

    public boolean isOver() {
        return restartsRound() && isComplete() && ticks >= LEAVE_TICKS;
    }
}
