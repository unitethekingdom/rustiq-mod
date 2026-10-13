package local.rustcraft.client;
import local.rustcraft.Rustcraft;
import local.rustcraft.raid.*;
import net.minecraft.client.sound.*;
import net.minecraft.sound.*;
final class FurnaceLoopSound extends MovingSoundInstance {
    private final RaidEntity oven;
    FurnaceLoopSound(RaidEntity e){super(SoundEvent.of(Rustcraft.id(Furnaces.sound(e.kind(),"loop"))),SoundCategory.BLOCKS,SoundInstance.createRandom());oven=e;repeat=true;repeatDelay=0;volume=e.kind()==RaidKind.FURNACE_LARGE?.7f:.4f;pitch=1;tick();}
    public void tick(){if(oven.isRemoved()||!oven.lit()){setDone();return;}x=oven.getX();y=oven.getY()+.6;z=oven.getZ();}
}
