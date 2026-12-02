package net.minecraftforge.common.world;

import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;

/**
 * Forge's structure-piece extension used by the terrain beardifier. Vanilla's {@code Beardifier} does not
 * consult it, so the port adds equivalent handling where the piece is generated.
 */
public interface PieceBeardifierModifier {

	BoundingBox getBeardifierBox();

	TerrainAdjustment getTerrainAdjustment();

	int getGroundLevelDelta();

}
