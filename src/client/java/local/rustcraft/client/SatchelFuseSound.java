package local.rustcraft.client;
import local.rustcraft.Rustcraft;
import local.rustcraft.raid.*;
import net.minecraft.client.sound.*;
import net.minecraft.sound.*;

/** One spatial loop per burning charge, stopped immediately on dud or removal. */
final class SatchelFuseSound extends MovingSoundInstance {
    private final RaidEntity charge;
    SatchelFuseSound(RaidEntity charge){
        super(SoundEvent.of(Rustcraft.id(charge.kind()==local.rustcraft.raid.RaidKind.BEANCAN?"raid.beancan.fuse":"raid.satchel.fuse")),SoundCategory.PLAYERS,SoundInstance.createRandom());
        this.charge=charge;repeat=true;repeatDelay=0;volume=.6f;pitch=1;tick();
    }
    @Override public void tick(){
        if(charge.isRemoved()||charge.dud()||charge.fuse()<=0){setDone();return;}
        x=charge.getX();y=charge.getY();z=charge.getZ();
    }
}
