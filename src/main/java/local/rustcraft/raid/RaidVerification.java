package local.rustcraft.raid;
import java.util.*;
import local.rustcraft.*;
import local.rustcraft.build.*;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.*;
import net.minecraft.world.GameMode;
import org.slf4j.LoggerFactory;
public final class RaidVerification {
    private static void check(boolean ok,String detail){if(!ok)throw new IllegalStateException("Rustcraft QA: raid "+detail);}
    public static void verify(ServerPlayerEntity p){
        var w=p.getServerWorld();
        var area=new Box(157,0,-1,172,8,16);
        for(var entity:w.getOtherEntities(p,area,e->!(e instanceof net.minecraft.entity.player.PlayerEntity)))entity.discard();
        for(var pos:BlockPos.iterate(new BlockPos(158,0,0),new BlockPos(170,0,15)))w.setBlockState(pos,Blocks.STONE.getDefaultState());
        var a=Sandbox.add(p,new Construction.Placement(PieceKind.FOUNDATION,new Geometry.Pose(160,1,5.5,0),List.of()),Grade.STONE);
        var b=Sandbox.add(p,new Construction.Placement(PieceKind.FOUNDATION,new Geometry.Pose(163,1,5.5,0),List.of()),Grade.STONE);
        var unloaded=a.copy();unloaded.id=UUID.randomUUID();unloaded.root=new BlockPos(32000,1,32000);unloaded.move(new Geometry.Pose(32000,1,32000,0));
        check(!w.isChunkLoaded(unloaded.root),"distant test chunk begins unloaded");BuildingIndex.remember(w,unloaded);
        check(BuildingIndex.all(w).stream().noneMatch(piece->piece.id.equals(unloaded.id))&&!BuildingIndex.missing(w,unloaded.id)&&!w.isChunkLoaded(unloaded.root),"index queries neither load distant chunks nor destroy their attached entities");BuildingIndex.forget(w,unloaded.id);
        var left=Sandbox.add(p,new Construction.Placement(PieceKind.WALL,new Geometry.Pose(160,2,4,0),List.of(a.link())),Grade.STONE);
        var right=Sandbox.add(p,new Construction.Placement(PieceKind.WALL,new Geometry.Pose(163,2,4,0),List.of(b.link())),Grade.STONE);
        var rear=Sandbox.add(p,new Construction.Placement(PieceKind.WALL,new Geometry.Pose(160,2,7,0),List.of(a.link())),Grade.STONE);
        var blast=new Vec3d(161.47,3,3.88);
        Raids.explode(w,RaidKind.C4,blast,p.getUuid(),left.id);
        check(left.health==225&&right.health==500,"C4 affects its attachment, not adjacent building blocks");
        Construction.update(w,left,Grade.STONE,500);
        var exposed=EntityType.COW.create(w);exposed.setPosition(161.7,2,2.5);w.spawnEntity(exposed);
        var sheltered=EntityType.COW.create(w);sheltered.setPosition(160,2,5.3);w.spawnEntity(sheltered);
        Raids.explode(w,RaidKind.ROCKET,blast,p.getUuid(),left.id);
        check(left.health<500&&right.health<500,"rocket splash reaches both adjacent walls");
        check(rear.health==500,"wall blocks splash into next room");
        check(!exposed.isAlive()&&sheltered.getHealth()==sheltered.getMaxHealth(),"blast hurts exposed mobs and respects cover");
        exposed.discard();sheltered.discard();
        for(var kind:List.of(RaidKind.ROCKET,RaidKind.C4,RaidKind.SATCHEL))for(var grade:Grade.values()){
            var piece=left.copy();piece.id=UUID.randomUUID();piece.move(new Geometry.Pose(167,2,4,0));piece.root=new BlockPos(166,2,3);piece.grade=grade;piece.health=grade.maxHealth;piece.damageFraction=0;Construction.install(w,piece);
            int hits=0;while(Construction.resolve(w,piece.link())!=null&&hits<60){BuildingDamage.hit(w,piece,kind.buildingDamage(grade));hits++;}
            check(hits==(int)Math.ceil(grade.maxHealth/kind.buildingDamage(grade)),"fractional damage reaches correct raid count: "+kind+" "+grade);
        }
        var queue=((RustCraftQueue)p).rustcraft$craftQueue();queue.clear();p.changeGameMode(GameMode.SURVIVAL);
        for(int i=0;i<RustCrafting.RECIPES.size();i++)if(RustCrafting.available(i))for(var ingredient:RustCrafting.RECIPES.get(i).ingredients())check(net.minecraft.registry.Registries.ITEM.getId(ingredient.item()).getNamespace().equals("rustcraft"),"active Rust recipe has no Minecraft materials");
        RustCrafting.craft(p,15);check(queue.isEmpty(),"legacy vanilla conversion cannot be started");
        for(int i=0;i<RustCrafting.RECIPES.size();i++){var job=new RustCrafting.Job(i,14,true);var copy=RustCrafting.Job.read(job.nbt());check(copy.reserved.equals(job.reserved)&&copy.count==job.count&&copy.output==job.output,"saved queue preserves its original ingredients/output after recipe changes");}
        var legacy=new NbtCompound();legacy.putInt("recipe",14);legacy.putInt("ticks",2);legacy.putBoolean("paid",true);var oldJob=RustCrafting.Job.read(legacy);check(oldJob.count==4&&oldJob.reserved.get(1).item()==net.minecraft.item.Items.GUNPOWDER,"0.7.0 queue keeps its already-paid materials and output");
        LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_NATIVE_RECIPES_QA_OK: all active recipes use Rust components only; legacy vanilla conversions disabled; old and new craft reservations and outputs survive recipe upgrades");
        p.getInventory().setStack(8,new ItemStack(Rustcraft.WOOD,40));int plans=p.getInventory().count(Rustcraft.PLAN);
        RustCrafting.craft(p,0);check(p.getInventory().count(Rustcraft.WOOD)==20&&p.getInventory().count(Rustcraft.PLAN)==plans&&queue.size()==1,"craft reserves materials and has no immediate output");
        var n=p.writeNbt(new NbtCompound());check(n.getList("rustCraftQueue",10).size()==1,"craft queue saved in player NBT");
        RustCrafting.cancel(p,0);check(p.getInventory().count(Rustcraft.WOOD)==40&&queue.isEmpty(),"cancel returns reserved ingredients");
        RustCrafting.craft(p,0);for(int i=0;i<39;i++)RustCrafting.tick(p);check(p.getInventory().count(Rustcraft.PLAN)==plans,"craft does not finish before timer");RustCrafting.tick(p);check(p.getInventory().count(Rustcraft.PLAN)==plans+1&&queue.isEmpty(),"craft issues exactly one output");
        p.changeGameMode(GameMode.CREATIVE);p.getInventory().setStack(8,ItemStack.EMPTY);
        for(var piece:List.of(left,right,rear,a,b))Construction.destroy(w,piece);
        for(var entity:w.getOtherEntities(p,area,e->!(e instanceof net.minecraft.entity.player.PlayerEntity)))entity.discard();
        LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_SPLASH_CRAFT_QA_OK: adjacent rocket splash, C4 attachment only, occlusion and exposed/sheltered mobs, all 15 explosive/grade raid counts, material reservation, delayed single output, cancellation/refund and player-NBT queue");
    }
}
