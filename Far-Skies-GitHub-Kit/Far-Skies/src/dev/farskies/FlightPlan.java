package dev.farskies;

/** Shared by chart, preflight checks and the final server debit. */
public record FlightPlan(
    boolean expedition,
    int multiplier,
    Supplies stock,
    int altitude,
    int remaining,
    int delay,
    String survey) {
  public static final FlightPlan FREE = new FlightPlan(false, 0, Supplies.NONE, 0, 0, 0, "");

  public Supplies cost(boolean local, boolean reserve, boolean discovery) {
    if (!expedition || reserve) return Supplies.NONE;
    return (local ? Supplies.LOCAL : discovery ? Supplies.DISCOVERY : Supplies.KNOWN)
        .times(multiplier);
  }

  public String blocked(Supplies due, boolean discovery) {
    if (!expedition) return "";
    if (delay > 0) return "Damage lock  /  " + delay + "s";
    if (discovery && !survey.isEmpty()) return "Survey " + survey + " first";
    if (remaining > 0) return "Climb to Y " + altitude;
    return stock.shortfall(due);
  }

  public String label(String action, Supplies due, boolean reserve, boolean discovery) {
    if (!expedition) return action;
    String reason = blocked(due, discovery);
    if (!reason.isEmpty()) return reason;
    if (reserve) return "Return  /  Free";
    return discovery ? "Explore  >" : "Jump  >";
  }

  public String encode() {
    if (!expedition) return "-";
    return multiplier
        + ";"
        + stock.coal()
        + ";"
        + stock.lapis()
        + ";"
        + stock.copper()
        + ";"
        + altitude
        + ";"
        + remaining
        + ";"
        + delay
        + ";"
        + survey;
  }

  public static FlightPlan decode(String line) {
    if (line.equals("-")) return FREE;
    String[] v = line.split(";", -1);
    if (v.length != 8) return FREE;
    try {
      int rate = Integer.parseInt(v[0]);
      if (rate < 0 || rate > 4) return FREE;
      return new FlightPlan(
          true,
          rate,
          new Supplies(Integer.parseInt(v[1]), Integer.parseInt(v[2]), Integer.parseInt(v[3])),
          Integer.parseInt(v[4]),
          Integer.parseInt(v[5]),
          Integer.parseInt(v[6]),
          v[7]);
    } catch (IllegalArgumentException ex) {
      return FREE;
    }
  }
}
