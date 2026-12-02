package net.minecraftforge.common.capabilities;

/**
 * Generic marker used as {@code new CapabilityToken<>() {}} so the capability's identity can be
 * derived from the declaring site. Forge generated a class per token; we key off the token
 * class's name instead, which is equally unique and needs no bytecode tricks.
 */
public class CapabilityToken<T> {
}
