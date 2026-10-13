package local.rustcraft.team;
import java.util.*;
import local.rustcraft.Rustcraft;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
public final class TeamChat {
    public record Message(String text) implements CustomPayload {
        public static final Id<Message> ID=new Id<>(Rustcraft.id("team_chat"));
        public static final PacketCodec<RegistryByteBuf,Message> CODEC=PacketCodec.of((p,b)->b.writeString(p.text,256),b->new Message(b.readString(256)));
        public Id<? extends CustomPayload> getId(){return ID;}
    }
    public record Line(UUID sender,String name,String text) implements CustomPayload {
        public static final Id<Line> ID=new Id<>(Rustcraft.id("team_chat_line"));
        public static final PacketCodec<RegistryByteBuf,Line> CODEC=PacketCodec.of((p,b)->{b.writeUuid(p.sender);b.writeString(p.name,64);b.writeString(p.text,256);},b->new Line(b.readUuid(),b.readString(64),b.readString(256)));
        public Id<? extends CustomPayload> getId(){return ID;}
    }
    private static final Map<UUID,Long> last=new HashMap<>();
    public static void register(){PayloadTypeRegistry.playC2S().register(Message.ID,Message.CODEC);PayloadTypeRegistry.playS2C().register(Line.ID,Line.CODEC);ServerPlayNetworking.registerGlobalReceiver(Message.ID,(a,c)->c.server().execute(()->input(c.player(),a.text)));ServerPlayConnectionEvents.DISCONNECT.register((h,s)->last.remove(h.player.getUuid()));net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(s->last.clear());}
    public static List<ServerPlayerEntity> recipients(ServerPlayerEntity sender){var s=sender.getServer();var t=TeamState.get(s).model.team(sender.getUuid());return t==null?List.of():t.members.keySet().stream().map(s.getPlayerManager()::getPlayer).filter(Objects::nonNull).toList();}
    public static boolean input(ServerPlayerEntity p,String text){String message=text.strip();if(message.isEmpty()||message.length()>256||message.codePoints().anyMatch(Character::isISOControl))return false;var targets=recipients(p);if(targets.isEmpty())return false;long tick=p.getServer().getTicks();if(tick-last.getOrDefault(p.getUuid(),-100L)<10)return false;last.put(p.getUuid(),tick);var line=new Line(p.getUuid(),p.getGameProfile().getName(),message);for(var member:targets)if(ServerPlayNetworking.canSend(member,Line.ID))ServerPlayNetworking.send(member,line);return true;}
}
