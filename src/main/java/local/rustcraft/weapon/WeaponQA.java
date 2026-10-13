package local.rustcraft.weapon;
import local.rustcraft.Rustcraft;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameMode;
import java.util.Set;
import org.slf4j.LoggerFactory;

public final class WeaponQA {
    private static local.rustcraft.BuildPiece twig,raidBase;
    private static ServerPlayerEntity player;private static CowEntity target;private static int tick;private static float health;private static boolean started;
    public static boolean complete;
    public static void register(){if(Boolean.getBoolean("rustcraft.smoke"))ServerTickEvents.END_SERVER_TICK.register(server->{if(started&&!complete)step();});}
    public static void start(ServerPlayerEntity p){player=p;started=true;tick=0;complete=false;}
    private static void require(boolean result,String label){if(!result)throw new IllegalStateException("Rustcraft QA: weapon "+label);}
    private static void step(){
        var world=player.getServerWorld();
        if(tick>=345&&tick<385)Weapons.fire(player,true);
        switch(tick++){
            case 0 -> {
                player.teleport(world,84.5,0,22,Set.of(),180,7);player.getInventory().clear();player.getInventory().setStack(0,new ItemStack(Weapons.AK));player.getInventory().selectedSlot=0;
                for(var old:world.getOtherEntities(null,new net.minecraft.util.math.Box(83,-1,13,86,4,15),e->e instanceof CowEntity))old.discard();
                target=EntityType.COW.create(world);target.setPosition(84.5,0,14);target.setAiDisabled(true);target.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH).setBaseValue(200);target.setHealth(200);world.spawnEntity(target);
                Weapons.fire(player,true);Weapons.fire(player,true);require(Weapons.rounds(player.getMainHandStack())==29,"same-tick fire rate");
            }
            case 4 -> {require(target.getHealth()<200&&target.getHealth()>185,"AK damage to living mob");health=target.getHealth();Weapons.fire(player,true);}
            case 8 -> {require(target.getHealth()<health,"automatic fire bypasses vanilla hurt immunity");player.getInventory().setStack(0,new ItemStack(Weapons.SAR));health=target.getHealth();Weapons.fire(player,true);}
            case 12 -> {require(target.getHealth()<health&&Weapons.rounds(player.getMainHandStack())==15,"SAR damage and magazine");health=target.getHealth();world.setBlockState(new BlockPos(84,0,18),Blocks.STONE.getDefaultState());world.setBlockState(new BlockPos(84,1,18),Blocks.STONE.getDefaultState());Weapons.fire(player,true);}
            case 16 -> {
                require(target.getHealth()==health,"solid cover blocks projectile");world.removeBlock(new BlockPos(84,0,18),false);world.removeBlock(new BlockPos(84,1,18),false);
                Weapons.rounds(player.getMainHandStack(),0);Weapons.fire(player,true);require(Weapons.rounds(player.getMainHandStack())==0&&target.getHealth()==health,"empty magazine cannot shoot");
                player.changeGameMode(GameMode.SURVIVAL);player.getInventory().setStack(1,new ItemStack(Weapons.AMMO,5));Weapons.reload(player);
            }
            case 118 -> require(Weapons.rounds(player.getMainHandStack())==0&&Weapons.ammo(player)==5,"reload cannot finish early");
            case 120 -> {require(Weapons.rounds(player.getMainHandStack())==5&&Weapons.ammo(player)==0,"partial reload consumes exact available ammo");var restored=ItemStack.fromNbt(world.getRegistryManager(),player.getMainHandStack().encode(world.getRegistryManager())).orElseThrow();require(restored.isOf(Weapons.SAR)&&Weapons.rounds(restored)==5,"magazine item NBT roundtrip");player.getInventory().setStack(1,new ItemStack(Weapons.AMMO,10));Weapons.reload(player);player.getInventory().selectedSlot=1;}
            case 125 -> player.getInventory().selectedSlot=0;
            case 225 -> {require(Weapons.rounds(player.getMainHandStack())==5&&Weapons.ammo(player)==10,"switch cancels reload without free ammunition");player.changeGameMode(GameMode.CREATIVE);player.getInventory().setStack(0,new ItemStack(Weapons.AK));Weapons.rounds(player.getMainHandStack(),2);Weapons.reload(player);}
            case 342 -> {
                require(Weapons.rounds(player.getMainHandStack())==30,"AK reload duration and capacity");target.discard();player.getInventory().setStack(0,new ItemStack(Rustcraft.PLAN));player.getInventory().setStack(1,new ItemStack(Rustcraft.HAMMER));player.getInventory().setStack(2,new ItemStack(Weapons.AK));player.getInventory().setStack(3,new ItemStack(Weapons.SAR));player.getInventory().setStack(4,new ItemStack(Weapons.AMMO,64));player.getInventory().selectedSlot=2;
                player.teleport(world,12,7,17,Set.of(),180,22);
            }
            case 385 -> {require(Weapons.rounds(player.getMainHandStack())==15,"450 RPM over 40 actual server ticks: "+Weapons.rounds(player.getMainHandStack())+" remaining "+player.getMainHandStack().getItem());Weapons.rounds(player.getMainHandStack(),30);player.getInventory().markDirty();LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_WEAPONS_QA_OK: AK/SAR damage, 15 shots/40 server ticks, rate limit, cover, empty magazine, exact partial reload, swap cancellation, full reload, item NBT");}
            case 386 -> {
                player.teleport(world,84.5,0,22,Set.of(),180,0);
                var base=local.rustcraft.Sandbox.add(player,new local.rustcraft.Construction.Placement(local.rustcraft.build.PieceKind.FOUNDATION,new local.rustcraft.build.Geometry.Pose(84.5,0,14.5,0),java.util.List.of()),local.rustcraft.build.Grade.STONE);
                raidBase=base;
                twig=local.rustcraft.Sandbox.add(player,new local.rustcraft.Construction.Placement(local.rustcraft.build.PieceKind.WALL,new local.rustcraft.build.Geometry.Pose(84.5,1,13,0),java.util.List.of(base.link())),local.rustcraft.build.Grade.TWIG);
            }
            case 389 -> Weapons.fire(player,true);
            case 392 -> {
                require(local.rustcraft.Construction.resolve(world,twig.link())==null,"AK bullet destroys twig wall");
                twig=local.rustcraft.Sandbox.add(player,new local.rustcraft.Construction.Placement(local.rustcraft.build.PieceKind.WALL,twig.pose,java.util.List.of(raidBase.link())),local.rustcraft.build.Grade.TWIG);
                player.getInventory().selectedSlot=3;
            }
            case 394 -> Weapons.fire(player,true);
            case 398 -> {
                require(local.rustcraft.Construction.resolve(world,twig.link())==null,"SAR bullet destroys twig wall");
                Weapons.rounds(player.getMainHandStack(),16);player.getInventory().selectedSlot=2;player.getAbilities().flying=true;player.sendAbilitiesUpdate();player.teleport(world,12,7,17,Set.of(),180,22);complete=true;
                LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_RAID_QA_OK: actual swept AK and SAR bullets destroy twig building cells");
            }
        }
    }
}
