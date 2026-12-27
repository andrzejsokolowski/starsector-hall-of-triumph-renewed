package hallrenewed;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.fleet.FleetMemberAPI;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The donated ships. They live in the save, not in the building, so they survive the building being
 * shut down or its colony being lost.
 */
public final class Exhibits {

    private static final String KEY = "htr_exhibits";

    private Exhibits() {
    }

    /** The live list: add to it or remove from it to change what is on display. */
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
                return 12000;
            case CRUISER:
                return 6000;
            case DESTROYER:
                return 3000;
            default:
                return 1500;
        }
    }
}
