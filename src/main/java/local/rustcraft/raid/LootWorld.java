package local.rustcraft.raid;

import java.util.*;
import local.rustcraft.*;
import local.rustcraft.mining.*;
import local.rustcraft.weapon.*;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.entity.*;
import net.minecraft.item.*;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.*;
import net.minecraft.world.RaycastContext;

/** Only administrators spawn these. Their rolled contents are saved in the entity inventory. */
public final class LootWorld {
    private static final Map<String,RaidKind> TYPES=new LinkedHashMap<>();
    public static void register(){
        TYPES.put("fuel",RaidKind.BARREL_FUEL);TYPES.put("blue",RaidKind.BARREL_BLUE);TYPES.put("yellow",RaidKind.BARREL_YELLOW);
        TYPES.put("tools",RaidKind.CRATE_TOOLS);TYPES.put("wood",RaidKind.CRATE_WOOD);TYPES.put("military",RaidKind.CRATE_MILITARY);TYPES.put("elite",RaidKind.CRATE_ELITE);
        CommandRegistrationCallback.EVENT.register((d,a,e)->{var command=CommandManager.literal("rustloot").requires(s->s.hasPermissionLevel(2));
            TYPES.forEach((name,kind)->command.then(CommandManager.literal(name).executes(c->spawn(c.getSource().getPlayerOrThrow(),kind,1)).then(CommandManager.argument("count",IntegerArgumentType.integer(1,32)).executes(c->spawn(c.getSource().getPlayerOrThrow(),kind,IntegerArgumentType.getInteger(c,"count"))))));d.register(command);
        });
    }
    public static Box bounds(RaidKind kind,Vec3d p,float yaw){
        double width=kind.barrel()?.767:kind==RaidKind.CRATE_TOOLS?.893:kind==RaidKind.CRATE_WOOD?1.147:kind==RaidKind.CRATE_MILITARY?1.371:1.596;
        double depth=kind.barrel()?.767:kind==RaidKind.CRATE_TOOLS?.508:kind==RaidKind.CRATE_WOOD?1.196:kind==RaidKind.CRATE_MILITARY?.897:.927;
        double height=kind.barrel()?1.146:kind==RaidKind.CRATE_TOOLS?.733:kind==RaidKind.CRATE_WOOD?1.271:kind==RaidKind.CRATE_MILITARY?.589:.686;
        double a=Math.toRadians(yaw),x=(Math.abs(Math.cos(a))*width+Math.abs(Math.sin(a))*depth)/2,z=(Math.abs(Math.sin(a))*width+Math.abs(Math.cos(a))*depth)/2;
        return new Box(p.x-x,p.y,p.z-z,p.x+x,p.y+height,p.z+z);
    }
    public static int spawn(ServerPlayerEntity p,RaidKind kind,int count){
        if(!p.hasPermissionLevel(2)||!kind.worldLoot()||count<1||count>32)return 0;
        var w=p.getServerWorld();var forward=new Vec3d(p.getRotationVec(1).x,0,p.getRotationVec(1).z).normalize();if(forward.lengthSquared()<.1)forward=new Vec3d(0,0,1);var right=new Vec3d(forward.z,0,-forward.x);int made=0;
        for(int i=0;i<count;i++){var center=p.getPos().add(forward.multiply(3+(i/4)*2.5)).add(right.multiply((i%4)*2.5));var hit=w.raycast(new RaycastContext(center.add(0,4,0),center.add(0,-12,0),RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,p));
            if(hit.getType()==HitResult.Type.MISS||!w.canPlayerModifyAt(p,hit.getBlockPos()))continue;var position=hit.getPos();var box=bounds(kind,position,p.getYaw()).contract(.01);
            if(!w.getWorldBorder().contains(box)||w.getBlockCollisions(null,box).iterator().hasNext()||!w.getOtherEntities(null,box,e->e.isCollidable()&&!e.isSpectator()).isEmpty())continue;
            var loot=create(w,kind,position,p.getYaw());if(w.spawnEntity(loot))made++;
        }
        p.sendMessage(Text.literal("Создано: "+made+" / "+count),false);return made;
    }
    public static RaidEntity create(ServerWorld w,RaidKind kind,Vec3d pos,float yaw){
        if(!kind.worldLoot())throw new IllegalArgumentException("Not a world loot kind");
        var e=new RaidEntity(Raids.ENTITY,w);e.kind(kind);e.health(kind.maxHealth());e.setPosition(pos);e.setYaw(yaw);e.setBoundingBox(bounds(kind,pos,yaw));fill(e);return e;
    }
    private static void add(RaidEntity e,Item item,int count){for(int i=0;i<e.size();i++)if(e.getStack(i).isEmpty()){e.setStack(i,new ItemStack(item,count));return;}}
    private static int between(RaidEntity e,int a,int b){return a+e.getWorld().random.nextInt(b-a+1);}
    private static final Item[] COMPONENTS={RustResources.PIPE,RustResources.SPRING,RustResources.ROPE,RustResources.CLOTH,RustResources.SEMI_BODY,Mining.SMG_BODY,Mining.METAL_BLADE,Mining.SEWING_KIT};
    private static void components(RaidEntity e,int count){var pool=new ArrayList<>(List.of(COMPONENTS));for(int i=0;i<count&&!pool.isEmpty();i++){var item=pool.remove(between(e,0,pool.size()-1));add(e,item,item==RustResources.CLOTH?between(e,5,15):between(e,1,2));}}
    private static void fill(RaidEntity e){
        var k=e.kind();
        if(k==RaidKind.BARREL_FUEL){add(e,RustResources.CRUDE_OIL,between(e,15,20));add(e,RustResources.FUEL,between(e,5,10));return;}
        if(k.barrel()){add(e,Mining.SCRAP,2);components(e,1);return;}
        add(e,Mining.SCRAP,k==RaidKind.CRATE_ELITE?25:k==RaidKind.CRATE_MILITARY?8:5);
        if(k==RaidKind.CRATE_TOOLS){var tools=new ToolType[]{ToolType.METAL_HATCHET,ToolType.METAL_PICKAXE,ToolType.SALVAGED_AXE,ToolType.SALVAGED_ICEPICK};add(e,Mining.tool(tools[between(e,0,tools.length-1)]),1);if(between(e,0,2)==0)add(e,Weapons.REVOLVER,1);return;}
        if(k==RaidKind.CRATE_WOOD){components(e,between(e,2,3));return;}
        add(e,Rustcraft.HQM,between(e,15,25));add(e,RustResources.PIPE,between(e,5,6));add(e,RustResources.TECH_TRASH,between(e,2,4));
        add(e,between(e,0,1)==0?RustResources.RIFLE_BODY:Mining.SMG_BODY,1);
        if(k==RaidKind.CRATE_ELITE){add(e,between(e,0,1)==0?Weapons.AK:Weapons.SAR,1);add(e,Weapons.AMMO,between(e,20,40));}
        else if(between(e,0,3)==0){add(e,Weapons.THOMPSON,1);add(e,AmmoType.PISTOL.item(),between(e,10,20));}
    }
    public static void tick(RaidEntity e){
        e.setBoundingBox(bounds(e.kind(),e.getPos(),e.getYaw()));if(e.getWorld().isClient)return;
        // The last stack empties the crate; all viewers lose access on the next server tick.
        if(!e.kind().barrel()&&e.isEmpty())e.discard();
    }
    public static void destroy(RaidEntity e){
        if(e.kind().barrel()){for(int i=0;i<e.size();i++){var stack=e.removeStack(i);if(stack.isEmpty())continue;var drop=new ItemEntity(e.getWorld(),e.getX(),e.getY()+.25,e.getZ(),stack);drop.setToDefaultPickupDelay();e.getWorld().spawnEntity(drop);}Raids.sound((ServerWorld)e.getWorld(),e.getPos(),"loot.barrel.break",1);}
        else Storage.dropBag(e);
    }
}
