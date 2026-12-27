package hallrenewed;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.combat.ShipAPI.HullSize;
import com.fs.starfarer.api.combat.ShipHullSpecAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The donated ships. They live in the save, not in the building, so they survive the building being
 * shut down or its colony being lost.
 */
public final class Exhibits {

    private static final String KEY = "htr_exhibits";
    private static final String GIFTS_KEY = "htr_gifts";

    private Exhibits() {
    }

    /** The live list. Change it with add and remove. */
    @SuppressWarnings("unchecked")
    public static List<FleetMemberAPI> all() {
        Map<String, Object> data = Global.getSector().getPersistentData();
        Object list = data.get(KEY);
        if (!(list instanceof List)) {
            list = new ArrayList<FleetMemberAPI>();
            data.put(KEY, list);
        }
        return (List<FleetMemberAPI>) list;
    }

    /** Ship id to the relationship points its donation gave. */
    @SuppressWarnings("unchecked")
    private static Map<String, Integer> gifts() {
        Map<String, Object> data = Global.getSector().getPersistentData();
        Object map = data.get(GIFTS_KEY);
        if (!(map instanceof Map)) {
            map = new HashMap<String, Integer>();
            data.put(GIFTS_KEY, map);
        }
        return (Map<String, Integer>) map;
    }

    static void add(FleetMemberAPI ship, int gift) {
        all().add(ship);
        gifts().put(ship.getId(), gift);
    }

    /** Returns the relationship points its donation gave. */
    static int remove(FleetMemberAPI ship) {
        int gift = giftOf(ship);
        all().remove(ship);
        gifts().remove(ship.getId());
        return gift;
    }

    static int giftOf(FleetMemberAPI ship) {
        return gifts().getOrDefault(ship.getId(), 0);
    }

    /** Relationship points for donating this ship. */
    public static int gift(FleetMemberAPI ship) {
        return ship.getHullSpec().getHullSize() == HullSize.CAPITAL_SHIP ? 10 : 5;
    }

    /** Whether any form of this ship is on display. */
    public static boolean has(ShipHullSpecAPI hull) {
        String id = UniqueShips.idOf(hull);
        for (FleetMemberAPI ship : all()) {
            if (id != null && id.equals(UniqueShips.idOf(ship.getHullSpec()))) return true;
        }
        return false;
    }

    public static int count() {
        return all().size();
    }

    /** Credits a month from every ship on display, before any bonus. */
    public static int baseCredits() {
        int total = 0;
        for (FleetMemberAPI ship : all()) total += credits(ship);
        return total;
    }

    /** Credits a month one ship earns, by its size. */
    public static int credits(FleetMemberAPI ship) {
        switch (ship.getHullSpec().getHullSize()) {
            case CAPITAL_SHIP:
                return 6000;
            case CRUISER:
                return 3000;
            case DESTROYER:
                return 1500;
            default:
                return 750;
        }
    }
}
