package dev.xkmc.gensokyolegacy.content.entity.dolls.impl;

import dev.xkmc.gensokyolegacy.content.entity.dolls.BaseDollEntity;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;

/**
 * Shared base for all doll impl interfaces: exposes the implementing entity in a typed way so
 * feature interfaces inherit {@link #asDoll()} instead of each declaring their own cast. Named to
 * avoid clashing with NeoForge's {@code self()} defaults.
 */
public interface DollBaseImpl {

	default BaseDollEntity asDoll() {
		return (BaseDollEntity) this;
	}

	/**
	 * The vanilla synced data, redeclared here so defaults can read the accessors.
	 */
	default SynchedEntityData getEntityData() {
		// Do not *declare* the vanilla method here: Fabric only remaps declarations that live in
		// vanilla classes, so a redeclaration keeps its named form while Entity's method is remapped
		// at runtime and the JVM reports AbstractMethodError. Calling through the superclass works.
		return ((Entity) this).getEntityData();
	}

}
