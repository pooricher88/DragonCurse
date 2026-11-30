package com.madiig.dragoncurse.entity;

import com.madiig.dragoncurse.DragonCurse;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class ModEntities {
    public static final EntityType<MegaIfrit> MEGA_IFRIT = Registry.register(BuiltInRegistries.ENTITY_TYPE,
            DragonCurse.id("mega_ifrit"),
            EntityType.Builder.<MegaIfrit>of(MegaIfrit::new, MobCategory.MONSTER)
                    .sized(1.2f, 3.6f).fireImmune().clientTrackingRange(10).build("mega_ifrit"));

    private ModEntities() {}

    public static void init() {
        FabricDefaultAttributeRegistry.register(MEGA_IFRIT, MegaIfrit.createAttributes());
    }
}
