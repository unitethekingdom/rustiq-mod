package local.rustcraft.survival;
import java.util.*;
import local.rustcraft.Rustcraft;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
public record MapStatus(int x,int z,int span,int[] terrain,List<Marker> markers) implements CustomPayload {
    public record Marker(UUID id,int kind,double x,double y,double z,String name,int seconds){}
    public static final Id<MapStatus> ID=new Id<>(Rustcraft.id("map_status"));
    public static final PacketCodec<RegistryByteBuf,MapStatus> CODEC=PacketCodec.of((p,b)->{b.writeInt(p.x);b.writeInt(p.z);b.writeVarInt(p.span);b.writeIntArray(p.terrain);b.writeVarInt(p.markers.size());for(var m:p.markers){b.writeUuid(m.id);b.writeVarInt(m.kind);b.writeDouble(m.x);b.writeDouble(m.y);b.writeDouble(m.z);b.writeString(m.name,48);b.writeVarInt(m.seconds);}},b->{int x=b.readInt(),z=b.readInt(),span=b.readVarInt();int[] terrain=b.readIntArray(16384);int n=b.readVarInt();if(n<0||n>16)throw new IllegalArgumentException("Map marker limit");var markers=new ArrayList<Marker>();for(int i=0;i<n;i++)markers.add(new Marker(b.readUuid(),b.readVarInt(),b.readDouble(),b.readDouble(),b.readDouble(),b.readString(48),b.readVarInt()));return new MapStatus(x,z,span,terrain,List.copyOf(markers));});
    public Id<? extends CustomPayload> getId(){return ID;}
}
