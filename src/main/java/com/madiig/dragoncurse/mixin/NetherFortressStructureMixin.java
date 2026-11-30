package com.madiig.dragoncurse.mixin;

import com.madiig.dragoncurse.world.IfritArenaPiece;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.structures.NetherFortressPieces;
import net.minecraft.world.level.levelgen.structure.structures.NetherFortressStructure;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Додає до кожної Пекельної фортеці нову кімнату — залу Мега Іфрита. */
@Mixin(NetherFortressStructure.class)
public abstract class NetherFortressStructureMixin {
    @Inject(method = "generatePieces", at = @At("TAIL"))
    private static void dc$addIfritArena(StructurePiecesBuilder builder, Structure.GenerationContext context, CallbackInfo ci) {
        StructurePiece start = null;
        for (StructurePiece p : ((StructurePiecesBuilderAccessor) builder).dc$getPieces()) {
            if (p instanceof NetherFortressPieces.StartPiece) {
                start = p;
                break;
            }
        }
        if (start == null) return;
        BoundingBox b = start.getBoundingBox();
        int sx = b.getCenter().getX();
        int sz = b.getCenter().getZ();
        int floorTop = b.minY() + 4;
        int fy = b.minY() - 13;
        if (fy < 33) return;
        builder.addPiece(new IfritArenaPiece(sx, sz, floorTop, fy));
    }
}
