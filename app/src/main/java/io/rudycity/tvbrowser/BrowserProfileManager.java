package io.rudycity.tvbrowser;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONException;
import java.util.ArrayList;
import java.util.List;

/** Registry only contains display metadata. Browser data is never copied between profiles. */
final class BrowserProfileManager {
    private final Context context;
    private final SharedPreferences registry;
    private final List<BrowserProfile> profiles = new ArrayList<>();
    private String activeId;
    private boolean healthy = true;

    BrowserProfileManager(Context context) {
        this.context = context.getApplicationContext();
        registry = this.context.getSharedPreferences("tv_browser_profile_registry", Context.MODE_PRIVATE);
        activeId = BrowserProfile.DEFAULT;
        try {
            JSONArray array = new JSONArray(registry.getString("profiles", "[]"));
            for (int i = 0; i < array.length(); i++) {
                JSONObject item = array.getJSONObject(i);
                BrowserProfile profile = new BrowserProfile(item.getString("id"),
                        item.getString("name"), item.getInt("color"));
                if (find(profile.id) != null || profiles.size() >= BrowserProfile.MAX_PROFILES)
                    throw new IllegalArgumentException("Invalid profile registry");
                profiles.add(profile);
            }
            activeId = registry.getString("active", BrowserProfile.DEFAULT);
        } catch (JSONException | IllegalArgumentException | ClassCastException malformed) {
            // Do not erase or overwrite malformed persisted entries.
            healthy = false;
        }
        if (find(BrowserProfile.DEFAULT) == null)
            profiles.add(0, new BrowserProfile(BrowserProfile.DEFAULT, "Default", 0));
        if (find(activeId) == null) {
            activeId = BrowserProfile.DEFAULT;
            healthy = false;
        }
    }

    List<BrowserProfile> list() { return new ArrayList<>(profiles); }
    BrowserProfile active() { return find(activeId); }
    boolean healthy() { return healthy; }
    BrowserProfile find(String id) {
        for (BrowserProfile profile : profiles) if (profile.id.equals(id)) return profile;
        return null;
    }
    SharedPreferences preferences(String id) {
        return context.getSharedPreferences(BrowserProfile.preferencesName(id), Context.MODE_PRIVATE);
    }

    BrowserProfile create(String name, int color) {
        if (!healthy || profiles.size() >= BrowserProfile.MAX_PROFILES)
            throw new IllegalStateException("Profile limit reached or registry unavailable");
        BrowserProfile profile = BrowserProfile.create(name, color);
        List<BrowserProfile> next = list();
        next.add(profile);
        save(next, activeId);
        return profile;
    }

    void edit(String id, String name, int color) {
        if (!healthy || find(id) == null) throw new IllegalStateException("Profile unavailable");
        List<BrowserProfile> next = list();
        for (int i = 0; i < next.size(); i++)
            if (next.get(i).id.equals(id)) next.set(i, new BrowserProfile(id, name, color));
        save(next, activeId);
    }

    void select(String id) {
        if (!healthy || find(id) == null) throw new IllegalStateException("Profile unavailable");
        save(list(), id);
    }

    /** Never remove active/default metadata or application data until provider deletion succeeds. */
    boolean delete(String id) {
        BrowserProfile target = find(id);
        if (!healthy || target == null || target.isDefault() || activeId.equals(id)) return false;
        if (!WebProfileApi.delete(id)) return false;
        if (!preferences(id).edit().clear().commit()) return false;
        List<BrowserProfile> next = list();
        next.remove(target);
        save(next, activeId);
        return true;
    }

    private void save(List<BrowserProfile> next, String active) {
        JSONArray array = new JSONArray();
        try {
            for (BrowserProfile profile : next) {
                JSONObject item = new JSONObject();
                item.put("id", profile.id);
                item.put("name", profile.name);
                item.put("color", profile.colorIndex);
                array.put(item);
            }
        } catch (JSONException impossible) {
            throw new IllegalStateException("Unable to encode profiles", impossible);
        }
        if (!registry.edit().putString("profiles", array.toString()).putString("active", active).commit())
            throw new IllegalStateException("Unable to save profiles");
        profiles.clear();
        profiles.addAll(next);
        activeId = active;
    }
}