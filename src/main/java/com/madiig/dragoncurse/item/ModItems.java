package com.madiig.dragoncurse.item;

import com.madiig.dragoncurse.DragonCurse;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

public final class ModItems {
    public static final Item CURSE_BOOK = reg("curse_book",
            new CurseBookItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final Item EXCALIBUR_SCROLL = reg("excalibur_scroll",
            new ExcaliburScrollItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));
    public static final Item EXCALIBUR = reg("excalibur",
            new ExcaliburItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    private ModItems() {}

    private static Item reg(String name, Item item) {
        return Registry.register(BuiltInRegistries.ITEM, DragonCurse.id(name), item);
    }

    public static void init() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT).register(e -> e.accept(EXCALIBUR));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(e -> {
            e.accept(CURSE_BOOK);
            e.accept(EXCALIBUR_SCROLL);
        });
    }
}
