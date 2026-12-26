package dev.farskies;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.*;
import net.minecraft.world.level.Level;

public enum SystemChart {
  HOME("overworld", "Hearth", 0x73e4bb, 0),
  SIROCCO("sirocco", "Sirocco", 0xffad68, 0x19dcda8a32be97c5L),
  BOREAL("boreal", "Boreal", 0x93dcff, 0x774d94b27cd899c3L),
  PELAGOS("pelagos", "Pelagos", 0x40e3df, 0xa87e1a4d9232bc09L),
  VIRIDIA("viridia", "Viridia", 0xffb2d6, 0x16a84f2cd12ae14eL),
  MOSAIC("mosaic", "Mosaic", 0xc2a1ff, 0xc47361983af8009bL);
  public static final SystemChart[] ALL = values();
  public final String id, name;
  public final int rgb;
  public final long salt;
  public final ResourceKey<Level> key;

  SystemChart(String id, String name, int color, long salt) {
    this.id = id;
    this.name = name;
    rgb = color;
    this.salt = salt;
    key = salt == 0 ? Level.OVERWORLD : ResourceKey.create(Registries.DIMENSION, ident(id));
  }

  public static Identifier ident(String path) {
    return Identifier.fromNamespaceAndPath("farskies", path);
  }

  public static SystemChart at(Level l) {
    if (l != null && Galaxy.number(l) > 0) return MOSAIC;
    if (l != null) for (var b : ALL) if (l.dimension().equals(b.key)) return b;
    return null;
  }
}
