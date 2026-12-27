package hallrenewed;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.combat.ShipHullSpecAPI;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

/** The ships the Hall accepts: data/config/htr_unique_ships.csv. Other mods can add rows with the same file. */
public final class UniqueShips {

    private static final String FILE = "data/config/htr_unique_ships.csv";

    /** Hull id, of any form of the ship, to the id of its row. */
    private static Map<String, String> ships;

    private UniqueShips() {
    }

    private static Map<String, String> ships() {
        if (ships != null) return ships;
        Map<String, String> found = new HashMap<>();
        try {
            JSONArray rows = Global.getSettings().getMergedSpreadsheetDataForMod("hull id", FILE, "hall_of_triumph_renewed");
            for (int i = 0; i < rows.length(); i++) {
                JSONObject row = rows.getJSONObject(i);
                String id = row.getString("hull id").trim();
                if (id.isEmpty()) continue;
                found.put(id, id);
                for (String form : row.optString("other forms").split(";")) {
                    if (!form.trim().isEmpty()) found.put(form.trim(), id);
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Could not read " + FILE, e);
        }
        ships = found;
        return found;
    }

    /** The same for every form of one ship, damaged ones too. Null for a ship the Hall does not accept. */
    public static String idOf(ShipHullSpecAPI hull) {
        String id = ships().get(hull.getHullId());
        if (id == null && hull.isDHull()) id = ships().get(hull.getDParentHullId());
        if (id == null && hull.isDHull()) id = ships().get(hull.getRestoredToHullId());
        return id;
    }
}
