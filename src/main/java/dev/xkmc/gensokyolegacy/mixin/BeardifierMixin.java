package dev.xkmc.gensokyolegacy.mixin;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectList;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.levelgen.Beardifier;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.pools.JigsawJunction;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraftforge.common.world.PieceBeardifierModifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Forge patched {@code Beardifier} to honour {@link PieceBeardifierModifier} on a single structure
 * piece, so a jigsaw piece can override the structure's terrain adaptation and beardifier box.
 * Vanilla has no such hook; this injects at the head of the factory and rebuilds the same two lists
 * with the per-piece values.
 */
@Mixin(Beardifier.class)
public class BeardifierMixin {

	@Inject(method = "forStructuresInChunk", at = @At("HEAD"), cancellable = true)
	private static void gensokyolegacy$forStructuresInChunk(StructureManager structureManager, ChunkPos chunkPos,
															 CallbackInfoReturnable<Beardifier> cir) {
		int minX = chunkPos.getMinBlockX();
		int minZ = chunkPos.getMinBlockZ();
		ObjectList<Beardifier.Rigid> pieces = new ObjectArrayList<>(10);
		ObjectList<JigsawJunction> junctions = new ObjectArrayList<>(32);
		structureManager.startsForStructure(chunkPos,
						structure -> structure.terrainAdaptation() != TerrainAdjustment.NONE)
				.forEach(start -> {
					TerrainAdjustment structureAdjustment = start.getStructure().terrainAdaptation();
					for (StructurePiece piece : start.getPieces()) {
						if (!piece.isCloseToChunk(chunkPos, 12)) continue;
						PieceBeardifierModifier modifier = piece instanceof PieceBeardifierModifier m ? m : null;
						TerrainAdjustment adjustment = modifier == null
								? structureAdjustment : modifier.getTerrainAdjustment();
						BoundingBox box = modifier == null ? piece.getBoundingBox() : modifier.getBeardifierBox();
						if (piece instanceof PoolElementStructurePiece pool) {
							if (pool.getElement().getProjection() == StructureTemplatePool.Projection.RIGID) {
								int delta = modifier == null ? pool.getGroundLevelDelta() : modifier.getGroundLevelDelta();
								pieces.add(new Beardifier.Rigid(box, adjustment, delta));
							}
							for (JigsawJunction junction : pool.getJunctions()) {
								int x = junction.getSourceX();
								int z = junction.getSourceZ();
								if (x > minX - 12 && z > minZ - 12 && x < minX + 15 + 12 && z < minZ + 15 + 12) {
									junctions.add(junction);
								}
							}
						} else {
							int delta = modifier == null ? 0 : modifier.getGroundLevelDelta();
							pieces.add(new Beardifier.Rigid(box, adjustment, delta));
						}
					}
				});
		cir.setReturnValue(new Beardifier(pieces.iterator(), junctions.iterator()));
	}

}
