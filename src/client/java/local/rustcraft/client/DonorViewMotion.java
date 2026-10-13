package local.rustcraft.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

/** VADYM Viewmodel's walk/run bob, sprint lowering, camera lag and frame-spread recoil. */
public final class DonorViewMotion {
    private static double frame,recoilFrame;
    private static String previous="";
    private static float sprint,moving,phase,swayX,swayY,lastYaw,lastPitch;
    private static float recoilYaw,recoilPitch,recoilLeft;
    public static void clear(){previous="";frame=recoilFrame=0;sprint=moving=phase=swayX=swayY=recoilYaw=recoilPitch=recoilLeft=0;}
    public static void recoil(float yaw,float pitch){recoilYaw+=yaw;recoilPitch+=pitch;recoilLeft=.1f+MinecraftClient.getInstance().player.getRandom().nextFloat()*.1f;recoilFrame=WeaponClient.now();}
    public static void recoilFrame(MinecraftClient c){
        double now=WeaponClient.now();float dt=(float)Math.min(.1,Math.max(0,now-recoilFrame));recoilFrame=now;
        if(c.player==null||c.isPaused()||recoilLeft<=0)return;
        float k=Math.min(1,dt/recoilLeft),yaw=recoilYaw*k,pitch=recoilPitch*k;
        c.player.setYaw(c.player.getYaw()+yaw);c.player.setPitch(MathHelper.clamp(c.player.getPitch()-pitch,-90,90));recoilYaw-=yaw;recoilPitch-=pitch;recoilLeft-=dt;
        if(recoilLeft<=0)recoilYaw=recoilPitch=0;
    }
    private static float approach(float a,float b,float step){return a<b?Math.min(b,a+step):Math.max(b,a-step);}
    private static float smooth(float x){return x*x*(3-2*x);}
    public static void apply(String key,float ads,MatrixStack m,float partialTick){
        var c=MinecraftClient.getInstance();var p=c.player;if(p==null)return;
        double now=WeaponClient.now();float dt=(float)Math.min(.1,Math.max(0,now-frame));frame=now;
        float yaw=p.getYaw(partialTick),pitch=p.getPitch(partialTick);
        if(!key.equals(previous)){sprint=moving=phase=swayX=swayY=0;lastYaw=yaw;lastPitch=pitch;previous=key;dt=0;}
        boolean idle=key.equals("building_plan")?ToolClient.animation.equals("idle"):RaidClient.animation.equals("idle");
        sprint=approach(sprint,p.isSprinting()&&idle?1:0,dt/.15f);moving=approach(moving,p.isOnGround()&&p.getVelocity().horizontalLength()>.03?1:0,dt/.1f);phase+=dt*MathHelper.lerp(sprint,9,13)*moving;
        float lag=1-.6f*ads,decay=(float)Math.exp(-dt*12);
        swayX=MathHelper.clamp((swayX+MathHelper.clamp(MathHelper.wrapDegrees(yaw-lastYaw),-20,20)*.0015f*lag)*decay,-.03f,.03f);
        swayY=MathHelper.clamp((swayY+MathHelper.clamp(pitch-lastPitch,-20,20)*.0015f*lag)*decay,-.03f,.03f);lastYaw=yaw;lastPitch=pitch;
        float run=smooth(sprint),amount=MathHelper.lerp(run,.005f,.02f)*moving*(1-.7f*ads);
        m.translate(-swayX+MathHelper.cos(phase)*amount-.04f*run,swayY-Math.abs(MathHelper.sin(phase))*amount-.05f*run,.02f*run);
        m.translate(.05,-.1,-.25);m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(32*run));m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-18*run));m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(12*run));m.translate(-.05,.1,.25);
    }
}
