package poop;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.*;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;
import net.minecraftforge.common.*;
import net.minecraftforge.common.brewing.*;
import net.minecraftforge.event.*;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.*;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.*;

@Mod("poop")
public class Poop {
    static final String ID="poop";
    static final DeferredRegister<Item> ITEMS=DeferredRegister.create(ForgeRegistries.ITEMS,ID);
    static final DeferredRegister<Block> BLOCKS=DeferredRegister.create(ForgeRegistries.BLOCKS,ID);
    static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(ForgeRegistries.ENTITY_TYPES,ID);
    static final RegistryObject<Item> POOP=ITEMS.register("poop",()->new Item(new Item.Properties().food(
        new FoodProperties.Builder().nutrition(1).saturationMod(0).alwaysEat()
            .effect(()->new MobEffectInstance(MobEffects.POISON,300,1),1)
            .effect(()->new MobEffectInstance(MobEffects.CONFUSION,600),1).build())));
    static final RegistryObject<Item> BALL=ITEMS.register("ball",BallItem::new);
    static final RegistryObject<Block> GAS=BLOCKS.register("biogas",GasBlock::new);
    static final RegistryObject<Item> BOMB=ITEMS.register("biogas",()->new BlockItem(GAS.get(),new Item.Properties()));
    static final RegistryObject<EntityType<Pile>> PILE=TYPES.register("pile",()->EntityType.Builder.<Pile>of(Pile::new,MobCategory.MISC)
        .sized(.62f,.62f).clientTrackingRange(6).build("poop:pile"));
    static final RegistryObject<EntityType<Ball>> SHOT=TYPES.register("ball",()->EntityType.Builder.<Ball>of(Ball::new,MobCategory.MISC)
        .sized(.25f,.25f).clientTrackingRange(4).updateInterval(10).build("poop:ball"));
    static final RegistryObject<EntityType<Gas>> PRIMED=TYPES.register("biogas",()->EntityType.Builder.<Gas>of(Gas::new,MobCategory.MISC)
        .sized(.98f,.98f).fireImmune().clientTrackingRange(10).build("poop:biogas"));

    static final RegistryObject<Block> HEAP=BLOCKS.register("heap",Heap::new);
    static final RegistryObject<Item> HEAP_ITEM=ITEMS.register("heap",()->new BlockItem(HEAP.get(),new Item.Properties()));

    static class Heap extends Block {
        static final VoxelShape CUSHION=Block.box(0,0,0,16,14.4,16);
        Heap(){super(BlockBehaviour.Properties.of().strength(.35f).sound(SoundType.MUD)
                .dynamicShape().noOcclusion().isSuffocating((s,l,p)->false).isViewBlocking((s,l,p)->false));}
        public VoxelShape getCollisionShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext context){
            if(context instanceof EntityCollisionContext c&&c.getEntity()!=null&&c.getEntity().fallDistance>1f)
                return CUSHION;
            return Shapes.empty();
        }
        public VoxelShape getVisualShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext context){return Shapes.empty();}
        static void landing(Entity x){
            x.resetFallDistance();
            if(x instanceof LivingEntity t&&!t.level().isClientSide&&t.getMobType()!=MobType.UNDEAD)
                effects(t,5,0,15);
        }
        public void fallOn(Level l,BlockState s,BlockPos p,Entity x,float distance){landing(x);}
        public void entityInside(BlockState s,Level l,BlockPos p,Entity x){
            if(x.fallDistance>.5f)landing(x);
            x.resetFallDistance();
            if(x instanceof LivingEntity t&&t.getMobType()!=MobType.UNDEAD)
                x.makeStuckInBlock(s,new Vec3(.9,1.5,.9));
        }
    }
    @SubscribeEvent public void buried(LivingEvent.LivingTickEvent event){
        LivingEntity t=event.getEntity();
        if(t.level().isClientSide||t.getMobType()==MobType.UNDEAD||t.isSpectator()||!t.isAlive())return;
        if(t.level().getBlockState(BlockPos.containing(t.getEyePosition())).is(HEAP.get())){
            var blindness=t.getEffect(MobEffects.BLINDNESS);
            if(blindness==null||(!blindness.isInfiniteDuration()&&blindness.getDuration()<30))
                t.addEffect(new MobEffectInstance(MobEffects.BLINDNESS,40));
            if(t.tickCount%10==0)t.hurt(t.damageSources().inWall(),1);
            if(!t.hasEffect(MobEffects.POISON)||t.getEffect(MobEffects.POISON).getAmplifier()<1||
                t.getEffect(MobEffects.POISON).getDuration()<24)t.addEffect(new MobEffectInstance(MobEffects.POISON,60,1));
            if(!t.hasEffect(MobEffects.CONFUSION)||t.getEffect(MobEffects.CONFUSION).getDuration()<180)
                t.addEffect(new MobEffectInstance(MobEffects.CONFUSION,220));
        }
    }

    // Preserve Forge registry references from pre-release worlds.
    @SubscribeEvent public void migrate(MissingMappingsEvent event){
        remap(event,ForgeRegistries.ITEMS);
        remap(event,ForgeRegistries.BLOCKS);
        remap(event,ForgeRegistries.ENTITY_TYPES);
    }
    private static <T> void remap(MissingMappingsEvent event,IForgeRegistry<T> registry){
        for(var missing:event.getMappings(registry.getRegistryKey(),"animalpoop")){
            var key=new net.minecraft.resources.ResourceLocation(ID,missing.getKey().getPath());
            if(registry.containsKey(key))missing.remap(registry.getValue(key));
        }
    }
    public Poop(){
        var bus=FMLJavaModLoadingContext.get().getModEventBus();
        BLOCKS.register(bus); ITEMS.register(bus); TYPES.register(bus);
        bus.addListener(this::setup); bus.addListener(this::tabs);
        MinecraftForge.EVENT_BUS.register(this);
    }
    void tabs(BuildCreativeModeTabContentsEvent e){
        if(e.getTabKey()==CreativeModeTabs.INGREDIENTS)e.accept(POOP.get());
        if(e.getTabKey()==CreativeModeTabs.NATURAL_BLOCKS)e.accept(HEAP_ITEM.get());
        if(e.getTabKey()==CreativeModeTabs.COMBAT)e.accept(BALL.get());
        if(e.getTabKey()==CreativeModeTabs.REDSTONE_BLOCKS)e.accept(BOMB.get());
    }
    void setup(FMLCommonSetupEvent e){
        e.enqueueWork(()->BrewingRecipeRegistry.addRecipe(new IBrewingRecipe(){
            public boolean isInput(ItemStack s){return (s.is(Items.POTION)||s.is(Items.SPLASH_POTION)||s.is(Items.LINGERING_POTION))&&PotionUtils.getPotion(s)==Potions.AWKWARD;}
            public boolean isIngredient(ItemStack s){return s.is(POOP.get());}
            public ItemStack getOutput(ItemStack s,ItemStack i){
                return isInput(s)&&isIngredient(i)?PotionUtils.setPotion(new ItemStack(s.getItem()),Potions.POISON):ItemStack.EMPTY;
            }
        }));
    }
    @SubscribeEvent public void animal(LivingEvent.LivingTickEvent e){
        if(e.getEntity() instanceof Animal a && a.level() instanceof ServerLevel l && a.isAlive() && a.getRandom().nextInt(6000)==0){
            Pile p=new Pile(PILE.get(),l);
            p.getEntityData().set(Pile.LOG,l.random.nextBoolean());
            p.moveTo(a.getX(),a.getY()+.05,a.getZ(),l.random.nextFloat()*360,0);
            l.addFreshEntity(p);
        }
    }
    static void effects(LivingEntity target,int poison,int amp,int nausea){
        target.addEffect(new MobEffectInstance(MobEffects.POISON,poison*20,amp));
        target.addEffect(new MobEffectInstance(MobEffects.CONFUSION,nausea*20));
    }
    static void splat(ServerLevel l,Entity p){
        l.sendParticles(new ItemParticleOption(ParticleTypes.ITEM,new ItemStack(BALL.get())),p.getX(),p.getY()+.2,p.getZ(),24,.23,.2,.23,.12);
        l.playSound(null,p.blockPosition(),SoundEvents.SLIME_SQUISH,SoundSource.NEUTRAL,.7f,.8f);
    }
    public static class Pile extends Entity {
        private int ageTicks;
        static final EntityDataAccessor<Boolean> LOG=SynchedEntityData.defineId(Pile.class,EntityDataSerializers.BOOLEAN);
        public Pile(EntityType<? extends Pile> t,Level l){super(t,l);}
        protected void defineSynchedData(){entityData.define(LOG,false);}
        protected void addAdditionalSaveData(CompoundTag n){n.putInt("Age",ageTicks);n.putBoolean("Log",entityData.get(LOG));}
        protected void readAdditionalSaveData(CompoundTag n){ageTicks=Math.max(0,n.getInt("Age"));entityData.set(LOG,n.getBoolean("Log"));}
        public boolean isPickable(){return !isRemoved();}
        public void tick(){
            super.tick();
            if(isInWaterOrBubble()){
                dropOnce();
                if(isRemoved())return;
            }
            if(level() instanceof ServerLevel l && !isRemoved() && ++ageTicks>=24000){
                BlockPos target=blockPosition();
                ItemStack meal=new ItemStack(Items.BONE_MEAL);
                if(BoneMealItem.growCrop(meal,l,target) || BoneMealItem.growCrop(meal,l,target=target.below()))
                    l.levelEvent(1505,target,0);
                discard();
                return;
            }
            if(!isNoGravity())setDeltaMovement(getDeltaMovement().add(0,-.04,0));
            move(MoverType.SELF,getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(.98));
        }
        private void dropOnce(){
            if(level().isClientSide||isRemoved())return;
            if(spawnAtLocation(POOP.get())!=null)discard();
        }
        @Override public void move(MoverType type,Vec3 motion){
            super.move(type,motion);
            if(type==MoverType.PISTON&&motion.lengthSqr()>0)dropOnce();
        }
        public InteractionResult interact(Player player,InteractionHand hand){
            dropOnce();
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        public boolean hurt(DamageSource s,float amount){
            if(isRemoved())return false;
            if(level() instanceof ServerLevel l){
                if(s.getDirectEntity()!=null){
                    splat(l,this);
                    for(var t:l.getEntitiesOfClass(LivingEntity.class,getBoundingBox().inflate(3),x->x.isAlive()&&!x.isSpectator()&&distanceToSqr(x)<=9))
                        effects(t,5,0,15);
                }
                discard();
            }
            return true;
        }
    }
    static class BallItem extends Item{
        BallItem(){super(new Properties().stacksTo(16));}
        public InteractionResultHolder<ItemStack> use(Level l,Player p,InteractionHand h){
            var s=p.getItemInHand(h);
            l.playSound(null,p.blockPosition(),SoundEvents.SNOWBALL_THROW,SoundSource.PLAYERS,.5f,1);
            if(!l.isClientSide){
                Ball b=new Ball(p,l);
                b.shootFromRotation(p,p.getXRot(),p.getYRot(),0,1.5f,1);
                l.addFreshEntity(b);
                if(!p.getAbilities().instabuild)s.shrink(1);
            }
            return InteractionResultHolder.sidedSuccess(s,l.isClientSide);
        }
    }
    public static class Ball extends ThrowableItemProjectile{
        public Ball(EntityType<? extends Ball> t,Level l){super(t,l);}
        Ball(LivingEntity p,Level l){super(SHOT.get(),p,l);}
        protected Item getDefaultItem(){return BALL.get();}
        protected void onHit(HitResult hit){
            super.onHit(hit);
            if(level() instanceof ServerLevel l){
                if(hit instanceof EntityHitResult r&&r.getEntity() instanceof LivingEntity t&&!t.isInvertedHealAndHarm()&&t.getMobType()!=MobType.UNDEAD)
                    effects(t,10,0,30);
                splat(l,this);discard();
            }
        }
    }
    static class GasBlock extends TntBlock{
        GasBlock(){super(BlockBehaviour.Properties.copy(Blocks.TNT));}
        public void onCaughtFire(BlockState s,Level l,BlockPos p,Direction d,LivingEntity owner){
            if(l.isClientSide)return;
            Gas gas=new Gas(l,p,owner);l.addFreshEntity(gas);
            l.playSound(null,p,SoundEvents.TNT_PRIMED,SoundSource.BLOCKS,1,1);
        }
        public void wasExploded(Level l,BlockPos p,Explosion e){
            if(!l.isClientSide){
                Gas gas=new Gas(l,p,e.getIndirectSourceEntity());
                gas.setFuse(10+l.random.nextInt(20));l.addFreshEntity(gas);
            }
        }
    }
    public static class Gas extends PrimedTnt{
        private LivingEntity igniter;
        public Gas(EntityType<? extends PrimedTnt> t,Level l){super(t,l);}
        Gas(Level l,BlockPos p,LivingEntity owner){
            this(PRIMED.get(),l);igniter=owner;
            setPos(p.getX()+.5,p.getY(),p.getZ()+.5);
            double angle=l.random.nextDouble()*Math.PI*2;
            setDeltaMovement(-Math.sin(angle)*.02,.2,-Math.cos(angle)*.02);
            setFuse(80);
        }
        public LivingEntity getOwner(){return igniter;}
        public void tick(){
            // Let vanilla handle movement and smoke, intercept the final fuse tick.
            boolean end=getFuse()<=1;
            if(end)setFuse(2);
            super.tick();
            if(end){
                discard();
                if(!level().isClientSide)level().explode(this,getX(),getY(.0625),getZ(),4f,Level.ExplosionInteraction.NONE);
            }
        }
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public void damage(LivingDamageEvent e){
        if(e.getAmount()>0&&e.getSource().getDirectEntity() instanceof Gas&&e.getEntity().getMobType()!=MobType.UNDEAD)
            effects(e.getEntity(),30,1,60);
    }
    static boolean add(Level l,BlockPos p){
        var s=l.getBlockState(p);
        if(!s.is(Blocks.COMPOSTER))return false;
        int old=s.getValue(ComposterBlock.LEVEL);
        if(old>=7)return false;
        int next=Math.min(7,old+2);
        l.setBlockAndUpdate(p,s.setValue(ComposterBlock.LEVEL,next));
        if(next==7)l.scheduleTick(p,Blocks.COMPOSTER,20);
        l.levelEvent(1500,p,1);
        return true;
    }
    static void collect(Level l,BlockPos p){
        var box=new AABB(p).inflate(4,2,4);
        var piles=l.getEntitiesOfClass(Pile.class,box,x->!x.isRemoved()&&box.contains(x.position()));
        piles.sort(Comparator.comparingDouble(x->x.distanceToSqr(Vec3.atCenterOf(p))));
        for(var pile:piles){
            if(!add(l,p))break;
            pile.discard();
        }
    }
    private boolean sneakUse(PlayerInteractEvent e,BlockHitResult hit){
        Player player=e.getEntity();
        ItemStack stack=e.getItemStack();
        if(!player.isShiftKeyDown()||player.isSpectator()||(!stack.is(POOP.get())&&!stack.is(Items.PAPER)))return false;
        Level level=e.getLevel();
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        if(level.isClientSide)return true;
        if(stack.is(Items.PAPER)){
            if(player.spawnAtLocation(POOP.get())==null)return true;
        }else{
            Vec3 pos=player.position();
            if(hit!=null){
                Direction face=hit.getDirection();
                pos=hit.getLocation().add(face.getStepX()*.32,face==Direction.UP?.001:face==Direction.DOWN?-.63:-.31,face.getStepZ()*.32);
            }
            BlockPos target=BlockPos.containing(pos);
            if(!player.mayBuild()||!level.mayInteract(player,target)||!level.isInWorldBounds(target))return true;
            Pile pile=new Pile(PILE.get(),level);
            pile.moveTo(pos.x,pos.y,pos.z,player.getYRot(),0);
            if(!level.noCollision(pile,pile.getBoundingBox()))return true;
            pile.getEntityData().set(Pile.LOG,level.random.nextBoolean());
            if(!level.addFreshEntity(pile))return true;
        }
        if(!player.getAbilities().instabuild)stack.shrink(1);
        return true;
    }
    @SubscribeEvent public void useItem(PlayerInteractEvent.RightClickItem e){
        sneakUse(e,null);
    }
    @SubscribeEvent public void click(PlayerInteractEvent.RightClickBlock e){
        if(sneakUse(e,e.getHitVec()))return;
        Level l=e.getLevel();BlockPos p=e.getPos();var s=e.getItemStack();
        if(!l.getBlockState(p).is(Blocks.COMPOSTER)||e.getEntity().isSpectator()||!e.getEntity().mayBuild())return;
        boolean shovel=s.canPerformAction(ToolActions.SHOVEL_DIG);
        if(!shovel&&!s.is(POOP.get()))return;
        e.setCanceled(true);e.setCancellationResult(InteractionResult.sidedSuccess(l.isClientSide));
        if(!l.isClientSide){
            if(shovel){
                var state=l.getBlockState(p);
                if(state.getValue(ComposterBlock.LEVEL)==8)
                    ComposterBlock.extractProduce(e.getEntity(),state,l,p);
                else collect(l,p);
            }
            else if(add(l,p)&&!e.getEntity().getAbilities().instabuild)s.shrink(1);
        }
    }
    private final Map<Level,Set<BlockPos>> powered=new WeakHashMap<>();
    @SubscribeEvent public void notify(BlockEvent.NeighborNotifyEvent e){
        if(!(e.getLevel() instanceof ServerLevel l))return;
        for(Direction d:e.getNotifiedSides()){
            BlockPos near=e.getPos().relative(d);
            check(l,near);
            if(l.hasChunkAt(near)&&l.getBlockState(near).isRedstoneConductor(l,near))
                for(Direction side:Direction.values())if(side!=d.getOpposite())check(l,near.relative(side));
        }
    }
    void check(ServerLevel l,BlockPos p){
        if(!l.hasChunkAt(p))return;
        var state=l.getBlockState(p);
        if(!state.is(Blocks.COMPOSTER))return;
        var set=powered.computeIfAbsent(l,k->new HashSet<>());
        if(!l.hasNeighborSignal(p))set.remove(p);
        else if(set.add(p.immutable()))collect(l,p);
    }
    @SubscribeEvent public void broken(BlockEvent.BreakEvent e){
        if(e.getLevel() instanceof ServerLevel l&&powered.containsKey(l))powered.get(l).remove(e.getPos());
    }
}

