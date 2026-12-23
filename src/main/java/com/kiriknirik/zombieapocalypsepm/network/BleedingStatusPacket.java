package com.kiriknirik.zombieapocalypsepm.network;

import com.kiriknirik.zombieapocalypsepm.client.PMClientEvents;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server-authoritative bleeding state used by the client HUD. */
public final class BleedingStatusPacket {
    private final boolean bleeding;

    public BleedingStatusPacket(boolean bleeding) {
        this.bleeding = bleeding;
    }

    public static void encode(BleedingStatusPacket message, FriendlyByteBuf buffer) {
        buffer.writeBoolean(message.bleeding);
    }

    public static BleedingStatusPacket decode(FriendlyByteBuf buffer) {
        return new BleedingStatusPacket(buffer.readBoolean());
    }

    public static void handle(BleedingStatusPacket message, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(
                Dist.CLIENT, () -> () -> PMClientEvents.setBleeding(message.bleeding)));
        context.setPacketHandled(true);
    }
}
