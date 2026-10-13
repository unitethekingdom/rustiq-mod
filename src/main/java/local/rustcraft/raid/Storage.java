package local.rustcraft.raid;
import local.rustcraft.*;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.*;
import net.minecraft.item.*;
import net.minecraft.registry.*;
import net.minecraft.resource.featuretoggle.FeatureFlags;
import net.minecraft.screen.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.hit.*;
import net.minecraft.util.math.*;
public final class Storage {
    public static final Item SMALL=Registry.register(Registries.ITEM,Rustcraft.id("box_small"),new Item(new Item.Settings().maxCount(1)));
    public static final Item LARGE=Registry.register(Registries.ITEM,Rustcraft.id("box_large"),new Item(new Item.Settings().maxCount(1)));
    public static final ScreenHandlerType<StorageScreenHandler> SMALL_SCREEN=Registry.register(Registries.SCREEN_HANDLER,Rustcraft.id("small_storage"),new ScreenHandlerType<>((id,p)->new StorageScreenHandler(id,p,new RustContainerInventory(18)),FeatureFlags.VANILLA_FEATURES));
    public static final ScreenHandlerType<StorageScreenHandler> LARGE_SCREEN=Registry.register(Registries.SCREEN_HANDLER,Rustcraft.id("large_storage"),new ScreenHandlerType<>((id,p)->new StorageScreenHandler(id,p,new RustContainerInventory(48)),FeatureFlags.VANILLA_FEATURES));
    public static void register(){}
    public static boolean item(ItemStack s){return s.isOf(SMALL)||s.isOf(LARGE);}
    public static Box bounds(RaidKind kind,Vec3d p,float yaw){return DeployablePlacement.bounds(kind,p,yaw);}
    public static Raids.CupboardPlacement placement(net.minecraft.world.World world,PlayerEntity p,BlockHitResult hit){return placement(world,p,hit,p.isSneaking());}
    public static Raids.CupboardPlacement placement(net.minecraft.world.World world,PlayerEntity p,BlockHitResult hit,boolean snap){return DeployablePlacement.target(world,p,hit,p.getMainHandStack().isOf(SMALL)?RaidKind.BOX_SMALL:RaidKind.BOX_LARGE,snap,0);}
    public static String rejection(net.minecraft.world.World world,PlayerEntity p,RaidKind kind,Raids.CupboardPlacement placement){
        if(placement==null)return "Нужен фундамент или перекрытие";
        if(!Cupboards.canBuild(world,p,placement.position()))return "Строительство запрещено шкафом";
        var box=bounds(kind,placement.position(),placement.yaw()).contract(.015);
        if(DeployablePlacement.blocked(world,p,kind,placement.position(),placement.yaw()))return "Ящику мешает препятствие";
        if(!DeployablePlacement.supported(world,p,kind,placement.position(),placement.yaw()))return "Нужна опора под всем ящиком";
        return null;
    }
    public static void place(ServerPlayerEntity p){place(p,p.isSneaking());}
    public static void place(ServerPlayerEntity p,boolean snap){
        var stack=p.getMainHandStack();if(!item(stack))return;var w=p.getServerWorld();var hit=p.raycast(p.getBlockInteractionRange(),1,false);if(!(hit instanceof BlockHitResult block)||hit.getType()!=HitResult.Type.BLOCK)return;
        var kind=stack.isOf(SMALL)?RaidKind.BOX_SMALL:RaidKind.BOX_LARGE;var placement=placement(w,p,block,snap);String reason=rejection(w,p,kind,placement);if(reason!=null){p.sendMessage(Text.literal(reason),true);return;}if(!w.canPlayerModifyAt(p,placement.support()==null?BlockPos.ofFloored(placement.position()).down():placement.support().root))return;
        var e=new RaidEntity(Raids.ENTITY,w);e.kind(kind);e.owner=p.getUuid();e.building=placement.support()==null?null:placement.support().id;e.health(DeployablePickup.condition(stack,kind.maxHealth()));e.setPosition(placement.position());e.setYaw(placement.yaw());e.setBoundingBox(bounds(kind,e.getPos(),e.getYaw()));w.spawnEntity(e);if(!p.isCreative())stack.decrement(1);Raids.sound(w,e.getPos(),"storage."+(kind==RaidKind.BOX_SMALL?"small":"large")+".deploy",1);
    }
    /** Move each stack once, retaining its complete component data. */
    public static RaidEntity dropBag(RaidEntity container){
        if(container.getWorld().isClient||container.isEmpty()||(container.kind()==RaidKind.LOOT_BAG||container.kind()==RaidKind.CORPSE))return null;
        var w=(ServerWorld)container.getWorld();var bag=new RaidEntity(Raids.ENTITY,w);bag.kind(RaidKind.LOOT_BAG);bag.owner=container.owner;bag.setPosition(container.getPos().add(0,.08,0));bag.despawnAt=w.getTime()+48000;
        for(int i=0;i<container.size();i++)bag.setStack(i,container.removeStack(i));w.spawnEntity(bag);container.markDirty();return bag;
    }
}
