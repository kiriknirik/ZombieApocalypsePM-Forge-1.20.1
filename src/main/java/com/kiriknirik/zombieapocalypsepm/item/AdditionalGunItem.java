package com.kiriknirik.zombieapocalypsepm.item;
import com.kiriknirik.zombieapocalypsepm.ZombieWorldEvents;import com.kiriknirik.zombieapocalypsepm.registry.ModItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraft.core.particles.ParticleTypes;import net.minecraft.server.level.ServerLevel;import net.minecraft.sounds.SoundEvents;import net.minecraft.sounds.SoundSource;import net.minecraft.world.InteractionHand;import net.minecraft.world.InteractionResultHolder;import net.minecraft.world.entity.Entity;import net.minecraft.world.entity.LivingEntity;import net.minecraft.world.entity.player.Player;import net.minecraft.world.item.Item;import net.minecraft.world.item.ItemStack;import net.minecraft.world.level.ClipContext;import net.minecraft.world.level.Level;import net.minecraft.world.phys.AABB;import net.minecraft.world.phys.HitResult;import net.minecraft.world.phys.Vec3;
@Mod.EventBusSubscriber(modid = "zombieapocalypsepm")
public final class AdditionalGunItem extends Item{
    @Override
    public boolean shouldCauseReequipAnimation(net.minecraft.world.item.ItemStack oldStack,
            net.minecraft.world.item.ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }

 public enum Kind{MP5,MOSBERG,GLOCK,AKSU,P90,VSS,M1_CARBINE,SKS,WINCHESTER,NAGANT_M1895,COLT_PYTHON,BERETTA_92FS,APS,BIZON,SAIGA_12} private static final String AMMO="AdditionalGunAmmo",MODE="GlockBurstMode",PUMPED="MosbergPumped",P90_RATE="P90RatePhase",AKSU_RATE="AKSURatePhase",BURST_REMAINING="GlockBurstShotsRemaining",BURST_NEXT_TICK="GlockBurstNextShotTick";private static final int GLOCK_BURST_INTERVAL_TICKS=2;private final Kind kind;
 public AdditionalGunItem(Properties p,Kind k){super(p);kind=k;}public Kind getKind(){return kind;}public int capacity(){return kind==Kind.NAGANT_M1895?7:kind==Kind.COLT_PYTHON?6:kind==Kind.BERETTA_92FS?15:kind==Kind.APS?20:kind==Kind.BIZON?64:kind==Kind.SAIGA_12?8:kind==Kind.WINCHESTER?7:kind==Kind.SKS?10:kind==Kind.M1_CARBINE?15:kind==Kind.VSS?15:kind==Kind.P90?50:kind==Kind.MP5?25:kind==Kind.MOSBERG?6:kind==Kind.AKSU?30:17;}public int accuracy(){return kind==Kind.NAGANT_M1895?76:kind==Kind.COLT_PYTHON?90:kind==Kind.BERETTA_92FS?80:kind==Kind.APS?74:kind==Kind.BIZON?72:kind==Kind.SAIGA_12?68:kind==Kind.WINCHESTER?88:kind==Kind.SKS?89:kind==Kind.M1_CARBINE?86:kind==Kind.VSS?90:kind==Kind.P90?80:kind==Kind.MP5?69:kind==Kind.MOSBERG?75:kind==Kind.AKSU?78:63;}private int cooldown(ItemStack stack){if(kind==Kind.P90){boolean phase=stack.getOrCreateTag().getBoolean(P90_RATE);stack.getOrCreateTag().putBoolean(P90_RATE,!phase);return phase?3:2;}if(kind==Kind.AKSU){boolean phase=stack.getOrCreateTag().getBoolean(AKSU_RATE);stack.getOrCreateTag().putBoolean(AKSU_RATE,!phase);return phase?4:3;}return kind==Kind.BIZON?2:kind==Kind.SAIGA_12?22:kind==Kind.NAGANT_M1895?9:kind==Kind.COLT_PYTHON?10:kind==Kind.BERETTA_92FS?6:kind==Kind.APS?2:kind==Kind.WINCHESTER?12:kind==Kind.SKS?10:kind==Kind.M1_CARBINE?9:kind==Kind.VSS?6:kind==Kind.MP5?3:kind==Kind.MOSBERG?18:7;}private int reloadTicks(){return kind==Kind.BIZON?18:kind==Kind.SAIGA_12?16:kind==Kind.NAGANT_M1895?16:kind==Kind.COLT_PYTHON?16:kind==Kind.BERETTA_92FS?12:kind==Kind.APS?12:kind==Kind.WINCHESTER?16:kind==Kind.SKS?14:kind==Kind.M1_CARBINE?14:kind==Kind.P90?11:kind==Kind.MP5?10:kind==Kind.MOSBERG?16:kind==Kind.AKSU?16:kind==Kind.VSS?14:13;}private int damage(){return kind==Kind.COLT_PYTHON?14:kind==Kind.NAGANT_M1895?9:kind==Kind.BERETTA_92FS?8:kind==Kind.APS?6:kind==Kind.WINCHESTER?11:kind==Kind.SKS?12:kind==Kind.M1_CARBINE?10:kind==Kind.VSS?18:kind==Kind.P90?8:kind==Kind.MP5?7:8;}private float headshotMultiplier(){return kind==Kind.AKSU?2.75F:(kind==Kind.MP5||kind==Kind.P90)?1.5F:2.0F;}
 public static int getAmmo(ItemStack s){return Math.max(0,Math.min(64,s.getOrCreateTag().getInt(AMMO)));}private void setAmmo(ItemStack s,int n){s.getOrCreateTag().putInt(AMMO,Math.max(0,Math.min(capacity(),n)));}public static boolean isBurst(ItemStack s){return s.getOrCreateTag().getBoolean(MODE);}public static boolean isPumped(ItemStack s){return s.getOrCreateTag().getBoolean(PUMPED);}
 public static void reloadOrPump(Player p){ItemStack s=p.getMainHandItem();if(!(s.getItem() instanceof AdditionalGunItem g)||p.getCooldowns().isOnCooldown(g))return;if(g.kind==Kind.MOSBERG&&!isPumped(s)){s.getOrCreateTag().putBoolean(PUMPED,true);p.getCooldowns().addCooldown(g,8);p.level().playSound(null,p.blockPosition(),SoundEvents.LEVER_CLICK,SoundSource.PLAYERS,.7F,.8F);return;}boolean armorPiercing=false;Item ammo;if(g.kind==Kind.MP5){armorPiercing=s.getOrCreateTag().getBoolean("MP5ArmorPiercingMagazine");if(getAmmo(s)==0){Item ap=ModItems.MP5_ARMOR_PIERCING_AMMO.get();boolean hasAp=false;for(int i=0;i<p.getInventory().getContainerSize();i++)if(p.getInventory().getItem(i).is(ap)){hasAp=true;break;}armorPiercing=hasAp;s.getOrCreateTag().putBoolean("MP5ArmorPiercingMagazine",armorPiercing);}ammo=armorPiercing?ModItems.MP5_ARMOR_PIERCING_AMMO.get():ModItems.MP5_AMMO.get();}else ammo=(g.kind==Kind.MOSBERG||g.kind==Kind.SAIGA_12)?ModItems.SHOTGUN_SHELL.get():g.kind==Kind.BIZON?ModItems.PM_AMMO.get():g.kind==Kind.AKSU?ModItems.AKSU_AMMO.get():g.kind==Kind.P90?ModItems.P90_AMMO.get():g.kind==Kind.VSS?ModItems.VSS_AMMO.get():g.kind==Kind.M1_CARBINE?ModItems.M1_CARBINE_AMMO.get():g.kind==Kind.SKS?ModItems.SKS_AMMO.get():g.kind==Kind.WINCHESTER?ModItems.WINCHESTER_AMMO.get():g.kind==Kind.NAGANT_M1895?ModItems.NAGANT_M1895_AMMO.get():g.kind==Kind.COLT_PYTHON?ModItems.COLT_PYTHON_AMMO.get():g.kind==Kind.APS?ModItems.PM_AMMO.get():g.kind==Kind.BERETTA_92FS?ModItems.BERETTA_92FS_AMMO.get():ModItems.GLOCK_AMMO.get();int need=g.capacity()-getAmmo(s),avail=0;for(int i=0;i<p.getInventory().getContainerSize();i++){ItemStack a=p.getInventory().getItem(i);if(a.is(ammo))avail+=a.getCount();}int load=Math.min(need,avail);if(load<=0)return;int left=load;for(int i=0;i<p.getInventory().getContainerSize()&&left>0;i++){ItemStack a=p.getInventory().getItem(i);if(a.is(ammo)){int n=Math.min(left,a.getCount());a.shrink(n);left-=n;}}g.setAmmo(s,getAmmo(s)+load);p.getCooldowns().addCooldown(g,g.reloadTicks());p.getInventory().setChanged();p.level().playSound(null,p.blockPosition(),SoundEvents.IRON_DOOR_CLOSE,SoundSource.PLAYERS,.55F,1.1F);}
 public static void toggleGlockMode(Player p){ItemStack s=p.getMainHandItem();if(!(s.getItem() instanceof AdditionalGunItem g)||g.kind!=Kind.GLOCK)return;boolean b=!isBurst(s);s.getOrCreateTag().putBoolean(MODE,b);p.displayClientMessage(net.minecraft.network.chat.Component.literal(b?"Glock 17: очередь по 3":"Glock 17: одиночный режим"),true);}
 @Override
 public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) {
  ItemStack s = p.getItemInHand(h);
  if (!WeaponDurability.canFire(s, p) || p.getCooldowns().isOnCooldown(this)
      || getAmmo(s) <= 0) {
   return InteractionResultHolder.fail(s);
  }
  if (kind == Kind.MOSBERG && !isPumped(s)) return InteractionResultHolder.fail(s);
  boolean threeRoundBurst = kind == Kind.GLOCK && isBurst(s);
  if (!l.isClientSide && l instanceof ServerLevel server) {
   if (threeRoundBurst) {
    int burstCount = p.getAbilities().instabuild ? 3 : Math.min(3, getAmmo(s));
    if (!p.getAbilities().instabuild) setAmmo(s, getAmmo(s) - 1);
    fire(server, p);
    WeaponDurability.damageShot(s, p);
    int remaining = burstCount - 1;
    if (remaining > 0 && !WeaponDurability.isBroken(s)) {
     s.getOrCreateTag().putInt(BURST_REMAINING, remaining);
     s.getOrCreateTag().putLong(BURST_NEXT_TICK, server.getGameTime() + GLOCK_BURST_INTERVAL_TICKS);
    } else {
     clearGlockBurst(s);
    }
   } else {
    if (!p.getAbilities().instabuild) setAmmo(s, getAmmo(s) - 1);
    fire(server, p);
    WeaponDurability.damageShot(s, p);
   }
   if (kind == Kind.MP5 && getAmmo(s) == 0) s.getOrCreateTag().putBoolean("MP5ArmorPiercingMagazine", false);
   if (kind == Kind.MOSBERG) s.getOrCreateTag().putBoolean(PUMPED, false);
  }
  p.getCooldowns().addCooldown(this, cooldown(s));
  return InteractionResultHolder.sidedSuccess(s, l.isClientSide());
 }

 @Override
 public void appendHoverText(ItemStack stack, net.minecraft.world.level.Level level,
                             java.util.List<net.minecraft.network.chat.Component> tooltip,
                             net.minecraft.world.item.TooltipFlag flag) {
  super.appendHoverText(stack, level, tooltip, flag);
  WeaponDurability.appendTooltip(stack, tooltip);
 }
 private void fire(ServerLevel l,Player p){boolean apMagazine=kind==Kind.MP5&&p.getMainHandItem().getOrCreateTag().getBoolean("MP5ArmorPiercingMagazine");Vec3 st=p.getEyePosition(),d=apMagazine?p.getLookAngle().normalize():WeaponAccuracy.apply(l,p,p.getLookAngle().normalize(),accuracy());double range=kind==Kind.SAIGA_12?18:kind==Kind.BIZON?32:kind==Kind.NAGANT_M1895?26:kind==Kind.COLT_PYTHON?34:kind==Kind.BERETTA_92FS?30:kind==Kind.APS?26:kind==Kind.WINCHESTER?42:kind==Kind.SKS?48:kind==Kind.M1_CARBINE?40:kind==Kind.VSS?52:kind==Kind.MOSBERG?18:kind==Kind.AKSU?36:kind==Kind.P90?36:kind==Kind.MP5?32:28;Vec3 end=st.add(d.scale(range));var bh=l.clip(new ClipContext(st,end,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p));if(bh.getType()!=HitResult.Type.MISS)end=bh.getLocation();AABB box=p.getBoundingBox().expandTowards(end.subtract(st)).inflate((kind==Kind.MOSBERG||kind==Kind.SAIGA_12)?1:.45);Entity nearest=null;Vec3 point=null;double best=st.distanceToSqr(end);for(Entity e:l.getEntities(p,box,x->x instanceof LivingEntity&&x.isPickable())){var hit=e.getBoundingBox().inflate(.08).clip(st,end);if(hit.isPresent()&&st.distanceToSqr(hit.get())<best){nearest=e;point=hit.get();best=st.distanceToSqr(point);}}if(nearest instanceof LivingEntity t&&point!=null){float dmg=(kind==Kind.MOSBERG||kind==Kind.SAIGA_12)?(Math.sqrt(p.distanceToSqr(t))<=8?(kind==Kind.SAIGA_12?20F:22F):Math.sqrt(p.distanceToSqr(t))<=14?10F:4F):damage();boolean headshot=WeaponDamage.isHeadshot(t,point);boolean zombieTarget=t instanceof net.minecraft.world.entity.monster.Zombie;boolean armoredTarget=zombieTarget&&(t.getPersistentData().getBoolean("ZombieApocalypseArmored")||t.getPersistentData().getBoolean("ZombieApocalypseHeavy"));if(headshot){dmg*=headshotMultiplier();WeaponDamage.showHeadshot(l,p,point);}boolean ordinaryOrRunnerZombie=zombieTarget&&!t.getPersistentData().getBoolean("ZombieApocalypseArmored")&&!t.getPersistentData().getBoolean("ZombieApocalypseHeavy")&&!t.getPersistentData().getBoolean("ZombieApocalypseMilitaryZombie");if(kind==Kind.M1_CARBINE&&headshot&&ordinaryOrRunnerZombie){dmg=Math.max(dmg,t.getHealth()*2.0F);}boolean apRound=kind==Kind.MP5&&p.getMainHandItem().getOrCreateTag().getBoolean("MP5ArmorPiercingMagazine");float armorPenetration=kind==Kind.GLOCK?WeaponDamage.GLOCK_17_ARMOR_PENETRATION:kind==Kind.BERETTA_92FS?WeaponDamage.BERETTA_92FS_ARMOR_PENETRATION:kind==Kind.APS?WeaponDamage.APS_ARMOR_PENETRATION:kind==Kind.AKSU?WeaponDamage.AKSU_74U_ARMOR_PENETRATION:kind==Kind.WINCHESTER?WeaponDamage.WINCHESTER_1894_ARMOR_PENETRATION:kind==Kind.SKS?WeaponDamage.SKS_ARMOR_PENETRATION:kind==Kind.M1_CARBINE?WeaponDamage.M1_CARBINE_ARMOR_PENETRATION:(kind==Kind.MP5||kind==Kind.P90||kind==Kind.BIZON)?WeaponDamage.SUBMACHINE_GUN_ARMOR_PENETRATION:0.0F;boolean partialArmorPenetrator=armoredTarget&&armorPenetration>0.0F;if(apRound&&armoredTarget){dmg=headshot?27.0F:18.0F;boolean bypassArmoredReduction=t.getPersistentData().getBoolean("ZombieApocalypseArmored");if(bypassArmoredReduction)t.getPersistentData().putBoolean("ZombieApocalypseMP5APBypassArmoredReduction",true);try{t.hurt(WeaponDamage.armorPiercingFirearmDamageSource(l,p),dmg);}finally{if(bypassArmoredReduction)t.getPersistentData().remove("ZombieApocalypseMP5APBypassArmoredReduction");}}else if(partialArmorPenetrator){WeaponDamage.hurtWithPartialArmorPenetration(t,p,dmg,armorPenetration);}else{t.hurt(WeaponDamage.firearmDamageSource(l,p),dmg);}l.sendParticles(ParticleTypes.CRIT,point.x,point.y,point.z,kind==Kind.MOSBERG?7:3,.08,.08,.08,.02);}Vec3 m=st.add(d.scale(.6));l.sendParticles(ParticleTypes.SMOKE,m.x,m.y,m.z,kind==Kind.MOSBERG?7:3,.05,.05,.05,.01);l.playSound(null,p.blockPosition(),SoundEvents.FIRECHARGE_USE,SoundSource.PLAYERS,SilencerItem.adjustVolume(p.getMainHandItem(),kind==Kind.SKS?.70F:kind==Kind.M1_CARBINE?.62F:kind==Kind.VSS?.18F:kind==Kind.MOSBERG?.85F:kind==Kind.AKSU?.8F:kind==Kind.WINCHESTER?.58F:kind==Kind.NAGANT_M1895?.42F:kind==Kind.COLT_PYTHON?.90F:kind==Kind.BERETTA_92FS?.52F:kind==Kind.APS?.62F:kind==Kind.BIZON?.58F:kind==Kind.SAIGA_12?.82F:.48F),kind==Kind.AKSU?1.15F+l.random.nextFloat()*.08F:kind==Kind.P90?1.8F:kind==Kind.MP5?1.65F:kind==Kind.GLOCK?1.35F:kind==Kind.VSS?1.25F:kind==Kind.SKS?1.0F:kind==Kind.M1_CARBINE?1.05F:kind==Kind.WINCHESTER?.92F:kind==Kind.NAGANT_M1895?.92F:kind==Kind.COLT_PYTHON?.76F:kind==Kind.BERETTA_92FS?1.22F:kind==Kind.APS?1.32F:kind==Kind.BIZON?1.55F:kind==Kind.SAIGA_12?.88F:.78F);ZombieWorldEvents.reportGunshot(l,p,SilencerItem.adjustRadius(p.getMainHandItem(),kind==Kind.VSS?16:kind==Kind.MOSBERG?64:kind==Kind.AKSU?70:kind==Kind.P90?58:kind==Kind.SKS?68:kind==Kind.M1_CARBINE?60:kind==Kind.WINCHESTER?44:kind==Kind.NAGANT_M1895?44:kind==Kind.COLT_PYTHON?70:kind==Kind.BERETTA_92FS?52:kind==Kind.APS?58:kind==Kind.BIZON?70:kind==Kind.SAIGA_12?68:52));}
 @SubscribeEvent
 public static void tickGlockBurst(TickEvent.PlayerTickEvent event){
  if(event.phase!=TickEvent.Phase.END||!(event.player instanceof ServerPlayer player)||player.level().isClientSide)return;
  ItemStack held=player.getMainHandItem();
  if(!(held.getItem() instanceof AdditionalGunItem gun)||gun.kind!=Kind.GLOCK){
   for(int slot=0;slot<player.getInventory().getContainerSize();slot++)clearGlockBurst(player.getInventory().getItem(slot));
   clearGlockBurst(player.getOffhandItem());
   return;
  }
  var tag=held.getOrCreateTag();
  int remaining=tag.getInt(BURST_REMAINING);
  if(remaining<=0)return;
  long now=player.level().getGameTime();
  if(now<tag.getLong(BURST_NEXT_TICK))return;
  if(getAmmo(held)<=0 || WeaponDurability.isBroken(held)){clearGlockBurst(held);return;}
  if(!player.getAbilities().instabuild)gun.setAmmo(held,getAmmo(held)-1);
  gun.fire((ServerLevel)player.level(),player);
  WeaponDurability.damageShot(held,player);
  remaining--;
  if(remaining<=0 || WeaponDurability.isBroken(held))clearGlockBurst(held);
  else{
   tag.putInt(BURST_REMAINING,remaining);
   tag.putLong(BURST_NEXT_TICK,now+GLOCK_BURST_INTERVAL_TICKS);
  }
 }

 private static void clearGlockBurst(ItemStack stack){
  if(stack.getItem() instanceof AdditionalGunItem gun&&gun.kind==Kind.GLOCK){
   stack.getOrCreateTag().remove(BURST_REMAINING);
   stack.getOrCreateTag().remove(BURST_NEXT_TICK);
  }
 }

}
