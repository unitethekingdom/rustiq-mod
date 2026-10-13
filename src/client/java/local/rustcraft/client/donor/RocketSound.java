package local.rustcraft.client.donor;
import local.rustcraft.Rustcraft;
import local.rustcraft.raid.RaidEntity;
import net.minecraft.client.sound.*;
import net.minecraft.sound.*;
/** VADYM rocket engine loop, bound to the synchronized projectile lifetime. */
final class RocketSound extends MovingSoundInstance {
    private final RaidEntity rocket;
    RocketSound(RaidEntity e){super(SoundEvent.of(Rustcraft.id("raid.rocket.engine")),SoundCategory.NEUTRAL,SoundInstance.createRandom());rocket=e;repeat=true;repeatDelay=0;volume=2;pitch=1;tick();}
    public void tick(){if(rocket.isRemoved()||net.minecraft.client.MinecraftClient.getInstance().world!=rocket.getWorld()){setDone();return;}x=rocket.getX();y=rocket.getY();z=rocket.getZ();}
}
