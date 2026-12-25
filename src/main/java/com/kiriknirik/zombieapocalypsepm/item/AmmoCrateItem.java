package com.kiriknirik.zombieapocalypsepm.item;

import com.kiriknirik.zombieapocalypsepm.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.RegistryObject;

/**
 * Opens immediately on right-click and grants one random ammunition type.
 */
public final class AmmoCrateItem extends Item {
    private static final AmmoReward[] COMMON_REWARDS = {
            new AmmoReward(ModItems.PM_AMMO, 20),
            new AmmoReward(ModItems.SHOTGUN_SHELL, 15),
            new AmmoReward(ModItems.AKSU_AMMO, 20),
            new AmmoReward(ModItems.MP5_AMMO, 20),
            new AmmoReward(ModItems.SKS_AMMO, 20),
            new AmmoReward(ModItems.M1_CARBINE_AMMO, 20)
    };

    private static final AmmoReward[] RARE_REWARDS = {
            new AmmoReward(ModItems.GLOCK_AMMO, 15),
            new AmmoReward(ModItems.NAGANT_M1895_AMMO, 15),
            new AmmoReward(ModItems.COLT_PYTHON_AMMO, 15),
            new AmmoReward(ModItems.BERETTA_92FS_AMMO, 15),
            new AmmoReward(ModItems.P90_AMMO, 15),
            new AmmoReward(ModItems.WINCHESTER_AMMO, 15)
    };

    private static final AmmoReward[] EXCLUSIVE_REWARDS = {
            new AmmoReward(ModItems.AK47_AMMO, 10),
            new AmmoReward(ModItems.VSS_AMMO, 10),
            new AmmoReward(ModItems.MP5_ARMOR_PIERCING_AMMO, 10)
    };

    public AmmoCrateItem(Properties properties) {
        super(properties.stacksTo(16));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack crate = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.sidedSuccess(crate, true);
        }
        if (!(player instanceof ServerPlayer) || player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(crate);
        }

        AmmoReward reward = rollReward(player.getRandom());
        ItemStack ammunition = new ItemStack(reward.item().get(), reward.count());
        Component ammunitionName = ammunition.getHoverName();

        if (!player.getAbilities().instabuild) {
            crate.shrink(1);
        }

        // Inventory.add may leave a remainder when the inventory is full.
        // Drop only that remainder so that no ammunition is lost.
        if (!player.getInventory().add(ammunition) && !ammunition.isEmpty()) {
            player.drop(ammunition, false);
        }

        player.getCooldowns().addCooldown(this, 8);
        level.playSound(null, player.blockPosition(), SoundEvents.CHEST_OPEN,
                SoundSource.PLAYERS, 0.8F, 1.0F);
        player.displayClientMessage(
                Component.literal("§aПОЛУЧЕНО: §f" + reward.count() + " × ").append(ammunitionName),
                true);

        return InteractionResultHolder.sidedSuccess(crate, false);
    }

    private static AmmoReward rollReward(RandomSource random) {
        int categoryRoll = random.nextInt(100);
        AmmoReward[] rewards;
        if (categoryRoll < 65) {
            rewards = COMMON_REWARDS;
        } else if (categoryRoll < 90) {
            rewards = RARE_REWARDS;
        } else {
            rewards = EXCLUSIVE_REWARDS;
        }
        return rewards[random.nextInt(rewards.length)];
    }

    private record AmmoReward(RegistryObject<Item> item, int count) {}
}
