import java.util.*;

/** A donor RBC unit sitting in the blood bank fridge. */
class Unit {
    String id;
    String abo;
    boolean rh;
    Set<String> antigens = new HashSet<>();

    String typeStr() { return abo + (rh ? " POS" : " NEG"); }

    String agStr() {
        StringBuilder sb = new StringBuilder();
        for (String a : Order.ANTIGENS) {
            sb.append(Order.agName(a)).append(antigens.contains(a) ? "+ " : "- ");
        }
        return sb.toString().trim();
    }
}
