package local.rustcraft.combat;
import local.rustcraft.Rustcraft;import net.minecraft.network.RegistryByteBuf;import net.minecraft.network.codec.PacketCodec;import net.minecraft.network.packet.CustomPayload;
public record CombatAction(int action,int target,int syncId) implements CustomPayload {
 public static final int REVIVE=0,GIVE_UP=1,UNLOAD=2;public static final Id<CombatAction> ID=new Id<>(Rustcraft.id("combat_action"));
 public static final PacketCodec<RegistryByteBuf,CombatAction> CODEC=PacketCodec.of((p,b)->{b.writeVarInt(p.action);b.writeVarInt(p.target);b.writeVarInt(p.syncId);},b->new CombatAction(b.readVarInt(),b.readVarInt(),b.readVarInt()));public Id<? extends CustomPayload> getId(){return ID;}}
