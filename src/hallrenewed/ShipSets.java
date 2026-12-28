package hallrenewed;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.loading.HullModSpecAPI;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The sets: data/config/htr_sets.csv. All ships of a set on display unlock its hullmod, for good. */
final class ShipSets {

    private static final String FILE = "data/config/htr_sets.csv";

    /** One row of the file. */
    static final class ShipSet {
        final String name;
        final HullModSpecAPI hullmod;
        final List<UniqueShips.Entry> ships;

        private ShipSet(String name, HullModSpecAPI hullmod, List<UniqueShips.Entry> ships) {
            this.name = name;
            this.hullmod = hullmod;
            this.ships = ships;
        }

        /** Ships that count: those of mods that are not installed do not. */
        int size() {
            int count = 0;
            for (UniqueShips.Entry ship : ships) if (ship.hull != null) count++;
            return count;
        }

        int shown(Set<String> onDisplay) {
            int count = 0;
            for (UniqueShips.Entry ship : ships) if (ship.hull != null && onDisplay.contains(ship.id)) count++;
            return count;
        }

        boolean unlocked() {
            return Global.getSector().getCharacterData().knowsHullMod(hullmod.getId());
        }
    }

    private static List<ShipSet> sets;

    private ShipSets() {
    }

    static List<ShipSet> all() {
        if (sets != null) return sets;
        List<ShipSet> list = new ArrayList<>();
        try {
            Map<String, UniqueShips.Entry> ships = new HashMap<>();
            for (UniqueShips.Entry ship : UniqueShips.all()) ships.put(ship.id, ship);
            JSONArray rows = Global.getSettings().getMergedSpreadsheetDataForMod("set id", FILE, "hall_of_triumph_renewed");
            for (int i = 0; i < rows.length(); i++) {
                JSONObject row = rows.getJSONObject(i);
                if (row.getString("set id").trim().isEmpty()) continue;
                List<UniqueShips.Entry> members = new ArrayList<>();
                for (String id : row.getString("ships").split(";")) {
                    UniqueShips.Entry ship = ships.get(id.trim());
                    if (ship == null) throw new RuntimeException(id + " is not in the list of unique ships");
                    members.add(ship);
                }
                String mod = row.getString("hullmod").trim();
                HullModSpecAPI spec = Global.getSettings().getHullModSpec(mod);
                if (spec == null) throw new RuntimeException("no hullmod " + mod);
                list.add(new ShipSet(row.getString("name").trim(), spec, members));
            }
        } catch (Exception e) {
            throw new RuntimeException("Could not read " + FILE, e);
        }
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

    /** Teaches the player the hullmods of finished sets. Returns the sets that were new. */
    static List<ShipSet> unlock() {
        List<ShipSet> done = new ArrayList<>();
        Set<String> shown = onDisplay();
        for (ShipSet set : all()) {
            int size = set.size();
            if (size == 0 || set.shown(shown) < size || set.unlocked()) continue;
            Global.getSector().getCharacterData().addHullMod(set.hullmod.getId());
            done.add(set);
        }
        return done;
    }
}
