package com.kiriknirik.zombieapocalypsepm.network;
import com.kiriknirik.zombieapocalypsepm.ZombieApocalypsePM;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
public final class ModNetwork {
 private static final String VERSION="1";
 public static final SimpleChannel CHANNEL=NetworkRegistry.newSimpleChannel(new ResourceLocation(ZombieApocalypsePM.MOD_ID,"main"),()->VERSION,VERSION::equals,VERSION::equals);
 private ModNetwork(){}
 public static void register(){
  CHANNEL.messageBuilder(ReloadPMPacket.class,0).encoder(ReloadPMPacket::encode).decoder(ReloadPMPacket::decode).consumerMainThread(ReloadPMPacket::handle).add();
  CHANNEL.messageBuilder(SwitchFireModePacket.class,1).encoder(SwitchFireModePacket::encode).decoder(SwitchFireModePacket::decode).consumerMainThread(SwitchFireModePacket::handle).add();
  CHANNEL.messageBuilder(BleedingStatusPacket.class,2).encoder(BleedingStatusPacket::encode).decoder(BleedingStatusPacket::decode).consumerMainThread(BleedingStatusPacket::handle).add();
 }
}