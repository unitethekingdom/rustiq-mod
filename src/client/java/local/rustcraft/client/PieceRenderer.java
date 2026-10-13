package local.rustcraft.client;

import local.rustcraft.BuildPieceEntity;
import net.minecraft.client.render.*;
import net.minecraft.client.render.block.entity.*;
import net.minecraft.client.util.math.MatrixStack;

public final class PieceRenderer implements BlockEntityRenderer<BuildPieceEntity> {
    public PieceRenderer(BlockEntityRendererFactory.Context context) {}
    @Override public void render(BuildPieceEntity piece,float delta,MatrixStack matrices,VertexConsumerProvider consumers,int light,int overlay) {
        if(piece.isRemoved()||piece.getWorld()==null||piece.getWorld().getBlockEntity(piece.getPos())!=piece)return;
        for(var data:piece.pieces)if(data.isAnchor(piece.getPos())) {
            matrices.push();matrices.translate(data.pose.x()-piece.getPos().getX(),data.pose.y()-piece.getPos().getY(),data.pose.z()-piece.getPos().getZ());
            int actualLight=piece.getWorld()==null?light:WorldRenderer.getLightmapCoordinates(piece.getWorld(),net.minecraft.util.math.BlockPos.ofFloored(data.pose.x(),local.rustcraft.build.Geometry.top(data.kind,data.pose)+.1,data.pose.z()));
            var c=net.minecraft.client.MinecraftClient.getInstance();boolean highlight=false;
            if(c.player!=null&&c.player.getMainHandStack().isOf(local.rustcraft.Rustcraft.HAMMER)&&c.currentScreen==null){var target=local.rustcraft.Construction.hammerTarget(c.world,c.player);highlight=target!=null&&target.id.equals(data.id);}
            if(data.kind.donorGeometry())DonorBuildingModels.render(data.kind,data.grade,data.pose,piece.getWorld(),data,matrices,consumers,actualLight,overlay,highlight?0xff78cbef:0xffffffff);
            else RustModels.render(data.kind,data.grade,data.pose.yaw(),matrices,consumers,actualLight,overlay,highlight?0xff78cbef:0xffffffff);AddonModels.door(data,matrices,consumers,actualLight,overlay);matrices.pop();
        }
    }
    @Override public boolean rendersOutsideBoundingBox(BuildPieceEntity piece) { return true; }
    @Override public int getRenderDistance() { return 128; }
}
