package com.kiriknirik.zombieapocalypsepm.network;
import com.kiriknirik.zombieapocalypsepm.item.*;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;
public final class ReloadPMPacket {
 public ReloadPMPacket(){}
 public static void encode(ReloadPMPacket m,FriendlyByteBuf b){}
 public static ReloadPMPacket decode(FriendlyByteBuf b){return new ReloadPMPacket();}
 public static void handle(ReloadPMPacket m,Supplier<NetworkEvent.Context> s){
  NetworkEvent.Context c=s.get();c.enqueueWork(()->{ServerPlayer p=c.getSender();if(p==null)return;
   if(p.getMainHandItem().getItem() instanceof PMItem)PMItem.reload(p);
   else if(p.getMainHandItem().getItem() instanceof DoubleBarrelItem)DoubleBarrelItem.reload(p);
   else if(p.getMainHandItem().getItem() instanceof AK47Item)AK47Item.reload(p);
   else if(p.getMainHandItem().getItem() instanceof AdditionalGunItem)AdditionalGunItem.reloadOrPump(p);
  });c.setPacketHandled(true);
 }
}