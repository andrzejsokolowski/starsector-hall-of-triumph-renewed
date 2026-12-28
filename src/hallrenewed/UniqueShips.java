package hallrenewed;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.combat.ShipHullSpecAPI;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The ships the Hall accepts: data/config/htr_unique_ships.csv. Other mods can add rows with the same file. */
public final class UniqueShips {

    private static final String FILE = "data/config/htr_unique_ships.csv";

    /** One row of the file. */
    static final class Entry {
        final String id, name, mod;
        /** Null when its mod is not installed. */
        final ShipHullSpecAPI hull;
        /** False for plain recolors: the Hall takes them, but they are in no set. */
        final boolean inSet;

        private Entry(String id, String name, String mod, ShipHullSpecAPI hull, boolean inSet) {
            this.id = id;
            this.name = name;
            this.mod = mod;
            this.hull = hull;
            this.inSet = inSet;
        }
    }

    /** Hull id, of any form of the ship, to the id of its row. */
    private static Map<String, String> ships;
    private static List<Entry> entries;

    private UniqueShips() {
    }

    private static void load() {
        if (ships != null) return;
        Map<String, String> found = new HashMap<>();
        List<Entry> list = new ArrayList<>();
        try {
            Map<String, ShipHullSpecAPI> hulls = new HashMap<>();
            for (ShipHullSpecAPI hull : Global.getSettings().getAllShipHullSpecs()) hulls.put(hull.getHullId(), hull);
            JSONArray rows = Global.getSettings().getMergedSpreadsheetDataForMod("hull id", FILE, "hall_of_triumph_renewed");
            for (int i = 0; i < rows.length(); i++) {
                JSONObject row = rows.getJSONObject(i);
                String id = row.getString("hull id").trim();
                if (id.isEmpty()) continue;
                found.put(id, id);
                for (String form : row.optString("other forms").split(";")) {
                    if (!form.trim().isEmpty()) found.put(form.trim(), id);
                }
                list.add(new Entry(id, row.getString("name").trim(), row.getString("mod").trim(), hulls.get(id),
                        !row.optString("no set").trim().equals("yes")));
            }
        } catch (Exception e) {
            throw new RuntimeException("Could not read " + FILE, e);
        }
        ships = found;
        entries = list;
    }

    /** Every row, in the file's order, ships of mods that are not installed too. */
    static List<Entry> all() {
        load();
        return entries;
    }

    /** The same for every form of one ship, damaged ones too. Null for a ship the Hall does not accept. */
    public static String idOf(ShipHullSpecAPI hull) {
        load();
        String id = ships.get(hull.getHullId());
        if (id == null && hull.isDHull()) id = ships.get(hull.getDParentHullId());
        if (id == null && hull.isDHull()) id = ships.get(hull.getRestoredToHullId());
        return id;
    }
}
