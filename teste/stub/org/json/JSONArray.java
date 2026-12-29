package org.json;

import java.util.ArrayList;
import java.util.List;

public class JSONArray {
    private final List<Object> l = new ArrayList<>();
    public JSONArray put(Object v) { l.add(v); return this; }
    public int length() { return l.size(); }
    public JSONObject getJSONObject(int i) throws JSONException { return (JSONObject) l.get(i); }
}
