package com.kiriknirik.zombieapocalypsepm.item;

import com.kiriknirik.zombieapocalypsepm.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class WeaponCrateItem extends Item {
    private final boolean elite;

    public WeaponCrateItem(Properties properties) {
        this(properties, false);
    }

    public WeaponCrateItem(Properties properties, boolean elite) {
        super(properties.stacksTo(16));
        this.elite = elite;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack crate = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.sidedSuccess(crate, true);
        }
        if (!(player instanceof ServerPlayer serverPlayer)
                || RouletteHandler.isSpinning(serverPlayer.getUUID())) {
            return InteractionResultHolder.fail(crate);
        }

        ItemStack reward = rollReward(level.random.nextInt(200), elite, level.random);
        if (!player.getAbilities().instabuild) {
            crate.shrink(1);
        }
        RouletteHandler.start(serverPlayer.getUUID(), reward, elite);
        player.getCooldowns().addCooldown(this, 40);
        level.playSound(null, player.blockPosition(), SoundEvents.CHEST_OPEN,
                SoundSource.PLAYERS, 0.8F, elite ? 1.15F : 1.0F);
        player.displayClientMessage(Component.literal(elite
                ? "§5Открываем элитный ящик с оружием..."
                : "§6Открываем оружейный ящик..."), true);
        return InteractionResultHolder.sidedSuccess(crate, false);
    }

    static ItemStack rollReward(int roll, boolean elite, net.minecraft.util.RandomSource random) {
        ItemStack reward;
        if (elite) {
            // The AK-47 component is exclusive to elite crates and deliberately very rare.
            if (roll < 10) return new ItemStack(ModItems.AK_PART.get());                 // 5%
            if (roll < 129) reward = new ItemStack(ModItems.PP19_BIZON.get());           // 59.5%
            else reward = new ItemStack(ModItems.VSS.get());                             // 35.5%
        } else {
            // Standard crate: Bizon is elite-only; AK-47 remains craft-only.
            // A 200-point roll allows the redistributed 2.5% increments.
            if (roll < 30) reward = new ItemStack(ModItems.PM.get());                 // 15%
            else if (roll < 56) reward = new ItemStack(ModItems.GLOCK_17.get());      // 13%
            else if (roll < 70) reward = new ItemStack(ModItems.NAGANT_M1895.get());  // 7%
            else if (roll < 80) reward = new ItemStack(ModItems.COLT_PYTHON.get());   // 5%
            else if (roll < 96) reward = new ItemStack(ModItems.BERETTA_92FS.get());  // 8%
            else if (roll < 112) reward = new ItemStack(ModItems.DOUBLE_BARREL.get());// 8%
            else if (roll < 126) reward = new ItemStack(ModItems.WINCHESTER_1894.get());// 7%
            else if (roll < 140) reward = new ItemStack(ModItems.MOSBERG_500.get());  // 7%
            else if (roll < 146) reward = new ItemStack(ModItems.APS.get());          // 3%
            else if (roll < 156) reward = new ItemStack(ModItems.SAIGA_12.get());     // 5%
            else if (roll < 172) reward = new ItemStack(ModItems.MP5.get());          // 8%
            else if (roll < 187) reward = new ItemStack(ModItems.SKS.get());          // 7.5%
            else reward = new ItemStack(ModItems.M1_CARBINE.get());                   // 6.5%
        }

        WeaponDurability.initializeLootCondition(reward, random);
        return reward;
    }

    public static final class RouletteHandler {
        private static final Map<UUID, Spin> ACTIVE = new HashMap<>();

        private RouletteHandler() {}

        public static boolean isSpinning(UUID playerId) {
            return ACTIVE.containsKey(playerId);
        }

        public static void start(UUID playerId, ItemStack reward, boolean elite) {
            ACTIVE.put(playerId, new Spin(reward, elite));
        }

        @SubscribeEvent
        public static void onServerTick(TickEvent.ServerTickEvent event) {
            if (event.phase != TickEvent.Phase.END || ACTIVE.isEmpty()) return;
            MinecraftServer server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
            if (server == null) return;

            var iterator = ACTIVE.entrySet().iterator();
            while (iterator.hasNext()) {
                var entry = iterator.next();
                ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
                Spin spin = entry.getValue();
                if (player == null || !player.isAlive()) {
                    iterator.remove();
                    continue;
                }

                spin.ticks++;
                if (spin.ticks < 36 && spin.ticks % 3 == 0) {
                    int previewCount = spin.elite ? 3 : 13;
                    ItemStack shown = preview(player.getRandom().nextInt(previewCount), spin.elite);
                    player.displayClientMessage(Component.literal("§eРУЛЕТКА: §f").append(shown.getHoverName()), true);
                    player.level().playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP,
                            SoundSource.PLAYERS, 0.25F, 0.8F + spin.ticks / 90.0F);
                } else if (spin.ticks >= 36) {
                    ItemStack reward = spin.reward.copy();
                    Component rewardName = reward.getHoverName();
                    if (!player.getInventory().add(reward)) {
                        player.drop(reward, false);
                    }
                    player.displayClientMessage(Component.literal("§aВЫПАЛО: §f").append(rewardName), true);
                    player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP,
                            SoundSource.PLAYERS, 0.7F, spin.elite ? 1.3F : 1.15F);
                    iterator.remove();
                }
            }
        }

        private static ItemStack preview(int index, boolean elite) {
            if (elite) {
                return switch (index) {
                    case 0 -> new ItemStack(ModItems.AK_PART.get());
                    case 1 -> new ItemStack(ModItems.PP19_BIZON.get());
                    default -> new ItemStack(ModItems.VSS.get());
                };
            }
            return switch (index) {
                case 0 -> new ItemStack(ModItems.PM.get());
                case 1 -> new ItemStack(ModItems.GLOCK_17.get());
                case 2 -> new ItemStack(ModItems.NAGANT_M1895.get());
                case 3 -> new ItemStack(ModItems.COLT_PYTHON.get());
                case 4 -> new ItemStack(ModItems.BERETTA_92FS.get());
                case 5 -> new ItemStack(ModItems.DOUBLE_BARREL.get());
                case 6 -> new ItemStack(ModItems.WINCHESTER_1894.get());
                case 7 -> new ItemStack(ModItems.MOSBERG_500.get());
                case 8 -> new ItemStack(ModItems.APS.get());
                case 9 -> new ItemStack(ModItems.SAIGA_12.get());
                case 10 -> new ItemStack(ModItems.MP5.get());
                case 11 -> new ItemStack(ModItems.SKS.get());
                default -> new ItemStack(ModItems.M1_CARBINE.get());
            };
        }

        private static final class Spin {
            private final ItemStack reward;
            private final boolean elite;
            private int ticks;

            private Spin(ItemStack reward, boolean elite) {
                this.reward = reward.copy();
                this.elite = elite;
            }
        }
    }
}
