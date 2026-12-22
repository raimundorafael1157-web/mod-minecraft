package br.modminecraft.gametest;

import br.modminecraft.ModMinecraft;
import br.modminecraft.combat.CombatBalance;
import br.modminecraft.combat.DuelMatch;
import br.modminecraft.duel.DuelManager;
import br.modminecraft.duel.DuelSession;
import br.modminecraft.duel.ReturnPoint;
import br.modminecraft.duel.TrainingArena;
import br.modminecraft.entity.RivalEntity;
import br.modminecraft.registry.ModEntities;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.network.protocol.game.ClientboundSetExperiencePacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

/** Arena, retorno e proteção: o duelo não pode custar nada ao jogador nem mudar o mundo dele. Não vai no .jar final. */
@GameTestHolder(ModMinecraft.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ArenaGameTests {
    private static final String EMPTY = "empty";
    private static final BlockPos HOME = new BlockPos(1, 1, 1);

    private ArenaGameTests() {}

    // ---- Apoio ----

    private static ServerPlayer join(MinecraftServer server, GameProfile profile) {
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        ServerPlayer player = new ServerPlayer(server, server.overworld(), profile);
        if (server.getPlayerList().getSimulationDistance() != 5) {
            server.getPlayerList().setViewDistance(5);
            server.getPlayerList().setSimulationDistance(5);
        }
        server.getPlayerList().placeNewPlayer(connection, player);
        return player;
    }

    private static ServerPlayer player(GameTestHelper helper) {
        UUID id = UUID.randomUUID();
        ServerPlayer player = join(helper.getLevel().getServer(), new GameProfile(id, "a" + id.toString().substring(0, 8)));
        player.setGameMode(GameType.SURVIVAL);
        Vec3 home = Vec3.atBottomCenterOf(helper.absolutePos(HOME));
        shoreUp(helper.getLevel(), helper.absolutePos(HOME));
        player.teleportTo(helper.getLevel(), home.x, home.y, home.z, 37, 12);
        player.getInventory().add(new ItemStack(Items.DIAMOND, 7));
        player.setHealth(13);
        player.getFoodData().setFoodLevel(9);
        player.giveExperiencePoints(50);
        return player;
    }

    /** O vão dos testes é aberto na rocha de um mundo sorteado: areia ou cascalho em cima dele cairia sobre o jogador. */
    private static void shoreUp(ServerLevel level, BlockPos home) {
        for (BlockPos pos : BlockPos.betweenClosed(home.offset(-2, 1, -2), home.offset(2, 12, 2))) {
            if (level.getBlockState(pos).getBlock() instanceof FallingBlock) {
                level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
            }
        }
    }

    /** Bem acima do terreno: os testes ficam dentro de um vão aberto na rocha. */
    private static Vec3 openSky(ServerPlayer player) {
        return new Vec3(player.getX(), 280, player.getZ());
    }

    private static DuelSession start(GameTestHelper helper, ServerPlayer player) {
        DuelManager.StartResult result = DuelManager.start(player);
        helper.assertTrue(result == DuelManager.StartResult.STARTED, "o duelo não começou: " + result);
        return DuelManager.get(player);
    }

    private static void assertAt(GameTestHelper helper, ServerPlayer player, Level level, Vec3 at) {
        helper.assertTrue(player.level() == level, "dimensão errada: " + player.level().dimension().location());
        helper.assertTrue(player.position().distanceTo(at) < 0.01, "está em " + player.position() + ", deveria estar em " + at + "; no lugar há "
                + level.getBlockState(BlockPos.containing(at)).getBlock() + " e " + level.getEntities((Entity) null, new AABB(at, at).inflate(1), e -> true));
        helper.assertTrue(!ReturnPoint.exists(player), "registro de retorno não foi apagado");
        helper.assertTrue(DuelManager.get(player) == null, "duelo continuou aberto");
    }

    private static void assertBelongings(GameTestHelper helper, ServerPlayer player) {
        helper.assertTrue(player.isAlive(), "o jogador morreu");
        helper.assertTrue(player.getInventory().countItem(Items.DIAMOND) == 7, "diamantes: " + player.getInventory().countItem(Items.DIAMOND));
        helper.assertTrue(player.getHealth() == 13, "vida: " + player.getHealth());
        helper.assertTrue(player.getFoodData().getFoodLevel() == 9, "fome: " + player.getFoodData().getFoodLevel());
        helper.assertTrue(player.totalExperience == 50, "experiência: " + player.totalExperience);
    }

    private static void leave(GameTestHelper helper, ServerPlayer player, Level level, Vec3 home) {
        helper.assertTrue(DuelManager.leave(player), "não conseguiu sair");
        assertAt(helper, player, level, home);
        assertBelongings(helper, player);
    }

    private static void quit(ServerPlayer player) {
        player.disconnect();
        player.server.getPlayerList().remove(player);
    }

    private static void done(GameTestHelper helper, ServerPlayer... players) {
        for (ServerPlayer player : players) {
            quit(player);
        }
        helper.succeed();
    }

    private static ServerLevel arena(ServerPlayer player) {
        return player.server.getLevel(TrainingArena.DIMENSION);
    }

    private static void command(ServerPlayer player, String command) {
        player.server.getCommands().performPrefixedCommand(player.createCommandSourceStack().withPermission(4).withSuppressedOutput(), command);
    }

    private static void fill(ServerPlayer player) {
        for (int slot = 0; slot < player.getInventory().items.size(); slot++) {
            if (player.getInventory().getItem(slot).isEmpty()) {
                player.getInventory().setItem(slot, new ItemStack(Items.DIRT, 64));
            }
        }
    }

    /** Itens no inventário somados aos que caíram perto do jogador. */
    private static int owned(ServerPlayer player, net.minecraft.world.item.Item item) {
        return player.getInventory().countItem(item) + player.level()
                .getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(2), e -> e.getItem().is(item))
                .stream().mapToInt(e -> e.getItem().getCount()).sum();
    }

    // ---- Situações ao começar ----

    @GameTest(template = EMPTY)
    public static void startWhileFalling(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Vec3 air = openSky(player);
        player.teleportTo(air.x, air.y, air.z);
        player.setOnGround(false);
        player.fallDistance = 25;
        player.setDeltaMovement(0, -2, 0);
        start(helper, player);
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(player.fallDistance == 0, "chegou à arena com queda acumulada");
            leave(helper, player, helper.getLevel(), air);
            helper.assertTrue(player.fallDistance == 0, "voltou com queda acumulada");
            done(helper, player);
        });
    }

    @GameTest(template = EMPTY)
    public static void startWhileGlidingKeepsGliding(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Vec3 air = openSky(player);
        player.teleportTo(air.x, air.y, air.z);
        player.getInventory().armor.set(2, new ItemStack(Items.ELYTRA));
        player.startFallFlying();
        start(helper, player);
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(!player.isFallFlying(), "continuou planando na arena");
            leave(helper, player, helper.getLevel(), air);
            helper.assertTrue(player.isFallFlying(), "voltou caindo do céu com os élitros fechados");
            done(helper, player);
        });
    }

    @GameTest(template = EMPTY)
    public static void startWhileMounted(GameTestHelper helper) {
        for (EntityType<?> type : List.of(EntityType.BOAT, EntityType.HORSE, EntityType.MINECART)) {
            ServerPlayer player = player(helper);
            Entity mount = type.create(helper.getLevel());
            mount.setPos(player.position());
            helper.getLevel().addFreshEntity(mount);
            helper.assertTrue(player.startRiding(mount, true), "não montou");
            start(helper, player);
            helper.assertTrue(!player.isPassenger(), "continuou montado");
            helper.assertTrue(DuelManager.leave(player), "não saiu");
            helper.assertTrue(player.level() == helper.getLevel() && helper.getLevel().noCollision(player), type + ": voltou preso em " + player.position());
            helper.assertTrue(player.position().distanceTo(mount.position()) < 3, type + ": voltou longe da montaria");
            helper.assertTrue(mount.isAlive() && mount.level() == helper.getLevel(), "a montaria sumiu");
            assertBelongings(helper, player);
            mount.discard();
            quit(player);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void openChestAndCursorItemSurviveFullInventory(GameTestHelper helper) {
        for (GameType mode : List.of(GameType.SURVIVAL, GameType.CREATIVE)) {
            ServerPlayer player = player(helper);
            player.setGameMode(mode);
            Vec3 home = player.position();
            fill(player);
            SimpleContainer chest = new SimpleContainer(27);
            player.containerMenu = ChestMenu.threeRows(77, player.getInventory(), chest);
            player.containerMenu.setCarried(new ItemStack(Items.EMERALD, 5));
            start(helper, player);
            helper.assertTrue(player.containerMenu == player.inventoryMenu, "o baú continuou aberto");
            leave(helper, player, helper.getLevel(), home);
            helper.assertTrue(owned(player, Items.EMERALD) == 5, mode + ": esmeraldas " + owned(player, Items.EMERALD));
            player.level().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(3)).forEach(Entity::discard);
            quit(player);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void eatingIsInterruptedInsteadOfWasted(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Vec3 home = player.position();
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.GOLDEN_APPLE));
        player.startUsingItem(InteractionHand.OFF_HAND);
        start(helper, player);
        helper.assertTrue(!player.isUsingItem(), "continuou comendo na arena");
        leave(helper, player, helper.getLevel(), home);
        helper.assertTrue(player.getOffhandItem().getCount() == 1, "a maçã sumiu");
        done(helper, player);
    }

    @GameTest(template = EMPTY)
    public static void creativeFlightIsPausedAndRestored(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.setGameMode(GameType.CREATIVE);
        Vec3 air = openSky(player);
        player.teleportTo(air.x, air.y, air.z);
        player.getAbilities().flying = true;
        start(helper, player);
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(!player.getAbilities().flying && !player.getAbilities().mayfly, "pode voar na arena");
            leave(helper, player, helper.getLevel(), air);
            helper.assertTrue(player.getAbilities().flying && player.getAbilities().mayfly, "perdeu o voo do criativo");
            done(helper, player);
        });
    }

    @GameTest(template = EMPTY)
    public static void refusesWhenPlayerCannotFight(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Vec3 home = player.position();
        player.setGameMode(GameType.SPECTATOR);
        helper.assertTrue(DuelManager.start(player) == DuelManager.StartResult.NOT_ALLOWED, "aceitou espectador");
        player.setGameMode(GameType.SURVIVAL);
        player.startSleeping(BlockPos.containing(home));
        helper.assertTrue(DuelManager.start(player) == DuelManager.StartResult.NOT_ALLOWED, "aceitou dormindo");
        player.stopSleeping();
        player.setHealth(0);
        helper.assertTrue(DuelManager.start(player) == DuelManager.StartResult.NOT_ALLOWED, "aceitou morto");
        helper.assertTrue(player.level() == helper.getLevel() && !ReturnPoint.exists(player), "a recusa deixou rastro");
        player.setHealth(13);
        done(helper, player);
    }

    @GameTest(template = EMPTY, timeoutTicks = 400)
    public static void returnsToNetherAndEnd(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        for (ResourceKey<Level> dimension : List.of(Level.NETHER, Level.END)) {
            ServerLevel level = player.server.getLevel(dimension);
            if (level == null) {
                continue; // O servidor de testes pode não ter todas as dimensões.
            }
            BlockPos feet = new BlockPos(100, 60, 100);
            level.setBlockAndUpdate(feet.below(), Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(feet, Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(feet.above(), Blocks.AIR.defaultBlockState());
            Vec3 home = Vec3.atBottomCenterOf(feet);
            player.teleportTo(level, home.x, home.y, home.z, 0, 0);
            start(helper, player);
            leave(helper, player, level, home);
        }
        done(helper, player);
    }

    @GameTest(template = EMPTY)
    public static void startInsideArenaStillHasAWayOut(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.teleportTo(arena(player), 3, 40, 3, 0, 0);
        start(helper, player);
        helper.assertTrue(DuelManager.leave(player), "não saiu");
        helper.assertTrue(player.level() == player.server.overworld(), "ficou preso na arena");
        assertBelongings(helper, player);
        // Quem entrou na arena sem duelo também sai com o mesmo comando.
        player.teleportTo(arena(player), 3, 40, 3, 0, 0);
        helper.assertTrue(DuelManager.leave(player) && player.level() == player.server.overworld(), "visitante preso na arena");
        done(helper, player);
    }

    // ---- Vida, fome e efeitos ----

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void effectsArePausedAndReturnIntact(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Vec3 home = player.position();
        player.addEffect(new MobEffectInstance(MobEffects.HEALTH_BOOST, 1200, 4));
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 1200, 1));
        player.addEffect(new MobEffectInstance(MobEffects.POISON, 900, 0));
        player.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 700, 2));
        player.setHealth(33);
        player.setAbsorptionAmount(5);
        start(helper, player);
        helper.assertTrue(player.getActiveEffects().isEmpty(), "efeitos valendo na arena");
        helper.assertTrue(!player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 5)), "aceitou efeito durante a luta");
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(DuelManager.leave(player), "não saiu");
            assertAt(helper, player, helper.getLevel(), home);
            helper.assertTrue(player.getActiveEffects().size() == 4, "efeitos: " + player.getActiveEffects());
            helper.assertTrue(player.getEffect(MobEffects.POISON).getDuration() == 900, "duração mudou");
            helper.assertTrue(player.getEffect(MobEffects.LEVITATION).getAmplifier() == 2, "nível mudou");
            helper.assertTrue(player.getMaxHealth() == 40 && player.getHealth() == 33, "vida: " + player.getHealth() + "/" + player.getMaxHealth());
            helper.assertTrue(player.getAbsorptionAmount() == 5, "absorção: " + player.getAbsorptionAmount());
            done(helper, player);
        });
    }

    @GameTest(template = EMPTY)
    public static void customMaxHealthSurvives(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(60);
        player.setHealth(51);
        DuelSession session = start(helper, player);
        helper.assertTrue(session.match().player().health() == 100, "vida do duelo depende da vida comum");
        helper.assertTrue(DuelManager.leave(player), "não saiu");
        helper.assertTrue(player.getHealth() == 51 && player.getMaxHealth() == 60, "vida: " + player.getHealth());
        done(helper, player);
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void hungerAndHealingStayFrozen(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Vec3 home = player.position();
        start(helper, player);
        helper.onEachTick(() -> {
            if (DuelManager.get(player) != null) {
                player.causeFoodExhaustion(4);
                player.heal(1);
                player.doTick();
            }
        });
        helper.runAfterDelay(100, () -> {
            leave(helper, player, helper.getLevel(), home);
            done(helper, player);
        });
    }

    /** Dificuldade pacífica vale para o servidor todo, por isso roda separado dos outros. */
    @GameTest(template = EMPTY, batch = "peaceful")
    public static void worksOnPeaceful(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Vec3 home = player.position();
        Difficulty before = helper.getLevel().getDifficulty();
        player.server.setDifficulty(Difficulty.PEACEFUL, true);
        DuelSession session = start(helper, player);
        RivalEntity rival = session.rival();
        helper.runAfterDelay(40, () -> {
            boolean alive = rival.isAlive() && session.rival() == rival;
            player.server.setDifficulty(before, true);
            helper.assertTrue(alive, "o adversário sumiu no pacífico");
            leave(helper, player, helper.getLevel(), home);
            done(helper, player);
        });
    }

    // ---- Interrupções ----

    @GameTest(template = EMPTY)
    public static void tossedStacksComeBackWithFullInventory(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Vec3 home = player.position();
        fill(player);
        start(helper, player);
        int dirt = player.getInventory().countItem(Items.DIRT);
        player.getInventory().selected = 0;
        player.drop(false);
        player.drop(true);
        // Item do cursor jogado para fora da tela, sem nenhum espaço livre.
        player.drop(new ItemStack(Items.EMERALD, 64), true);
        leave(helper, player, helper.getLevel(), home);
        helper.assertTrue(player.getInventory().countItem(Items.DIRT) == dirt, "terra perdida");
        helper.assertTrue(owned(player, Items.EMERALD) == 64, "esmeraldas: " + owned(player, Items.EMERALD));
        player.level().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(3)).forEach(Entity::discard);
        done(helper, player);
    }

    @GameTest(template = EMPTY)
    public static void quittingMidDuelSurvivesSaveAndBlockedHome(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Vec3 home = player.position();
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 1));
        fill(player);
        start(helper, player);
        player.containerMenu.setCarried(new ItemStack(Items.EMERALD, 3));
        helper.runAfterDelay(5, () -> {
            quit(player);
            helper.assertTrue(DuelManager.get(player) == null, "sessão continuou aberta");
            helper.setBlock(HOME, Blocks.STONE);
            helper.setBlock(HOME.above(), Blocks.STONE);
            ServerPlayer back = join(player.server, player.getGameProfile());
            helper.setBlock(HOME, Blocks.AIR);
            helper.setBlock(HOME.above(), Blocks.AIR);
            assertAt(helper, back, helper.getLevel(), home.add(0, 2, 0));
            assertBelongings(helper, back);
            helper.assertTrue(back.getEffect(MobEffects.REGENERATION).getDuration() == 600, "efeito perdido");
            helper.assertTrue(owned(back, Items.EMERALD) == 3, "item do cursor perdido");
            back.level().getEntitiesOfClass(ItemEntity.class, back.getBoundingBox().inflate(3)).forEach(Entity::discard);
            done(helper, back);
        });
    }

    /** Queda do servidor: vale o que o salvamento automático gravou no meio da luta, sem nenhum aviso de saída. */
    @GameTest(template = EMPTY)
    public static void serverCrashMidDuelReturnsOnNextLogin(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Vec3 home = player.position();
        start(helper, player);
        helper.runAfterDelay(5, () -> {
            Path file = player.server.getWorldPath(LevelResource.PLAYER_DATA_DIR).resolve(player.getStringUUID() + ".dat");
            try {
                player.server.getPlayerList().saveAll();
                byte[] autosave = Files.readAllBytes(file);
                quit(player);
                Files.write(file, autosave);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            ServerPlayer back = join(player.server, player.getGameProfile());
            assertAt(helper, back, helper.getLevel(), home);
            assertBelongings(helper, back);
            done(helper, back);
        });
    }

    @GameTest(template = EMPTY)
    public static void loggingInStrandedInArenaGoesToSpawn(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.teleportTo(arena(player), 5, 40, 5, 0, 0);
        quit(player);
        ServerPlayer back = join(player.server, player.getGameProfile());
        helper.assertTrue(back.level() == back.server.overworld(), "ficou preso na arena");
        assertBelongings(helper, back);
        done(helper, back);
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void commandsDuringDuelAreHarmless(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Vec3 home = player.position();
        DuelSession session = start(helper, player);
        helper.startSequence().thenExecuteAfter(2, () -> {
            command(player, "kill @s");
            helper.assertTrue(player.isAlive(), "/kill matou o jogador");
            command(player, "effect give @s minecraft:instant_damage 1 10");
            command(player, "tp @s ~ -200 ~");
        }).thenExecuteAfter(2, () -> {
            helper.assertTrue(player.isAlive() && session.arena().bounds().contains(player.position()), "não voltou do vazio");
            command(player, "tp @s 5000 60 5000");
        }).thenExecuteAfter(2, () -> {
            helper.assertTrue(session.arena().bounds().contains(player.position()), "saiu da arena por /tp");
            command(player, "gamemode creative @s");
        }).thenExecuteAfter(2, () -> {
            helper.assertTrue(DuelManager.get(player) == session && !player.getAbilities().mayfly, "voo liberado por /gamemode");
            command(player, "gamemode survival @s");
        }).thenExecuteAfter(2, () -> {
            leave(helper, player, helper.getLevel(), home);
            helper.assertTrue(!player.getAbilities().mayfly && !player.getAbilities().invulnerable, "sobrou poder do criativo");
            done(helper, player);
        });
    }

    @GameTest(template = EMPTY)
    public static void creativeStartThenSurvivalDoesNotKeepFlight(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.setGameMode(GameType.CREATIVE);
        player.getAbilities().flying = true;
        start(helper, player);
        command(player, "gamemode survival @s");
        DuelManager.leave(player);
        helper.assertTrue(!player.getAbilities().mayfly && !player.getAbilities().flying, "voando no sobrevivência");
        done(helper, player);
    }

    @GameTest(template = EMPTY)
    public static void becomingSpectatorEndsDuel(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Vec3 home = player.position();
        start(helper, player);
        command(player, "gamemode spectator @s");
        helper.runAfterDelay(2, () -> {
            assertAt(helper, player, helper.getLevel(), home);
            assertBelongings(helper, player);
            done(helper, player);
        });
    }

    @GameTest(template = EMPTY)
    public static void teleportOutKeepsBelongingsAndEffects(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.addEffect(new MobEffectInstance(MobEffects.JUMP, 600, 1));
        Vec3 elsewhere = player.position().add(0, 5, 0);
        start(helper, player);
        player.teleportTo(helper.getLevel(), elsewhere.x, elsewhere.y, elsewhere.z, 0, 0);
        helper.runAfterDelay(2, () -> {
            assertAt(helper, player, helper.getLevel(), elsewhere);
            assertBelongings(helper, player);
            helper.assertTrue(player.hasEffect(MobEffects.JUMP), "efeito perdido");
            done(helper, player);
        });
    }

    /** O aviso de fim precisa chegar depois da viagem de volta, e a experiência precisa ser reenviada. */
    @GameTest(template = EMPTY)
    public static void endNoticeFollowsReturnTrip(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        EmbeddedChannel channel = (EmbeddedChannel) player.connection.connection.channel();
        start(helper, player);
        channel.runPendingTasks();
        channel.outboundMessages().clear();
        DuelManager.leave(player);
        channel.runPendingTasks();
        int trip = -1;
        int end = -1;
        int experience = -1;
        int index = 0;
        for (Object packet : channel.outboundMessages()) {
            if (packet instanceof ClientboundRespawnPacket) {
                trip = index;
            } else if (packet instanceof ClientboundSetExperiencePacket) {
                experience = index;
            } else if (packet instanceof ClientboundCustomPayloadPacket custom && custom.getIdentifier().getNamespace().equals(ModMinecraft.MOD_ID)) {
                end = index;
            }
            index++;
        }
        helper.assertTrue(trip >= 0 && experience > trip && end > trip, "ordem: viagem " + trip + ", experiência " + experience + ", fim " + end);
        done(helper, player);
    }

    // ---- Arena ----

    @GameTest(template = EMPTY)
    public static void arenaBlocksCannotBeChangedAndAreRepaired(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.setGameMode(GameType.CREATIVE);
        DuelSession session = start(helper, player);
        ServerLevel level = arena(player);
        BlockPos floor = BlockPos.containing(player.position()).below();
        BlockPos wall = BlockPos.containing(session.arena().bounds().minX - 1, 42, 0);
        var before = level.getBlockState(floor);
        helper.assertTrue(!player.gameMode.destroyBlock(floor) && level.getBlockState(floor) == before, "quebrou o piso");
        ItemStack stone = new ItemStack(Items.STONE);
        player.setItemInHand(InteractionHand.MAIN_HAND, stone);
        player.gameMode.useItemOn(player, level, stone, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(floor.north(2)), Direction.UP, floor.north(2), false));
        helper.assertTrue(level.getBlockState(floor.north(2).above()).isAir(), "colocou bloco");
        level.explode(null, player.getX(), player.getY(), player.getZ(), 6, Level.ExplosionInteraction.TNT);
        helper.assertTrue(level.getBlockState(floor) == before, "explosão abriu o piso");
        // Comandos ainda podem mexer; o próximo duelo conserta.
        level.setBlockAndUpdate(floor, Blocks.LAVA.defaultBlockState());
        level.setBlockAndUpdate(wall, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(floor.above(3), Blocks.STONE.defaultBlockState());
        session.arena().ensureBuilt(level);
        helper.assertTrue(level.getBlockState(floor) == before && level.getBlockState(wall).is(Blocks.BARRIER)
                && level.getBlockState(floor.above(3)).isAir(), "não consertou a arena");
        DuelManager.leave(player);
        done(helper, player);
    }

    /** Mundos antigos guardam a arena com o piso anterior; ele é trocado no próximo duelo. */
    @GameTest(template = EMPTY)
    public static void oldArenaReceivesNewFloor(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        DuelSession session = start(helper, player);
        ServerLevel level = arena(player);
        BlockPos start = BlockPos.containing(session.arena().playerStart()).below();
        BlockPos plain = start.offset(4, 0, 0);
        BlockPos.betweenClosed(start.offset(-6, 0, -6), start.offset(6, 0, 6))
                .forEach(pos -> level.setBlockAndUpdate(pos, Blocks.SMOOTH_STONE.defaultBlockState()));
        session.arena().ensureBuilt(level);
        helper.assertTrue(level.getBlockState(plain).is(Blocks.SMOOTH_QUARTZ), "piso antigo continuou");
        helper.assertTrue(level.getBlockState(start).is(Blocks.SMOOTH_SANDSTONE), "sem marca na posição inicial");
        DuelManager.leave(player);
        done(helper, player);
    }

    @GameTest(template = EMPTY)
    public static void visitorsCannotHurtOrBuild(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Vec3 home = player.position();
        DuelSession session = start(helper, player);
        ServerPlayer visitor = player(helper);
        visitor.teleportTo(arena(player), player.getX() + 1, 40, player.getZ(), 0, 0);
        visitor.setGameMode(GameType.CREATIVE);
        helper.runAfterDelay(3, () -> {
            visitor.attack(player);
            visitor.attack(session.rival());
            helper.assertTrue(session.rival().isAlive() && player.getHealth() == 13, "visitante feriu alguém");
            helper.assertTrue(!visitor.gameMode.destroyBlock(BlockPos.containing(visitor.position()).below()), "visitante quebrou o piso");
            leave(helper, player, helper.getLevel(), home);
            helper.assertTrue(DuelManager.leave(visitor), "visitante preso");
            done(helper, player, visitor);
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void simultaneousDuelsDoNotMix(GameTestHelper helper) {
        ServerPlayer first = player(helper);
        ServerPlayer second = player(helper);
        ServerPlayer third = player(helper);
        Vec3 home = first.position();
        DuelSession a = start(helper, first);
        DuelSession b = start(helper, second);
        DuelSession c = start(helper, third);
        helper.assertTrue(a.arena().slot() != b.arena().slot() && b.arena().slot() != c.arena().slot() && a.arena().slot() != c.arena().slot(), "vagas repetidas");
        RivalEntity rivalA = a.rival();
        RivalEntity rivalC = c.rival();
        helper.runAfterDelay(20, () -> {
            leave(helper, second, helper.getLevel(), home);
            helper.assertTrue(b.rival().isRemoved(), "adversário esquecido");
            helper.runAfterDelay(50, () -> {
                helper.assertTrue(a.rival() == rivalA && rivalA.isAlive() && c.rival() == rivalC && rivalC.isAlive(), "um duelo mexeu no outro");
                helper.assertTrue(a.match().phase() == DuelMatch.Phase.FIGHTING && c.match().phase() == DuelMatch.Phase.FIGHTING, "a contagem recomeçou");
                leave(helper, first, helper.getLevel(), home);
                leave(helper, third, helper.getLevel(), home);
                done(helper, first, second, third);
            });
        });
    }

    /** Num mundo novo, cada vaga gera a arena na hora; o adversário não pode ser descarregado e a contagem não pode recomeçar. */
    @GameTest(template = EMPTY, timeoutTicks = 300, batch = "newArenas")
    public static void rivalStaysLoadedInBrandNewArenas(GameTestHelper helper) {
        ServerPlayer[] players = new ServerPlayer[6];
        DuelSession[] sessions = new DuelSession[players.length];
        RivalEntity[] rivals = new RivalEntity[players.length];
        for (int i = 0; i < players.length; i++) {
            players[i] = player(helper);
            sessions[i] = start(helper, players[i]);
            rivals[i] = sessions[i].rival();
        }
        helper.runAfterDelay(CombatBalance.COUNTDOWN_TICKS + 1, () -> {
            for (int i = 0; i < players.length; i++) {
                helper.assertTrue(sessions[i].rival() == rivals[i], "vaga " + i + ": adversário trocado, antigo " + rivals[i].getRemovalReason());
                helper.assertTrue(sessions[i].match().phase() == DuelMatch.Phase.FIGHTING, "vaga " + i + ": contagem recomeçou");
                DuelManager.leave(players[i]);
            }
            done(helper, players);
        });
    }

    /** O chunk do jogador só é ativado quando a fila do servidor permite; a arena não pode depender dele para manter o adversário. */
    @GameTest(template = EMPTY, timeoutTicks = 200, batch = "newArenas")
    public static void rivalSurvivesWhilePlayerChunksAreDelayed(GameTestHelper helper) {
        ServerLevel level = helper.getLevel().getServer().getLevel(TrainingArena.DIMENSION);
        TrainingArena arena = new TrainingArena(300);
        arena.keepLoaded(level);
        arena.ensureBuilt(level);
        RivalEntity rival = ModEntities.RIVAL.get().create(level);
        rival.setPos(arena.rivalStart());
        level.addFreshEntity(rival);
        helper.onEachTick(() -> rival.command(Vec3.ZERO, 0));
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(!rival.isRemoved(), "adversário removido: " + rival.getRemovalReason());
            helper.assertTrue(level.isPositionEntityTicking(rival.blockPosition()) && rival.tickCount > 40, "arena parada; ticks do adversário: " + rival.tickCount);
            rival.discard();
            arena.release(level);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 200, batch = "weather")
    public static void arenaHasNoMobsRainOrNight(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        DuelSession session = start(helper, player);
        ServerLevel level = arena(player);
        ServerLevel overworld = player.server.overworld();
        overworld.setWeatherParameters(0, 6000, true, true);
        overworld.setDayTime(18000);
        for (int i = 0; i < 40; i++) {
            NaturalSpawner.spawnCategoryForChunk(net.minecraft.world.entity.MobCategory.MONSTER, level, level.getChunkAt(player.blockPosition()),
                    (type, pos, chunk) -> true, (mob, chunk) -> { });
        }
        Mob zombie = EntityType.ZOMBIE.create(level);
        zombie.setPos(player.position());
        helper.assertTrue(!level.addFreshEntity(zombie), "zumbi entrou na arena");
        helper.runAfterDelay(100, () -> {
            helper.assertTrue(overworld.getRainLevel(1) > 0.5F, "não choveu no mundo comum");
            helper.assertTrue(level.getRainLevel(1) == 0 && level.getThunderLevel(1) == 0 && !level.isRainingAt(player.blockPosition()), "chuva na arena");
            helper.assertTrue(level.getSkyDarken() == 0, "noite na arena: " + level.getSkyDarken());
            helper.assertTrue(level.getEntitiesOfClass(Mob.class, session.arena().bounds().inflate(40)).equals(List.of(session.rival())), "há mobs na arena");
            helper.assertTrue(level.getEntitiesOfClass(LightningBolt.class, session.arena().bounds().inflate(40)).isEmpty(), "raio na arena");
            overworld.setWeatherParameters(20000000, 20000000, false, false);
            overworld.setDayTime(6000);
            DuelManager.leave(player);
            done(helper, player);
        });
    }
}
