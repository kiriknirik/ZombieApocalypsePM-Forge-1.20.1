package com.kiriknirik.zombieapocalypsepm.network;

import com.kiriknirik.zombieapocalypsepm.item.AK47Item;
import com.kiriknirik.zombieapocalypsepm.item.PMItem;
import com.kiriknirik.zombieapocalypsepm.item.DoubleBarrelItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;

public final class ReloadPMPacket {
    public ReloadPMPacket() {}
    public static void encode(ReloadPMPacket message, FriendlyByteBuf buffer) {}
    public static ReloadPMPacket decode(FriendlyByteBuf buffer) { return new ReloadPMPacket(); }
    public static void handle(ReloadPMPacket message, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null) return;
            if (player.getMainHandItem().getItem() instanceof PMItem) PMItem.reload(player);
            else if (player.getMainHandItem().getItem() instanceof DoubleBarrelItem) DoubleBarrelItem.reload(player);
            else if (player.getMainHandItem().getItem() instanceof AK47Item) AK47Item.reload(player);
        });
        context.setPacketHandled(true);
    }
}
