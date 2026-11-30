package com.madiig.dragoncurse.world;

import com.madiig.dragoncurse.DragonCurse;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;

public final class ModStructures {
    public static final StructurePieceType IFRIT_ARENA = Registry.register(BuiltInRegistries.STRUCTURE_PIECE,
            DragonCurse.id("ifrit_arena"), (StructurePieceType.ContextlessType) IfritArenaPiece::new);

    private ModStructures() {}

    public static void init() {}
}
