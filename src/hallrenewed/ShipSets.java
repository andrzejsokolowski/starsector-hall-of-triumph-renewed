package hallrenewed;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.loading.HullModSpecAPI;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The sets: one for each mod, with all its accepted ships but plain recolors, and one for the base game. The sets named in
 * data/config/htr_sets.csv unlock a hullmod, for good, once enough of their ships are on display.
 */
final class ShipSets {

    private static final String FILE = "data/config/htr_sets.csv";
    /** The most ships a hullmod asks for. Smaller sets need all of theirs. */
    private static final int MOST_NEEDED = 10;

    static final class ShipSet {
        /** The mod the ships come from. */
        final String name;
        /** Null for a set without one. */
        final HullModSpecAPI hullmod;
        final List<UniqueShips.Entry> ships;

        private ShipSet(String name, HullModSpecAPI hullmod, List<UniqueShips.Entry> ships) {
            this.name = name;
            this.hullmod = hullmod;
            this.ships = ships;
        }

        /** Ships that are in the game: 0 when the mod is not installed. */
        int size() {
            int count = 0;
            for (UniqueShips.Entry ship : ships) if (ship.hull != null) count++;
            return count;
        }

        /** Ships on display that unlock the hullmod. */
        int needed() {
            return Math.min(MOST_NEEDED, size());
        }

        int shown(Set<String> onDisplay) {
            int count = 0;
            for (UniqueShips.Entry ship : ships) if (ship.hull != null && onDisplay.contains(ship.id)) count++;
            return count;
        }

        boolean unlocked() {
            return hullmod != null && Global.getSector().getCharacterData().knowsHullMod(hullmod.getId());
        }

        private int rank() {
            return size() == 0 ? 2 : hullmod == null ? 1 : 0;
        }
    }

    private static List<ShipSet> sets;

    private ShipSets() {
    }

    /** Sets with a hullmod first, then the others, then those of mods that are not installed. */
    static List<ShipSet> all() {
        if (sets != null) return sets;
        List<ShipSet> list = new ArrayList<>();
        try {
            Map<String, List<UniqueShips.Entry>> mods = new LinkedHashMap<>();
            for (UniqueShips.Entry ship : UniqueShips.all()) {
                if (ship.inSet) mods.computeIfAbsent(ship.mod, k -> new ArrayList<>()).add(ship);
            }
            Map<String, HullModSpecAPI> hullmods = new HashMap<>();
            JSONArray rows = Global.getSettings().getMergedSpreadsheetDataForMod("mod", FILE, "hall_of_triumph_renewed");
            for (int i = 0; i < rows.length(); i++) {
                JSONObject row = rows.getJSONObject(i);
                String mod = row.getString("mod").trim();
                if (mod.isEmpty()) continue;
                if (!mods.containsKey(mod)) throw new RuntimeException("no unique ships from " + mod);
                HullModSpecAPI spec = Global.getSettings().getHullModSpec(row.getString("hullmod").trim());
                if (spec == null) throw new RuntimeException("no hullmod " + row.getString("hullmod"));
                hullmods.put(mod, spec);
            }
            mods.forEach((mod, ships) -> list.add(new ShipSet(mod, hullmods.get(mod), ships)));
        } catch (Exception e) {
            throw new RuntimeException("Could not read " + FILE, e);
        }
        list.sort(Comparator.comparingInt(ShipSet::rank));
        sets = list;
        return sets;
    }

    /** The set a ship belongs to, or null. */
    static ShipSet of(String shipId) {
        for (ShipSet set : all()) for (UniqueShips.Entry ship : set.ships) if (ship.id.equals(shipId)) return set;
        return null;
    }

    static Set<String> onDisplay() {
        Set<String> ids = new HashSet<>();
        Exhibits.all().forEach(ship -> ids.add(UniqueShips.idOf(ship.getHullSpec())));
        return ids;
    }

    /** Teaches the player the hullmods they have enough ships for. Returns the sets that were new. */
    static List<ShipSet> unlock() {
        List<ShipSet> done = new ArrayList<>();
        Set<String> shown = onDisplay();
        for (ShipSet set : all()) {
            if (set.hullmod == null || set.size() == 0 || set.shown(shown) < set.needed() || set.unlocked()) continue;
            Global.getSector().getCharacterData().addHullMod(set.hullmod.getId());
            done.add(set);
        }
        return done;
    }
}
