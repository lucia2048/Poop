package poop;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.block.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.effect.*;
import net.minecraft.core.*;
import net.minecraft.world.phys.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import static poop.Poop.*;
@Mod.EventBusSubscriber(modid="poop",value=Dist.CLIENT)
public class Qa {
 static Pile pushed,wet;
 static int drops(Level l,BlockPos pos){
   return l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new AABB(pos).inflate(1.8),x->x.getItem().is(POOP.get())).stream().mapToInt(x->x.getItem().getCount()).sum();
 }
 static void interactions(net.minecraft.server.level.ServerPlayer a,net.minecraft.server.level.ServerLevel l){
    var bus=net.minecraftforge.common.MinecraftForge.EVENT_BUS;
    var hand=InteractionHand.MAIN_HAND;
    boolean creative=a.getAbilities().instabuild;
    a.getAbilities().instabuild=false;
    a.setShiftKeyDown(true);
    var paper=new ItemStack(Items.PAPER,3);
    a.setItemInHand(hand,paper);
    var use=new net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickItem(a,hand);
    bus.post(use);
    check("paper",use.isCanceled()&&paper.getCount()==2&&drops(l,a.blockPosition())==1);
    var ground=new BlockPos(0,-61,-2);
    var hit=new BlockHitResult(new Vec3(.5,-60,-1.5),Direction.UP,ground,false);
    var block=new net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock(a,hand,ground,hit);
    bus.post(block);
    check("paperBlock",block.isCanceled()&&paper.getCount()==1&&drops(l,a.blockPosition())==2);
    var stack=new ItemStack(POOP.get(),3);
    a.setItemInHand(hand,stack);
    bus.post(new net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock(a,hand,ground,hit));
    check("placeBlock",stack.getCount()==2&&l.getEntitiesOfClass(Pile.class,new AABB(ground.above())).size()==1);
    bus.post(new net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickItem(a,hand));
    check("placeAir",stack.getCount()==1&&l.getEntitiesOfClass(Pile.class,new AABB(a.blockPosition())).size()==1);
    a.setShiftKeyDown(false);
    check("normalUse",!bus.post(new net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickItem(a,hand)));
    a.getAbilities().instabuild=creative;
    a.setItemInHand(hand,ItemStack.EMPTY);
    BlockPos p=new BlockPos(3,-60,-7);
    l.setBlockAndUpdate(p,Blocks.PISTON.defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING,Direction.EAST));
    pushed=PILE.get().create(l);pushed.moveTo(4.5,-60,-6.5);l.addFreshEntity(pushed);
    l.setBlockAndUpdate(p.west(),Blocks.REDSTONE_BLOCK.defaultBlockState());
    var w=new BlockPos(-4,-60,-7);
    wet=PILE.get().create(l);wet.moveTo(-3.5,-60,-6.5);l.addFreshEntity(wet);
    l.setBlockAndUpdate(w,Blocks.WATER.defaultBlockState());
 }

 static Mob fall,buried,immune;static boolean done;static volatile int st;static int ct;static boolean snap;
 @SubscribeEvent public static void client(TickEvent.ClientTickEvent e){
 if(e.phase!=TickEvent.Phase.END)return;
 var mc=Minecraft.getInstance();
 if(!done&&mc.screen instanceof TitleScreen&&mc.getOverlay()==null){
 done=true;var settings=new LevelSettings("QA",GameType.CREATIVE,false,Difficulty.NORMAL,true,new GameRules(),WorldDataConfiguration.DEFAULT);
 mc.options.hideGui=false;mc.createWorldOpenFlows().createFreshLevel("QA-"+System.currentTimeMillis(),settings,new WorldOptions(123L,false,false),
 reg->reg.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).createWorldDimensions());}
 if(st>80&&!snap&&mc.screen==null){snap=true;net.minecraft.client.Screenshot.grab(mc.gameDirectory,"blind120.png",mc.getMainRenderTarget(),m->System.out.println(m.getString()));}
 if(st>150||++ct>2200)mc.stop();
 }
 static void check(String label,boolean result){System.out.println("QA_RESULT "+label+" "+result);}
 @SubscribeEvent public static void server(TickEvent.ServerTickEvent e){
 if(e.phase!=TickEvent.Phase.END||e.getServer().getPlayerList().getPlayers().isEmpty())return;
 var a=e.getServer().getPlayerList().getPlayers().get(0);var l=a.serverLevel();
  if(++st==60){
 check("fall",fall.isAlive()&&fall.getHealth()>=9&&fall.hasEffect(MobEffects.CONFUSION)&&fall.hasEffect(MobEffects.POISON)&&fall.getY()<-59.9);
 System.out.println("fall detail "+fall.getHealth()+" "+fall.getY()+" "+fall.getActiveEffects());
 check("head",buried.getHealth()<10&&buried.hasEffect(MobEffects.CONFUSION)&&buried.hasEffect(MobEffects.POISON)&&buried.getEffect(MobEffects.POISON).getAmplifier()==1);
 check("immune",immune.getHealth()==20&&immune.getActiveEffects().isEmpty());
 }
 if(st==60){
   check("blindBuried",buried.hasEffect(MobEffects.BLINDNESS));
   check("eyesAbove",!fall.hasEffect(MobEffects.BLINDNESS));
   l.setBlockAndUpdate(a.blockPosition().above(),HEAP.get().defaultBlockState());
 }
 if(st==26){
    check("pistonOnce",pushed.isRemoved()&&drops(l,new BlockPos(5,-60,-7))==1);
    check("waterOnce",wet.isRemoved()&&drops(l,new BlockPos(-4,-60,-7))==1);
 }
 if(st==65)check("blindPlayer",a.hasEffect(MobEffects.BLINDNESS));
 if(st==105){
   check("blindRefresh",a.hasEffect(MobEffects.BLINDNESS)&&a.getEffect(MobEffects.BLINDNESS).getDuration()>=28);
   l.removeBlock(a.blockPosition().above(),false);
 }
 if(st==149)check("sightRestored",!a.hasEffect(MobEffects.BLINDNESS));
 if(st!=20)return;

 a.teleportTo(l,.5,-60,.5,0,40);
 l.setDayTime(1000);
 interactions(a,l);
 var pit=new BlockPos(-6,-60,0);
 for(int x=0;x<3;x++)for(int z=0;z<3;z++)l.setBlockAndUpdate(pit.offset(x,0,z),HEAP.get().defaultBlockState());
 fall=EntityType.COW.create(l);fall.moveTo(-4.5,-38,1.5);l.addFreshEntity(fall);
 var deep=new BlockPos(-9,-60,1);
 l.setBlockAndUpdate(deep,HEAP.get().defaultBlockState());l.setBlockAndUpdate(deep.above(),HEAP.get().defaultBlockState());
 buried=EntityType.COW.create(l);buried.setNoAi(true);buried.moveTo(-8.5,-60,1.5);l.addFreshEntity(buried);
 var other=deep.north(3);l.setBlockAndUpdate(other,HEAP.get().defaultBlockState());l.setBlockAndUpdate(other.above(),HEAP.get().defaultBlockState());
 immune=EntityType.HUSK.create(l);immune.setNoAi(true);immune.moveTo(-8.5,-60,-1.5);l.addFreshEntity(immune);
 l.setBlockAndUpdate(new BlockPos(2,-60,3),HEAP.get().defaultBlockState());

 var pos=new BlockPos(6,-60,0);
 l.setBlockAndUpdate(pos,Blocks.COMPOSTER.defaultBlockState());
 for(int i=0;i<5;i++){
 var p=PILE.get().create(l);p.moveTo(i<2?i:6,-60,i<2?2.1:i==4?5:2,0,0);p.getEntityData().set(Pile.LOG,i==1);l.addFreshEntity(p);}
 l.setBlockAndUpdate(pos.west(),Blocks.REDSTONE_BLOCK.defaultBlockState());
 check("redstone",l.getBlockState(pos).getValue(ComposterBlock.LEVEL)==4);
 check("compost",add(l,pos)&&add(l,pos)&&!add(l,pos)&&l.getBlockState(pos).getValue(ComposterBlock.LEVEL)==7);
 var cow=EntityType.COW.create(l);cow.moveTo(10,-60,0);l.addFreshEntity(cow);
 var ball=SHOT.get().create(l);ball.onHit(new EntityHitResult(cow));
 check("ball",cow.hasEffect(MobEffects.POISON)&&cow.getEffect(MobEffects.CONFUSION).getDuration()==600);
 var zombie=EntityType.HUSK.create(l);zombie.moveTo(11,-60,0);l.addFreshEntity(zombie);
 SHOT.get().create(l).onHit(new EntityHitResult(zombie));check("undead",!zombie.hasEffect(MobEffects.CONFUSION));
 var pile=PILE.get().create(l);pile.moveTo(10,-60,0);l.addFreshEntity(pile);pile.hurt(l.damageSources().playerAttack(a),1);
 check("splash",pile.isRemoved()&&zombie.hasEffect(MobEffects.CONFUSION));
 zombie.removeAllEffects();cow.removeAllEffects();cow.setInvulnerable(false);
 var gas=new Gas(l,new BlockPos(10,-60,4),a);l.addFreshEntity(gas);gas.setFuse(1);gas.tick();
 check("explosion",cow.getHealth()<10&&cow.hasEffect(MobEffects.CONFUSION)&&cow.getEffect(MobEffects.POISON).getAmplifier()==1);
 check("undeadBomb",zombie.getHealth()<20&&!zombie.hasEffect(MobEffects.CONFUSION));
 check("ground",l.getBlockState(new BlockPos(10,-61,4)).is(Blocks.GRASS_BLOCK));
 var out=net.minecraftforge.common.brewing.BrewingRecipeRegistry.getOutput(PotionUtils.setPotion(new ItemStack(Items.POTION),Potions.AWKWARD),new ItemStack(POOP.get()));
 check("brew",PotionUtils.getPotion(out)==Potions.POISON); var t=pos.east(10);
 l.setBlockAndUpdate(t,Blocks.COMPOSTER.defaultBlockState());
 var hit=new BlockHitResult(Vec3.atCenterOf(t),Direction.UP,t,false);
 a.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(POOP.get()));
 var click=new net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock(a,InteractionHand.MAIN_HAND,t,hit);
 net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(click);
 check("manual",click.isCanceled()&&l.getBlockState(t).getValue(ComposterBlock.LEVEL)==2);
 var extra=PILE.get().create(l);extra.moveTo(20,-58,4);l.addFreshEntity(extra);
 a.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.IRON_SHOVEL));
 net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock(a,InteractionHand.MAIN_HAND,t,hit));
 check("shovel",extra.isRemoved()&&l.getBlockState(t).getValue(ComposterBlock.LEVEL)==4);
 l.setBlockAndUpdate(t,Blocks.COMPOSTER.defaultBlockState().setValue(ComposterBlock.LEVEL,8));
 net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock(a,InteractionHand.MAIN_HAND,t,hit));
 check("shovelBone",l.getBlockState(t).getValue(ComposterBlock.LEVEL)==0&&l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new AABB(t).inflate(2),x->x.getItem().is(Items.BONE_MEAL)).size()==1);
 var crop=t.north(4);
 l.setBlockAndUpdate(crop.below(),Blocks.FARMLAND.defaultBlockState());
 l.setBlockAndUpdate(crop,Blocks.WHEAT.defaultBlockState());
 var old=PILE.get().create(l);old.moveTo(crop.getX()+.5,crop.getY(),crop.getZ()+.5);old.setNoGravity(true);
 for(int i=0;i<23999;i++)old.tick();
 var tag=new net.minecraft.nbt.CompoundTag();old.addAdditionalSaveData(tag);
 check("beforeExpiry",!old.isRemoved()&&tag.getInt("Age")==23999&&l.getBlockState(crop).getValue(CropBlock.AGE)==0);
 var after=PILE.get().create(l);after.moveTo(old.position());after.readAdditionalSaveData(tag);after.tick();
 check("expiryCrop",after.isRemoved()&&l.getBlockState(crop).getValue(CropBlock.AGE)>0);
 var floor=crop.east(2);l.setBlockAndUpdate(floor.below(),Blocks.MOSS_BLOCK.defaultBlockState());
 var moss=PILE.get().create(l);moss.moveTo(floor.getX()+.5,floor.getY(),floor.getZ()+.5);moss.readAdditionalSaveData(tag);moss.tick();
 check("expiryFloor",moss.isRemoved()&&BlockPos.betweenClosedStream(floor.offset(-3,-1,-3),floor.offset(3,-1,3)).filter(q->l.getBlockState(q).is(Blocks.MOSS_BLOCK)).count()>1);

 var pickup=PILE.get().create(l);pickup.moveTo(16,-60,0);l.addFreshEntity(pickup);
 pickup.interact(a,InteractionHand.MAIN_HAND);
 check("pickup",pickup.isRemoved()&&!l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new AABB(t).inflate(1),x->x.getItem().is(POOP.get())).isEmpty());
 var food=new ItemStack(POOP.get());food.finishUsingItem(l,a);
 check("food",a.hasEffect(MobEffects.POISON)&&a.getEffect(MobEffects.POISON).getDuration()==300&&a.getEffect(MobEffects.POISON).getAmplifier()==1&&a.getEffect(MobEffects.CONFUSION).getDuration()==600);
 a.removeAllEffects();a.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(POOP.get(),32));a.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(POOP.get(),2));
 var bpos=t.south(5);l.setBlockAndUpdate(bpos,GAS.get().defaultBlockState());
 l.setBlockAndUpdate(bpos.east(),Blocks.REDSTONE_BLOCK.defaultBlockState());
 check("ignition",l.isEmptyBlock(bpos)&&l.getEntitiesOfClass(Gas.class,new AABB(bpos)).size()==1);
 var animal=EntityType.PIG.create(l);animal.moveTo(21,-60,0);animal.getRandom().setSeed(200);
 
 for(int i=0;i<60000;i++)net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent(animal));
 int n=l.getEntitiesOfClass(Pile.class,new AABB(20,-61,-1,22,-59,1)).size();
 check("animal_"+n,n>0&&n<30);
 check("recipes",java.util.stream.Stream.of("ball","biogas","heap").allMatch(k->l.getRecipeManager().byKey(new net.minecraft.resources.ResourceLocation("poop",k)).isPresent())&&BALL.get().getMaxStackSize()==16);

 }
}
