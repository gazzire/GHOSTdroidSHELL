package org.json;

import java.util.LinkedHashMap;
import java.util.Map;

public class JSONObject {
    private final Map<String, Object> m = new LinkedHashMap<>();
    public JSONObject put(String k, Object v) throws JSONException { m.put(k, v); return this; }
    public Object get(String k) throws JSONException {
        if (!m.containsKey(k)) throw new JSONException("falta " + k);
        return m.get(k);
    }
    public boolean has(String k) { return m.containsKey(k); }
    public String getString(String k) throws JSONException { return (String) get(k); }
    public String optString(String k) { Object v = m.get(k); return v == null ? "" : v.toString(); }
    public JSONObject getJSONObject(String k) throws JSONException { return (JSONObject) get(k); }
    public JSONObject optJSONObject(String k) { Object v = m.get(k); return v instanceof JSONObject ? (JSONObject) v : null; }
    public JSONArray getJSONArray(String k) throws JSONException { return (JSONArray) get(k); }
    public JSONArray optJSONArray(String k) { Object v = m.get(k); return v instanceof JSONArray ? (JSONArray) v : null; }
}
