package com.curiats.iramskr.compat.tacz;

import net.minecraft.resources.ResourceLocation;

record GunInfo(ResourceLocation id, String type, ResourceLocation ammoId, String fireMode, double range) {
}
