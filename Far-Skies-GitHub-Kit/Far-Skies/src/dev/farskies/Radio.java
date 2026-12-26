package dev.farskies;

import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

public final class Radio {
  public static final int CHART = -1,
      ARRIVE = -2,
      ABORT = -3,
      SKIP = -4,
      REQUEST = -5,
      MAP = -6,
      GALAXY = -7,
      ROUTE = -8,
      TITLE = -9,
      RULES = -10,
      BRIEF = -11,
      NOTES = -12;

  public record Order(int target, long address) implements CustomPacketPayload {
    public Order(int target) {
      this(target, 0L);
    }

    public static final Type<Order> ID = new Type<>(SystemChart.ident("order"));
    public static final StreamCodec<RegistryFriendlyByteBuf, Order> CODEC =
        StreamCodec.composite(
            ByteBufCodecs.VAR_INT,
            Order::target,
            ByteBufCodecs.VAR_LONG,
            Order::address,
            Order::new);

    public Type<Order> type() {
      return ID;
    }
  }

  public record Signal(int code, String text) implements CustomPacketPayload {
    public static final Type<Signal> ID = new Type<>(SystemChart.ident("signal"));
    public static final StreamCodec<RegistryFriendlyByteBuf, Signal> CODEC =
        StreamCodec.composite(
            ByteBufCodecs.VAR_INT,
            Signal::code,
            ByteBufCodecs.STRING_UTF8,
            Signal::text,
            Signal::new);

    public Type<Signal> type() {
      return ID;
    }
  }

  public record Terrain(String index, byte[] data) implements CustomPacketPayload {
    public static final Type<Terrain> ID = new Type<>(SystemChart.ident("orbit"));
    public static final StreamCodec<RegistryFriendlyByteBuf, Terrain> CODEC =
        StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8,
            Terrain::index,
            ByteBufCodecs.BYTE_ARRAY,
            Terrain::data,
            Terrain::new);

    public Type<Terrain> type() {
      return ID;
    }
  }

  public static void init() {
    PayloadTypeRegistry.clientboundPlay().register(Signal.ID, Signal.CODEC);
    PayloadTypeRegistry.clientboundPlay().register(Terrain.ID, Terrain.CODEC);
    PayloadTypeRegistry.serverboundPlay().register(Order.ID, Order.CODEC);
    ServerPlayNetworking.registerGlobalReceiver(
        Order.ID,
        (o, c) -> {
          var p = c.player();
          p.level().getServer().execute(() -> Flight.order(p, o.target(), o.address()));
        });
  }

  static void send(ServerPlayer p, int code, String text) {
    if (ServerPlayNetworking.canSend(p, Signal.ID))
      ServerPlayNetworking.send(p, new Signal(code, text));
  }
}
