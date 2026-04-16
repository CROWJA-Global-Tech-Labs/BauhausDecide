package com.crowja.bauhausdecide;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.List;

public class OptionsStore {

    public static final String PREF = "bauhaus_options_v1";
    private static final String KEY_OPTIONS = "options";

    public static void save(Context ctx, List<String> options) {
        SharedPreferences sp = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        JSONArray arr = new JSONArray();
        for (String s : options) {
            if (s != null && !s.isEmpty()) arr.put(s);
        }
        sp.edit().putString(KEY_OPTIONS, arr.toString()).apply();
    }

    public static List<String> load(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        String json = sp.getString(KEY_OPTIONS, null);
        List<String> out = new ArrayList<>();
        if (!TextUtils.isEmpty(json)) {
            try {
                JSONArray arr = new JSONArray(json);
                for (int i = 0; i < arr.length(); i++) {
                    String s = arr.optString(i, "").trim();
                    if (!s.isEmpty()) out.add(s);
                }
            } catch (JSONException ignored) {}
        }
        if (out.isEmpty()) {
            out.add(ctx.getString(R.string.default_yes));
            out.add(ctx.getString(R.string.default_no));
            out.add(ctx.getString(R.string.default_maybe));
            out.add(ctx.getString(R.string.default_ask_later));
        }
        return out;
    }
}
