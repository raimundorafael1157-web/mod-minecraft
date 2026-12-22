package br.modminecraft.network;

import br.modminecraft.client.duel.ClientDuel;
import br.modminecraft.combat.AttackType;
import br.modminecraft.combat.DuelMatch;
import br.modminecraft.combat.Fighter;
import br.modminecraft.combat.FighterState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import javax.annotation.Nullable;

/** Retrato do duelo enviado a cada tick; o cliente só exibe. */
public record DuelStatePacket(DuelMatch.Phase phase, int phaseTicks, int fightTicks, int rivalId,
                              FighterView player, FighterView rival, int combo, int maxCombo, float damage,
                              @Nullable DuelMatch.Outcome outcome) {
    public record FighterView(float health, FighterState state, int stateTicks, AttackType attack) {
        static FighterView of(Fighter fighter) {
            return new FighterView(fighter.health(), fighter.state(), fighter.stateTicks(), fighter.attack());
        }

        void write(FriendlyByteBuf buf) {
            buf.writeFloat(health);
            buf.writeEnum(state).writeVarInt(stateTicks).writeEnum(attack);
        }

        static FighterView read(FriendlyByteBuf buf) {
            return new FighterView(buf.readFloat(), buf.readEnum(FighterState.class), buf.readVarInt(), buf.readEnum(AttackType.class));
        }
    }

    public static DuelStatePacket of(DuelMatch match, int rivalId) {
        return new DuelStatePacket(match.phase(), match.phaseTicks(), match.fightTicks(), rivalId,
                FighterView.of(match.player()), FighterView.of(match.rival()),
                match.playerStats().combo(), match.playerStats().maxCombo(), match.playerStats().damage(), match.outcome());
    }

    void write(FriendlyByteBuf buf) {
        buf.writeEnum(phase).writeVarInt(phaseTicks).writeVarInt(fightTicks).writeVarInt(rivalId);
        player.write(buf);
        rival.write(buf);
        buf.writeVarInt(combo).writeVarInt(maxCombo).writeFloat(damage);
        buf.writeNullable(outcome, FriendlyByteBuf::writeEnum);
    }

    static DuelStatePacket read(FriendlyByteBuf buf) {
        return new DuelStatePacket(buf.readEnum(DuelMatch.Phase.class), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                FighterView.read(buf), FighterView.read(buf), buf.readVarInt(), buf.readVarInt(), buf.readFloat(),
                buf.readNullable(b -> b.readEnum(DuelMatch.Outcome.class)));
    }

    void handle(NetworkEvent.Context context) {
        ClientDuel.onState(this);
    }
}
