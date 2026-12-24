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
    public WeaponCrateItem(Properties properties) {
        super(properties.stacksTo(16));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack crate = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.sidedSuccess(crate, true);
        }
        if (!(player instanceof ServerPlayer serverPlayer) || RouletteHandler.isSpinning(serverPlayer.getUUID())) {
            return InteractionResultHolder.fail(crate);
        }

        ItemStack reward = rollReward(level.random.nextInt(100));
        if (!player.getAbilities().instabuild) {
            crate.shrink(1);
        }
        RouletteHandler.start(serverPlayer.getUUID(), reward);
        player.getCooldowns().addCooldown(this, 40);
        level.playSound(null, player.blockPosition(), SoundEvents.CHEST_OPEN, SoundSource.PLAYERS, 0.8F, 1.0F);
        player.displayClientMessage(Component.literal("§6Открываем оружейный ящик..."), true);
        return InteractionResultHolder.sidedSuccess(crate, false);
    }

    private static ItemStack rollReward(int roll) {
        if (roll < 18) return new ItemStack(ModItems.PM.get());
        if (roll < 34) return new ItemStack(ModItems.GLOCK_17.get());
        if (roll < 42) return new ItemStack(ModItems.NAGANT_M1895.get());
        if (roll < 47) return new ItemStack(ModItems.COLT_PYTHON.get());
        if (roll < 57) return new ItemStack(ModItems.BERETTA_92FS.get());
        if (roll < 67) return new ItemStack(ModItems.DOUBLE_BARREL.get());
        if (roll < 74) return new ItemStack(ModItems.WINCHESTER_1894.get());
        if (roll < 82) return new ItemStack(ModItems.MOSBERG_500.get());
        if (roll < 86) return new ItemStack(ModItems.APS.get());
        if (roll < 94) return new ItemStack(ModItems.PP19_BIZON.get());
        return new ItemStack(ModItems.SAIGA_12.get());
    }

    public static final class RouletteHandler {
        private static final Map<UUID, Spin> ACTIVE = new HashMap<>();
        private RouletteHandler() {}

        public static boolean isSpinning(UUID playerId) {
            return ACTIVE.containsKey(playerId);
        }

        public static void start(UUID playerId, ItemStack reward) {
            ACTIVE.put(playerId, new Spin(reward));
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
                    ItemStack shown = preview(player.getRandom().nextInt(11));
                    player.displayClientMessage(Component.literal("§eРУЛЕТКА: §f").append(shown.getHoverName()), true);
                    player.level().playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP,
                            SoundSource.PLAYERS, 0.25F, 0.8F + spin.ticks / 90.0F);
                } else if (spin.ticks >= 36) {
                    ItemStack reward = spin.reward.copy();
                    // Inventory.add may empty the stack when insertion succeeds.
                    // Capture its display name before handing the stack to the inventory.
                    Component rewardName = reward.getHoverName();
                    if (!player.getInventory().add(reward)) {
                        player.drop(reward, false);
                    }
                    player.displayClientMessage(Component.literal("§aВЫПАЛО: §f").append(rewardName), true);
                    player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP,
                            SoundSource.PLAYERS, 0.7F, 1.15F);
                    iterator.remove();
                }
            }
        }

        private static ItemStack preview(int index) {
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
                case 9 -> new ItemStack(ModItems.PP19_BIZON.get());
                default -> new ItemStack(ModItems.SAIGA_12.get());
            };
        }

        private static final class Spin {
            private final ItemStack reward;
            private int ticks;
            private Spin(ItemStack reward) { this.reward = reward.copy(); }
        }
    }
}
