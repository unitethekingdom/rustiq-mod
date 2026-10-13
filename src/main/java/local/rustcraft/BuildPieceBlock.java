package local.rustcraft;

import com.mojang.serialization.MapCodec;
import local.rustcraft.build.Geometry;
import net.minecraft.block.*;
import net.minecraft.block.entity.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.*;
import net.minecraft.world.*;

public final class BuildPieceBlock extends BlockWithEntity {
    public static final MapCodec<BuildPieceBlock> CODEC=createCodec(BuildPieceBlock::new);
    public BuildPieceBlock(Settings settings) { super(settings); }
    @Override protected MapCodec<? extends BlockWithEntity> getCodec() { return CODEC; }
    @Override public BlockEntity createBlockEntity(BlockPos pos,BlockState state) { return new BuildPieceEntity(pos,state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world,BlockState state,BlockEntityType<T> type) { return validateTicker(type,Rustcraft.PIECE_ENTITY,world.isClient?BuildPieceEntity::clientTick:BuildPieceEntity::tick); }
    @Override protected BlockRenderType getRenderType(BlockState state) { return BlockRenderType.INVISIBLE; }
    @Override protected VoxelShape getCullingShape(BlockState state,BlockView world,BlockPos pos) { return VoxelShapes.empty(); }
    @Override protected int getOpacity(BlockState state,BlockView world,BlockPos pos) { return 0; }
    @Override protected float getAmbientOcclusionLightLevel(BlockState state,BlockView world,BlockPos pos) { return 1; }
    @Override protected VoxelShape getOutlineShape(BlockState state,BlockView world,BlockPos pos,ShapeContext context) {
        return world.getBlockEntity(pos) instanceof BuildPieceEntity be?be.shape():VoxelShapes.empty();
    }
    @Override protected VoxelShape getCollisionShape(BlockState state,BlockView world,BlockPos pos,ShapeContext context) { return getOutlineShape(state,world,pos,context); }
}
