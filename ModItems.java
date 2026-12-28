package com.godpower;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

public final class ModItems {
    public static void register() {
        add("power_scroll", MagicItem.Kind.SCROLL);
        add("lightning_staff", MagicItem.Kind.LIGHTNING);
        add("teleport_staff", MagicItem.Kind.TELEPORT);
        add("healing_crystal", MagicItem.Kind.HEAL);
    }

    private static void add(String name, MagicItem.Kind kind) {
        RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(GodPower.MOD_ID, name));
        Item item = Registry.register(Registries.ITEM, key,
                new MagicItem(kind, new Item.Settings().registryKey(key).maxCount(1)));
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(entries -> entries.add(item));
    }
}
