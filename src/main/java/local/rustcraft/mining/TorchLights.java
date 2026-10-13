package local.rustcraft.mining;
import java.util.*;
import net.minecraft.block.*;
import net.minecraft.nbt.*;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.PersistentState;

/** Records temporary engine light cells so an interrupted session can clean them. */
final class TorchLights extends PersistentState {
    private final Set<BlockPos> cells=new HashSet<>();
    private static final Type<TorchLights> TYPE=new Type<>(TorchLights::new,(n,r)->read(n),null);
    static TorchLights get(ServerWorld w){return w.getPersistentStateManager().getOrCreate(TYPE,"rustcraft_torch_lights");}
    void add(BlockPos p){if(cells.add(p.toImmutable()))markDirty();}
    void remove(BlockPos p){if(cells.remove(p))markDirty();}
    void cleanup(ServerWorld w){for(var p:List.copyOf(cells)){var s=w.getBlockState(p);if(s.isOf(Blocks.LIGHT)&&s.get(LightBlock.LEVEL_15)==14)w.setBlockState(p,Blocks.AIR.getDefaultState(),Block.NOTIFY_ALL);}cells.clear();markDirty();}
    private static TorchLights read(NbtCompound n){var state=new TorchLights();for(var value:n.getList("cells",NbtElement.LONG_TYPE))state.cells.add(BlockPos.fromLong(((NbtLong)value).longValue()));return state;}
    @Override public NbtCompound writeNbt(NbtCompound n,RegistryWrapper.WrapperLookup r){var list=new NbtList();for(var cell:cells)list.add(NbtLong.of(cell.asLong()));n.put("cells",list);return n;}
}
