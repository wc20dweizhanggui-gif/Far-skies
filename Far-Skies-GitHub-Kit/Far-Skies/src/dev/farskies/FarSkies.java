package dev.farskies;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

public final class FarSkies implements ModInitializer {
  public static final Identifier ID = SystemChart.ident("kestrel");
  public static EntityType<Kestrel> CRAFT;
  public static Item CORE;
  public static TicketType ARRIVAL;

  public void onInitialize() {
    CRAFT =
        Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            ID,
            EntityType.Builder.<Kestrel>of(Kestrel::new, MobCategory.MISC)
                .sized(1.65f, .87f)
                .passengerAttachments(.76f)
                .clientTrackingRange(10)
                .updateInterval(1)
                .fireImmune()
                .noLootTable()
                .build(ResourceKey.create(Registries.ENTITY_TYPE, ID)));
    CORE =
        Registry.register(
            BuiltInRegistries.ITEM,
            ID,
            new Core(
                new Item.Properties()
                    .setId(ResourceKey.create(Registries.ITEM, ID))
                    .stacksTo(1)
                    .fireResistant()
                    .rarity(Rarity.RARE)
                    .component(
                        net.minecraft.core.component.DataComponents.LORE,
                        new net.minecraft.world.item.component.ItemLore(
                            java.util.List.of(
                                net.minecraft.network.chat.Component.literal(
                                    "Use to fly. Sneak + use to survey."),
                                net.minecraft.network.chat.Component.literal(
                                    "Pack blocks of coal, lapis and copper."))))));
    ARRIVAL =
        Registry.register(
            BuiltInRegistries.TICKET_TYPE, SystemChart.ident("approach"), new TicketType(0L, 2));
    CreativeModeTabEvents.modifyOutputEvent(
            ResourceKey.create(
                Registries.CREATIVE_MODE_TAB,
                Identifier.withDefaultNamespace("tools_and_utilities")))
        .register(out -> out.accept(CORE));
    Expedition.init();
    Radio.init();
    ServerLifecycleEvents.SERVER_STARTED.register(Galaxy::boot);
    ServerLifecycleEvents.SERVER_STOPPED.register(Galaxy::close);
    net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL
        .register(
            (p, from, to) -> {
              if (Galaxy.is(to.getServer())) Galaxy.of(to.getServer()).arrived(p);
            });
    net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents.COPY_FROM.register(
        (old, next, alive) -> {
          for (String s : old.entityTags()) if (s.startsWith("farskies.")) next.addTag(s);
        });
    ServerTickEvents.END_SERVER_TICK.register(Flight::tick);
    ServerLifecycleEvents.SERVER_STOPPING.register(s -> Flight.stop());
    ServerPlayConnectionEvents.DISCONNECT.register(
        (c, s) -> s.execute(() -> Flight.disconnect(c.getPlayer())));
  }

  static final class Core extends Item {
    Core(Properties props) {
      super(props);
    }

    public InteractionResult use(Level l, Player user, InteractionHand hand) {
      if (user instanceof ServerPlayer p && !p.isSpectator() && p.isAlive()) {
        if (p.getVehicle() instanceof Kestrel) Flight.order(p, Radio.REQUEST);
        else if (!p.isPassenger()) Flight.deploy(p);
      }
      return InteractionResult.SUCCESS;
    }
  }
}
