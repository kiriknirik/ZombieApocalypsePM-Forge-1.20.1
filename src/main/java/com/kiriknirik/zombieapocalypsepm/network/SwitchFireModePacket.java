package com.kiriknirik.zombieapocalypsepm.network;
import com.kiriknirik.zombieapocalypsepm.item.AdditionalGunItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;
public final class SwitchFireModePacket {
 public static void encode(SwitchFireModePacket m,FriendlyByteBuf b){}
 public static SwitchFireModePacket decode(FriendlyByteBuf b){return new SwitchFireModePacket();}
 public static void handle(SwitchFireModePacket m,Supplier<NetworkEvent.Context> s){
  NetworkEvent.Context c=s.get();c.enqueueWork(()->{ServerPlayer p=c.getSender();if(p!=null)AdditionalGunItem.toggleGlockMode(p);});c.setPacketHandled(true);
 }
}