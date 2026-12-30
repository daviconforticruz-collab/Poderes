package poderes;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public class Poderes implements ModInitializer {
    @Override
    public void onInitialize() {
        String[] ids = {"fire_1", "fire_2", "fire_3", "fire_4", "fire_s"};
        for (int i = 0; i < ids.length; i++) {
            Item item = Registry.register(Registries.ITEM, Identifier.of("poderes", ids[i]),
                    new FogoItem(new Item.Settings().maxCount(1), i));
            ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(e -> e.add(item));
        }
        ServerTickEvents.END_SERVER_TICK.register(server -> Tarefas.tick());
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> Tarefas.encerrar());
    }
}
