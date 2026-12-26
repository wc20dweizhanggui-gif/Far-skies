import dev.farskies.FlightPlan;
import dev.farskies.Supplies;

public class Fares {
  private static void check(boolean ok, String name) {
    if (!ok) throw new AssertionError(name);
  }

  public static void main(String[] args) {
    int combinations = 0;
    for (int rate = 0; rate <= 4; rate++) {
      check(Supplies.TAKEOFF.times(rate).equals(new Supplies(rate, 0, 0)), "Hearth launch");
      for (int coal = 0; coal <= 13; coal++)
        for (int lapis = 0; lapis <= 9; lapis++)
          for (int copper = 0; copper <= 9; copper++) {
            var stock = new Supplies(coal, lapis, copper);
            var plan = new FlightPlan(true, rate, stock, 160, 0, 0, "");
            check(plan.equals(FlightPlan.decode(plan.encode())), "Chart sync");
            var face = plan.cost(true, false, false);
            var home = plan.cost(false, true, false);
            var known = plan.cost(false, false, false);
            var next = plan.cost(false, false, true);
            check(face.equals(new Supplies(rate, rate, 0)), "Face jump");
            check(home.free() && plan.blocked(home, false).isEmpty(), "Reserve");
            check(known.equals(new Supplies(2 * rate, rate, rate)), "Known");
            check(next.equals(new Supplies(3 * rate, 2 * rate, 2 * rate)), "Discovery");
            check(
                plan.blocked(next, true).isEmpty()
                    == (coal >= 3 * rate && lapis >= 2 * rate && copper >= 2 * rate),
                "Discovery inventory");
            check(
                plan.blocked(known, false).isEmpty()
                    == (coal >= 2 * rate && lapis >= rate && copper >= rate),
                "Known inventory");
            check(
                plan.blocked(face, false).isEmpty() == (coal >= rate && lapis >= rate),
                "Local inventory");
            check(next.cap(known).equals(known) && known.cap(next).equals(known), "Quote cap");
            combinations++;
          }
    }
    for (int a = 0; a <= 30; a++)
      for (int b = 0; b <= 30; b++) {
        check(
            Supplies.inventory(4, 1, 2, a, b).equals(new Supplies(4, 1 + a / 3, 2 + b / 3)),
            "Exact ore groups");
      }
    var stock = Supplies.DISCOVERY;
    var p = new FlightPlan(true, 1, stock, 160, 0, 0, "signal 1");
    check(
        !p.blocked(stock, true).isEmpty() && p.blocked(Supplies.KNOWN, false).isEmpty(), "Survey");
    check(p.equals(FlightPlan.decode(p.encode())), "Named survey");
    check(FlightPlan.FREE.cost(false, false, true).free(), "Bypass");
    check(
        !new FlightPlan(true, 1, stock, 160, 1, 0, "").blocked(Supplies.NONE, false).isEmpty(),
        "Altitude");
    check(
        !new FlightPlan(true, 1, stock, 160, 0, 1, "").blocked(Supplies.NONE, false).isEmpty(),
        "Damage");
    check(new Supplies(3, 2, 1).shortfall(stock).equals("Need 1 copper block"), "Missing copper");
    check(new Supplies(3, 0, 2).shortfall(stock).equals("Need 2 lapis blocks"), "Missing lapis");
    check(new Supplies(2, 2, 2).shortfall(stock).equals("Need 1 coal block"), "Missing coal");
    System.out.println(
        "Passed "
            + combinations
            + " cargo configurations, 961 ore pairs, rules, quote caps and shortage messages");
  }
}
