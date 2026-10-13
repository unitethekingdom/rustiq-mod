package local.rustcraft.client;

import local.rustcraft.Rustcraft;
import local.rustcraft.loot.GroundLoot;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import net.minecraft.client.render.entity.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.*;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.world.RaycastContext;

public final class GroundLootClient {
    public static ItemEntity outlined;
    public static ItemEntity target(){
        var c=MinecraftClient.getInstance();if(c.player==null||c.world==null||c.currentScreen!=null)return null;
        var start=c.player.getEyePos();var end=start.add(c.player.getRotationVec(1).multiply(3));
        var block=c.world.raycast(new RaycastContext(start,end,RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,c.player));
        double distance=start.squaredDistanceTo(block.getType()==HitResult.Type.MISS?end:block.getPos());ItemEntity found=null;
        for(var item:c.world.getEntitiesByClass(ItemEntity.class,new Box(start,end).expand(.4),Entity::isAlive)){
            var hit=item.getBoundingBox().expand(.08).raycast(start,end);if(hit.isPresent()&&start.squaredDistanceTo(hit.get())<distance){distance=start.squaredDistanceTo(hit.get());found=item;}
        }return found;
    }
    public static boolean take(){var item=target();if(item==null)return false;if(ClientPlayNetworking.canSend(GroundLoot.Request.ID))ClientPlayNetworking.send(new GroundLoot.Request(item.getId()));return true;}
    public static void register(){
        WorldRenderEvents.START.register(context->outlined=target());
        WorldRenderEvents.BEFORE_BLOCK_OUTLINE.register((context,hit)->outlined==null);
        EntityRendererRegistry.register(EntityType.ITEM,BagRenderer::new);
        HudRenderCallback.EVENT.register((ctx,delta)->{var item=target();if(item!=null){RustUi.centerFit(ctx,"["+RustBindings.actionName()+"] ПОДОБРАТЬ",ctx.getScaledWindowWidth()/2,ctx.getScaledWindowHeight()/2+20,200,0xffffffff);RustUi.centerFit(ctx,item.getStack().getName().getString()+" ×"+item.getStack().getCount(),ctx.getScaledWindowWidth()/2,ctx.getScaledWindowHeight()/2+58,240,0xffeeeeee);}});
    }
    private static final class BagRenderer extends EntityRenderer<ItemEntity>{
        BagRenderer(EntityRendererFactory.Context context){super(context);shadowRadius=.3f;}
        public Identifier getTexture(ItemEntity item){return AddonModels.model("ground_item_bag").parts().getFirst().texture();}
        public void render(ItemEntity item,float yaw,float delta,MatrixStack matrices,VertexConsumerProvider consumers,int light){
            matrices.push();matrices.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Y.rotationDegrees(item.getYaw()));
            AddonModels.draw("ground_item_bag",matrices,consumers,light,OverlayTexture.DEFAULT_UV);matrices.pop();
        }
    }
}
