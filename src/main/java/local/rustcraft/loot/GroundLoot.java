package local.rustcraft.loot;

import local.rustcraft.Rustcraft;
import local.rustcraft.combat.Combat;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.entity.ItemEntity;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.hit.HitResult;
import net.minecraft.world.RaycastContext;

/** Drops retain vanilla persistence and gravity; taking them is an aimed server action. */
public final class GroundLoot {
    public interface Pickup { boolean rust$take(ServerPlayerEntity player); }
    public record Request(int entity) implements CustomPayload {
        public static final Id<Request> ID=new Id<>(Rustcraft.id("take_ground_loot"));
        public static final PacketCodec<RegistryByteBuf,Request> CODEC=new PacketCodec<>(){
            public Request decode(RegistryByteBuf b){return new Request(b.readVarInt());}
            public void encode(RegistryByteBuf b,Request p){b.writeVarInt(p.entity);}
        };
        public Id<? extends CustomPayload> getId(){return ID;}
    }
    public static void register(){
        PayloadTypeRegistry.playC2S().register(Request.ID,Request.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Request.ID,(request,context)->context.server().execute(()->take(context.player(),request.entity)));
    }
    public static boolean take(ServerPlayerEntity player,int id){
        if(!player.isAlive()||player.isSpectator()||Combat.down(player)||player.currentScreenHandler!=player.playerScreenHandler)return false;
        if(!(player.getServerWorld().getEntityById(id) instanceof ItemEntity item)||!item.isAlive()||item.getStack().isEmpty())return false;
        var start=player.getEyePos();var end=start.add(player.getRotationVec(1).multiply(Math.min(3,player.getEntityInteractionRange())));
        var ray=item.getBoundingBox().expand(.08).raycast(start,end);if(ray.isEmpty())return false;
        var hit=player.getWorld().raycast(new RaycastContext(start,ray.get(),RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,player));
        if(hit.getType()!=HitResult.Type.MISS&&start.squaredDistanceTo(hit.getPos())+.005<start.squaredDistanceTo(ray.get()))return false;
        if(local.rustcraft.survival.Survival.occluded(player.getWorld(),start,ray.get(),item))return false;
        boolean taken=((Pickup)item).rust$take(player);if(taken)player.playerScreenHandler.sendContentUpdates();return taken;
    }
}
