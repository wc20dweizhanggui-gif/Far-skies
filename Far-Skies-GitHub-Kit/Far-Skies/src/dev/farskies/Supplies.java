package dev.farskies;

/** Quantities in whole blocks. Three matching ore items count as one mineral block. */
public record Supplies(int coal, int lapis, int copper) {
  public static final Supplies NONE = new Supplies(0, 0, 0);
  public static final Supplies TAKEOFF = new Supplies(1, 0, 0);
  public static final Supplies LOCAL = new Supplies(1, 1, 0);
  public static final Supplies KNOWN = new Supplies(2, 1, 1);
  public static final Supplies DISCOVERY = new Supplies(3, 2, 2);
  public static final int ORE_PER_BLOCK = 3;

  public Supplies {
    if (coal < 0 || lapis < 0 || copper < 0)
      throw new IllegalArgumentException("negative supplies");
  }

  public static Supplies inventory(int coal, int lapis, int copper, int lapisOre, int copperOre) {
    return new Supplies(coal, lapis + lapisOre / ORE_PER_BLOCK, copper + copperOre / ORE_PER_BLOCK);
  }

  public Supplies times(int rate) {
    return switch (rate) {
      case 0 -> NONE;
      case 1 -> this;
      case 2, 3, 4 -> new Supplies(coal * rate, lapis * rate, copper * rate);
      default -> throw new IllegalArgumentException("bad multiplier");
    };
  }

  public Supplies cap(Supplies limit) {
    return new Supplies(
        Math.min(coal, limit.coal), Math.min(lapis, limit.lapis), Math.min(copper, limit.copper));
  }

  public boolean free() {
    return coal == 0 && lapis == 0 && copper == 0;
  }

  public String shortfall(Supplies due) {
    if (coal < due.coal) return need(due.coal - coal, "coal");
    if (lapis < due.lapis) return need(due.lapis - lapis, "lapis");
    if (copper < due.copper) return need(due.copper - copper, "copper");
    return "";
  }

  private static String need(int n, String name) {
    return "Need " + n + " " + name + (n == 1 ? " block" : " blocks");
  }
}
