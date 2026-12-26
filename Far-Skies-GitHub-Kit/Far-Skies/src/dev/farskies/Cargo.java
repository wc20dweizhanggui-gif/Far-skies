package dev.farskies;

import java.util.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;

/** Main inventory and hotbar only. Build the full debit before shrinking any stack. */
final class Cargo {
  private static final Item COPPER = Items.COPPER_BLOCK.weathering().unaffected();

  static Supplies count(ServerPlayer p) {
    int coal = 0, lapis = 0, copper = 0, blueOre = 0, orangeOre = 0;
    for (var s : p.getInventory().getNonEquipmentItems()) {
      if (s.isEmpty()) continue;
      var item = s.getItem();
      if (item == Items.COAL_BLOCK) coal += s.count();
      else if (item == Items.LAPIS_BLOCK) lapis += s.count();
      else if (item == COPPER || item == Items.RAW_COPPER_BLOCK) copper += s.count();
      else if (item == Items.LAPIS_ORE || item == Items.DEEPSLATE_LAPIS_ORE) blueOre += s.count();
      else if (item == Items.COPPER_ORE || item == Items.DEEPSLATE_COPPER_ORE)
        orangeOre += s.count();
    }
    return Supplies.inventory(coal, lapis, copper, blueOre, orangeOre);
  }

  private record Debit(ItemStack stack, int quantity) {}

  private static int select(ServerPlayer p, List<Debit> list, int need, Item first, Item second) {
    if (need == 0) return 0;
    for (var s : p.getInventory().getNonEquipmentItems()) {
      if (s.isEmpty() || (s.getItem() != first && s.getItem() != second)) continue;
      int pay = Math.min(need, s.count());
      list.add(new Debit(s, pay));
      need -= pay;
      if (need == 0) break;
    }
    return need;
  }

  // Called on the server thread after successful boarding or transfer. Spend storage blocks
  // before ore even if a stack of Silk Touch ore is in an earlier slot.
  static boolean pay(ServerPlayer p, Supplies due) {
    if (due.free()) return true;
    var bill = new ArrayList<Debit>(5);
    if (select(p, bill, due.coal(), Items.COAL_BLOCK, null) != 0) return false;
    int blue = select(p, bill, due.lapis(), Items.LAPIS_BLOCK, null);
    int orange = select(p, bill, due.copper(), COPPER, Items.RAW_COPPER_BLOCK);
    if (select(p, bill, blue * Supplies.ORE_PER_BLOCK, Items.LAPIS_ORE, Items.DEEPSLATE_LAPIS_ORE)
            != 0
        || select(
                p,
                bill,
                orange * Supplies.ORE_PER_BLOCK,
                Items.COPPER_ORE,
                Items.DEEPSLATE_COPPER_ORE)
            != 0) return false;
    for (var d : bill) d.stack.shrink(d.quantity);
    p.getInventory().setChanged();
    return true;
  }
}
