package top.yansaki.shed.cardm3;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Lossless data model for `stCardDraft` (shared 1:1 with web card editor).
 * Preserves unknown draft keys (tab, tabsCollapsed, homeClosed, mvuOwn, sbOwn, sbFree, raw, rawTh),
 * all 45 lorebook entry fields, and all 13 regex script fields.
 */
public final class CardModel {

    public static final String DRAFT_KEY = "stCardDraft";
    public static final int RAW_KEEP_MAX = 200 * 1024;
    public static final int TH_RAW_KEEP_MAX = 100 * 1024;

    private static final String[] ST_CARD_KEYS = new String[] {
        "spec", "spec_version", "data", "name", "char_name", "description",
        "char_persona", "personality", "scenario", "world_scenario", "first_mes",
        "char_greeting", "mes_example", "example_dialogue", "creator_notes", "system_prompt",
        "post_history_instructions", "alternate_greetings", "character_book", "tags",
        "creator", "character_version", "nickname", "group_only_greetings", "source",
        "creation_date", "modification_date", "extensions", "avatar", "talkativeness"
    };

    private JSONObject envelope;
    private JSONObject card;
    private boolean existedOnDisk;
    private boolean dirty;

    public CardModel() {
        this.envelope = new JSONObject();
        this.card = createBlankCard();
        this.existedOnDisk = false;
        this.dirty = false;
    }

    public static CardModel load(Context ctx) {
        CardModel m = new CardModel();
        String raw = CardStore.get(ctx, DRAFT_KEY);
        if (raw != null && !raw.trim().isEmpty()) {
            try {
                JSONObject saved = new JSONObject(raw);
                m.envelope = saved;
                JSONObject c = saved.optJSONObject("card");
                m.card = normalizeDraftCard(c);
                m.envelope.put("card", m.card);
                m.existedOnDisk = true;
            } catch (Exception ignored) {
                m.envelope = new JSONObject();
                m.card = createBlankCard();
                m.existedOnDisk = false;
            }
        }
        return m;
    }

    public boolean saveIfNeeded(Context ctx, boolean force) {
        if (!force && !dirty && !existedOnDisk) return false;
        return save(ctx);
    }

    public boolean save(Context ctx) {
        try {
            if (!envelope.has("v")) envelope.put("v", 1);
            envelope.put("card", card);

            // Enforce size caps matching web stSaveDraftInner()
            JSONObject toWrite = new JSONObject(envelope.toString());
            JSONObject rawTh = toWrite.optJSONObject("rawTh");
            if (rawTh != null && rawTh.toString().length() > TH_RAW_KEEP_MAX) {
                toWrite.remove("rawTh");
            }
            JSONObject rawObj = toWrite.optJSONObject("raw");
            if (rawObj != null && rawObj.toString().length() > RAW_KEEP_MAX) {
                toWrite.remove("raw");
            }

            CardStore.putNative(ctx, DRAFT_KEY, toWrite.toString());
            existedOnDisk = true;
            dirty = false;
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public void markDirty() {
        this.dirty = true;
    }

    public boolean isDirty() {
        return dirty;
    }

    public JSONObject card() {
        return card;
    }

    public JSONObject envelope() {
        return envelope;
    }

    public String getSrcName() {
        return envelope.optString("srcName", "");
    }

    public void setSrcName(String srcName) {
        try {
            envelope.put("srcName", srcName == null ? "" : srcName);
            dirty = true;
        } catch (JSONException ignored) { }
    }

    public String getStr(String key) {
        return card.optString(key, "");
    }

    public void setStr(String key, String value) {
        try {
            String safe = value == null ? "" : value;
            if (safe.equals(card.optString(key, ""))) return;
            card.put(key, safe);
            dirty = true;
        } catch (JSONException ignored) { }
    }

    public int getInt(String key, int def) {
        return card.optInt(key, def);
    }

    public void setInt(String key, int value) {
        try {
            if (card.has(key) && card.optInt(key, value + 1) == value) return;
            card.put(key, value);
            dirty = true;
        } catch (JSONException ignored) { }
    }

    public JSONArray getArray(String key) {
        JSONArray a = card.optJSONArray(key);
        if (a == null) {
            a = new JSONArray();
            try { card.put(key, a); } catch (JSONException ignored) { }
        }
        return a;
    }

    public List<String> getStringList(String key) {
        JSONArray a = getArray(key);
        List<String> out = new ArrayList<String>();
        for (int i = 0; i < a.length(); i++) {
            out.add(a.optString(i, ""));
        }
        return out;
    }

    public void setStringList(String key, List<String> list) {
        JSONArray a = new JSONArray();
        if (list != null) {
            for (int i = 0; i < list.size(); i++) {
                String s = list.get(i);
                if (s != null) a.put(s);
            }
        }
        try {
            card.put(key, a);
            dirty = true;
        } catch (JSONException ignored) { }
    }

    public void resetToNewCard(Context ctx) {
        this.card = createBlankCard();
        try {
            envelope.put("card", card);
            envelope.put("srcName", "");
            envelope.put("mvuOwn", false);
            envelope.put("sbOwn", false);
            envelope.remove("raw");
            envelope.remove("rawTh");
        } catch (JSONException ignored) { }
        CardStore.saveAvatar(ctx, null, "", "");
        this.dirty = true;
        save(ctx);
    }

    // ---- Blank factories matching web js/241 & js/218 & js/220 ----

    public static JSONObject createBlankCard() {
        long now = System.currentTimeMillis() / 1000L;
        JSONObject c = new JSONObject();
        try {
            c.put("spec", "v2");
            c.put("name", "");
            c.put("nickname", "");
            c.put("description", "");
            c.put("personality", "");
            c.put("scenario", "");
            c.put("mesExample", "");
            c.put("systemPrompt", "");
            c.put("postHistoryInstructions", "");
            c.put("depthPrompt", "");
            c.put("depthPromptDepth", 4);
            c.put("depthPromptRole", 0);
            c.put("creator", "");
            c.put("characterVersion", "");
            c.put("creatorNotes", "");
            c.put("tags", new JSONArray());
            c.put("source", new JSONArray());
            c.put("creationDate", now);
            c.put("modificationDate", now);
            c.put("firstMes", "");
            c.put("alternateGreetings", new JSONArray());
            c.put("groupOnlyGreetings", new JSONArray());
            c.put("bookName", "");
            c.put("bookDescription", "");
            c.put("bookEntries", new JSONArray());
            c.put("regex", new JSONArray());
            c.put("thScripts", new JSONArray());
        } catch (JSONException ignored) { }
        return c;
    }

    public static JSONObject normalizeDraftCard(JSONObject src) {
        JSONObject c = createBlankCard();
        if (src == null) return c;
        // Start by copying ALL keys from src so untouched structures (mvu, statusBar, thScripts) survive intact
        Iterator<String> it = src.keys();
        while (it.hasNext()) {
            String k = it.next();
            try {
                c.put(k, src.get(k));
            } catch (JSONException ignored) { }
        }
        String spec = c.optString("spec", "v2");
        if (!"v1".equals(spec) && !"v2".equals(spec) && !"v3".equals(spec)) {
            try { c.put("spec", "v2"); } catch (JSONException ignored) { }
        }
        String[] strKeys = new String[] {
            "name", "nickname", "description", "personality", "scenario", "mesExample",
            "systemPrompt", "postHistoryInstructions", "depthPrompt", "creator",
            "characterVersion", "creatorNotes", "firstMes", "bookName", "bookDescription"
        };
        for (int i = 0; i < strKeys.length; i++) {
            try {
                c.put(strKeys[i], src.isNull(strKeys[i]) ? "" : src.optString(strKeys[i], ""));
            } catch (JSONException ignored) { }
        }
        String[] arrKeys = new String[] {
            "tags", "source", "alternateGreetings", "groupOnlyGreetings",
            "bookEntries", "regex", "thScripts"
        };
        for (int i = 0; i < arrKeys.length; i++) {
            if (c.optJSONArray(arrKeys[i]) == null) {
                try { c.put(arrKeys[i], new JSONArray()); } catch (JSONException ignored) { }
            }
        }
        return c;
    }

    /**
     * Full 45-field lore entry matching normalizeLoreEntry({}, 0) in src/js/218.
     */
    public static JSONObject newBlankLoreEntry() {
        JSONObject e = new JSONObject();
        try {
            e.put("id", UUID.randomUUID().toString());
            e.put("srcIndex", 0);
            e.put("comment", "");
            e.put("content", "");
            e.put("keys", new JSONArray());
            e.put("secondaryKeys", new JSONArray());
            e.put("selective", true);
            e.put("selectiveLogic", 0);
            e.put("constant", false);
            e.put("enabled", true);
            e.put("useRegex", false);
            e.put("position", 0);
            e.put("depth", 4);
            e.put("role", 0);
            e.put("order", 100);
            e.put("probability", 100);
            e.put("useProbability", true);
            e.put("caseSensitive", JSONObject.NULL);
            e.put("matchWholeWords", JSONObject.NULL);
            e.put("useGroupScoring", JSONObject.NULL);
            e.put("excludeRecursion", false);
            e.put("preventRecursion", false);
            e.put("delayUntilRecursion", 0);
            e.put("scanDepth", JSONObject.NULL);
            e.put("group", "");
            e.put("groupWeight", 100);
            e.put("groupOverride", false);
            e.put("triggers", new JSONArray());
            JSONObject cf = new JSONObject();
            cf.put("isExclude", false);
            cf.put("names", new JSONArray());
            cf.put("tags", new JSONArray());
            e.put("characterFilter", cf);
            e.put("sticky", JSONObject.NULL);
            e.put("cooldown", JSONObject.NULL);
            e.put("delay", JSONObject.NULL);
            e.put("outletName", "");
            e.put("matchPersonaDescription", false);
            e.put("matchCharacterDescription", false);
            e.put("matchCharacterPersonality", false);
            e.put("matchCharacterDepthPrompt", false);
            e.put("matchScenario", false);
            e.put("matchCreatorNotes", false);
            e.put("decorators", new JSONArray());
            e.put("hash", 0);
        } catch (JSONException ignored) { }
        return e;
    }

    /**
     * Full 13-field regex script matching stBlankRegex() in src/js/220.
     */
    public static JSONObject newBlankRegex() {
        JSONObject r = new JSONObject();
        try {
            r.put("id", UUID.randomUUID().toString());
            r.put("scriptName", "");
            r.put("findRegex", "");
            r.put("replaceString", "");
            r.put("trimStrings", new JSONArray());
            JSONArray pl = new JSONArray();
            pl.put(1);
            pl.put(2);
            r.put("placement", pl);
            r.put("disabled", false);
            r.put("markdownOnly", false);
            r.put("promptOnly", false);
            r.put("runOnEdit", false);
            r.put("substituteRegex", 0);
            r.put("minDepth", JSONObject.NULL);
            r.put("maxDepth", JSONObject.NULL);
        } catch (JSONException ignored) { }
        return r;
    }

    // ---- Export: Draft -> SillyTavern V1/V2/V3 JSON (matches src/js/242) ----

    public JSONObject buildExportJson() throws JSONException {
        String spec = card.optString("spec", "v2");
        if (!"v1".equals(spec) && !"v2".equals(spec) && !"v3".equals(spec)) spec = "v2";
        String name = card.optString("name", "");
        if (name.trim().isEmpty()) name = "未命名角色";

        if ("v1".equals(spec)) {
            JSONObject v1 = new JSONObject();
            v1.put("name", name);
            v1.put("description", card.optString("description", ""));
            v1.put("personality", card.optString("personality", ""));
            v1.put("scenario", card.optString("scenario", ""));
            v1.put("first_mes", card.optString("firstMes", ""));
            v1.put("mes_example", card.optString("mesExample", ""));
            v1.put("creatorcomment", card.optString("creatorNotes", ""));
            v1.put("avatar", "none");
            v1.put("chat", "");
            v1.put("talkativeness", "0.5");
            v1.put("fav", false);
            v1.put("tags", copyJsonArray(getArray("tags")));
            return v1;
        }

        JSONObject ext = buildExtraExtensions();
        String dp = card.optString("depthPrompt", "");
        if (!dp.isEmpty()) {
            JSONObject dpObj = new JSONObject();
            dpObj.put("prompt", dp);
            dpObj.put("depth", card.optInt("depthPromptDepth", 4));
            dpObj.put("role", card.optInt("depthPromptRole", 0));
            ext.put("depth_prompt", dpObj);
        } else {
            ext.remove("depth_prompt");
        }

        JSONArray regexArr = getArray("regex");
        if (regexArr.length() > 0) {
            JSONArray outRx = new JSONArray();
            for (int i = 0; i < regexArr.length(); i++) {
                JSONObject r = regexArr.optJSONObject(i);
                if (r != null) outRx.put(regexToRaw(r));
            }
            ext.put("regex_scripts", outRx);
        } else {
            ext.remove("regex_scripts");
        }

        JSONArray thScripts = getArray("thScripts");
        JSONObject rawTh = envelope.optJSONObject("rawTh");
        if (thScripts.length() > 0 || (rawTh != null && rawTh.length() > 0)) {
            JSONObject thOut = rawTh != null ? new JSONObject(rawTh.toString()) : new JSONObject();
            if (!thOut.has("scripts") || thScripts.length() > 0) {
                thOut.put("scripts", copyJsonArray(thScripts));
            }
            ext.put("tavern_helper", thOut);
        } else {
            ext.remove("tavern_helper");
        }

        JSONObject data = new JSONObject();
        data.put("name", name);
        data.put("description", card.optString("description", ""));
        data.put("personality", card.optString("personality", ""));
        data.put("scenario", card.optString("scenario", ""));
        data.put("first_mes", card.optString("firstMes", ""));
        data.put("mes_example", card.optString("mesExample", ""));
        data.put("creator_notes", card.optString("creatorNotes", ""));
        data.put("system_prompt", card.optString("systemPrompt", ""));
        data.put("post_history_instructions", card.optString("postHistoryInstructions", ""));
        data.put("alternate_greetings", copyJsonArray(getArray("alternateGreetings")));
        data.put("tags", copyJsonArray(getArray("tags")));
        data.put("creator", card.optString("creator", ""));
        data.put("character_version", card.optString("characterVersion", ""));
        data.put("extensions", ext);

        JSONArray entries = getArray("bookEntries");
        if (entries.length() > 0) {
            data.put("character_book", buildBookJson(name, entries));
        }

        if ("v3".equals(spec)) {
            data.put("nickname", card.optString("nickname", ""));
            data.put("group_only_greetings", copyJsonArray(getArray("groupOnlyGreetings")));
            data.put("creation_date", card.optLong("creationDate", 0L));
            data.put("modification_date", System.currentTimeMillis() / 1000L);
            JSONArray srcArr = getArray("source");
            if (srcArr.length() > 0) data.put("source", copyJsonArray(srcArr));
            JSONObject raw = envelope.optJSONObject("raw");
            JSONObject rawData = (raw != null && raw.has("spec")) ? raw.optJSONObject("data") : null;
            if (rawData != null) {
                JSONObject cnm = rawData.optJSONObject("creator_notes_multilingual");
                if (cnm != null) data.put("creator_notes_multilingual", new JSONObject(cnm.toString()));
                JSONArray assets = rawData.optJSONArray("assets");
                if (assets != null) data.put("assets", new JSONArray(assets.toString()));
            }
        }

        JSONObject root = new JSONObject();
        root.put("spec", "chara_card_" + spec);
        root.put("spec_version", "v3".equals(spec) ? "3.0" : "2.0");
        root.put("data", data);
        return root;
    }

    private JSONObject buildExtraExtensions() throws JSONException {
        JSONObject out = new JSONObject();
        JSONObject raw = envelope.optJSONObject("raw");
        if (raw == null) return out;
        JSONObject data = (raw.has("spec") && raw.optJSONObject("data") != null)
                ? raw.optJSONObject("data") : raw;
        JSONObject ext = data != null ? data.optJSONObject("extensions") : null;
        if (ext == null) return out;
        Iterator<String> it = ext.keys();
        while (it.hasNext()) {
            String k = it.next();
            out.put(k, ext.get(k));
        }
        out.remove("depth_prompt");
        out.remove("regex_scripts");
        out.remove("world");
        out.remove("character_book");
        out.remove("tavern_helper");
        out.remove("TavernHelper_scripts");
        out.remove("TavernHelper_characterScriptVariables");
        return out;
    }

    private JSONObject buildBookJson(String cardName, JSONArray entries) throws JSONException {
        JSONObject book = new JSONObject();
        String bName = card.optString("bookName", "");
        if (bName.trim().isEmpty()) {
            bName = cardName.isEmpty() ? "世界书" : (cardName + " 的世界书");
        }
        book.put("name", bName);
        book.put("description", card.optString("bookDescription", ""));
        JSONObject bookExt = new JSONObject();

        JSONObject raw = envelope.optJSONObject("raw");
        JSONObject rawBook = null;
        if (raw != null) {
            JSONObject rd = raw.optJSONObject("data");
            if (rd != null && rd.optJSONObject("character_book") != null) {
                rawBook = rd.optJSONObject("character_book");
            } else if (raw.optJSONObject("character_book") != null) {
                rawBook = raw.optJSONObject("character_book");
            }
        }
        if (rawBook != null) {
            String[] keep = new String[] { "scan_depth", "token_budget", "recursive_scanning" };
            for (int i = 0; i < keep.length; i++) {
                if (rawBook.has(keep[i]) && !rawBook.isNull(keep[i])) {
                    book.put(keep[i], rawBook.get(keep[i]));
                }
            }
            JSONObject rbe = rawBook.optJSONObject("extensions");
            if (rbe != null) {
                bookExt = new JSONObject(rbe.toString());
            }
        }
        book.put("extensions", bookExt);

        JSONArray outEntries = new JSONArray();
        for (int i = 0; i < entries.length(); i++) {
            JSONObject e = entries.optJSONObject(i);
            if (e != null) outEntries.put(entryToBookJson(e));
        }
        book.put("entries", outEntries);
        return book;
    }

    /**
     * Exact port of stEntryToBookJson(): writes BOTH camelCase and snake_case into extensions.
     */
    private static JSONObject entryToBookJson(JSONObject e) throws JSONException {
        JSONObject ext = new JSONObject();
        boolean enabled = e.optBoolean("enabled", true);
        int pos = e.optInt("position", 0);
        int depth = e.optInt("depth", 4);
        int role = e.optInt("role", 0);
        int order = e.optInt("order", 100);
        int prob = e.optInt("probability", 100);
        boolean useProb = e.optBoolean("useProbability", true);
        int selLogic = e.optInt("selectiveLogic", 0);
        boolean useRegex = e.optBoolean("useRegex", false);

        putBoth(ext, "position", pos);
        putBoth(ext, "depth", depth);
        putBoth(ext, "role", role);
        putBoth(ext, "probability", prob);
        putBoth(ext, "useProbability", useProb);
        putBoth(ext, "selectiveLogic", selLogic);
        putBoth(ext, "disable", !enabled);
        putBoth(ext, "caseSensitive", e.has("caseSensitive") ? e.get("caseSensitive") : JSONObject.NULL);
        putBoth(ext, "matchWholeWords", e.has("matchWholeWords") ? e.get("matchWholeWords") : JSONObject.NULL);
        putBoth(ext, "useGroupScoring", e.has("useGroupScoring") ? e.get("useGroupScoring") : JSONObject.NULL);
        putBoth(ext, "excludeRecursion", e.optBoolean("excludeRecursion", false));
        putBoth(ext, "preventRecursion", e.optBoolean("preventRecursion", false));
        putBoth(ext, "delayUntilRecursion", e.optInt("delayUntilRecursion", 0));
        putBoth(ext, "scanDepth", e.has("scanDepth") ? e.get("scanDepth") : JSONObject.NULL);
        putBoth(ext, "group", e.optString("group", ""));
        putBoth(ext, "groupWeight", e.optInt("groupWeight", 100));
        putBoth(ext, "groupOverride", e.optBoolean("groupOverride", false));
        putBoth(ext, "triggers", copyJsonArray(e.optJSONArray("triggers")));
        putBoth(ext, "sticky", e.isNull("sticky") ? 0 : e.optInt("sticky", 0));
        putBoth(ext, "cooldown", e.isNull("cooldown") ? 0 : e.optInt("cooldown", 0));
        putBoth(ext, "delay", e.isNull("delay") ? 0 : e.optInt("delay", 0));
        putBoth(ext, "outletName", e.optString("outletName", ""));
        putBoth(ext, "matchPersonaDescription", e.optBoolean("matchPersonaDescription", false));
        putBoth(ext, "matchCharacterDescription", e.optBoolean("matchCharacterDescription", false));
        putBoth(ext, "matchCharacterPersonality", e.optBoolean("matchCharacterPersonality", false));
        putBoth(ext, "matchCharacterDepthPrompt", e.optBoolean("matchCharacterDepthPrompt", false));
        putBoth(ext, "matchScenario", e.optBoolean("matchScenario", false));
        putBoth(ext, "matchCreatorNotes", e.optBoolean("matchCreatorNotes", false));
        putBoth(ext, "useRegex", useRegex);

        JSONObject cfSrc = e.optJSONObject("characterFilter");
        JSONObject cf = new JSONObject();
        cf.put("isExclude", cfSrc != null && cfSrc.optBoolean("isExclude", false));
        cf.put("names", copyJsonArray(cfSrc != null ? cfSrc.optJSONArray("names") : null));
        cf.put("tags", copyJsonArray(cfSrc != null ? cfSrc.optJSONArray("tags") : null));
        ext.put("characterFilter", cf);
        ext.put("character_filter", new JSONObject(cf.toString()));
        ext.put("vectorized", false);
        ext.put("addMemo", true);

        // Re-prepend decorators if present
        String content = e.optString("content", "");
        JSONArray dec = e.optJSONArray("decorators");
        if (dec != null && dec.length() > 0) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < dec.length(); i++) {
                sb.append(dec.optString(i, "")).append('\n');
            }
            sb.append(content);
            content = sb.toString();
        }

        JSONObject out = new JSONObject();
        out.put("keys", copyJsonArray(e.optJSONArray("keys")));
        out.put("content", content);
        out.put("extensions", ext);
        out.put("enabled", enabled);
        out.put("insertion_order", order);
        out.put("case_sensitive", e.has("caseSensitive") ? e.get("caseSensitive") : JSONObject.NULL);
        out.put("name", e.optString("comment", ""));
        out.put("priority", order);
        out.put("id", e.optString("id", UUID.randomUUID().toString()));
        out.put("comment", e.optString("comment", ""));
        out.put("selective", e.optBoolean("selective", true));
        out.put("secondary_keys", copyJsonArray(e.optJSONArray("secondaryKeys")));
        out.put("constant", e.optBoolean("constant", false));
        out.put("position", pos == 0 ? "before_char" : "after_char");
        out.put("use_regex", useRegex);
        return out;
    }

    private static void putBoth(JSONObject ext, String camel, Object val) throws JSONException {
        ext.put(camel, val == null ? JSONObject.NULL : val);
        String snake = toSnake(camel);
        if (!snake.equals(camel)) {
            ext.put(snake, val == null ? JSONObject.NULL : val);
        }
    }

    private static String toSnake(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch >= 'A' && ch <= 'Z') {
                sb.append('_').append((char) (ch + 32));
            } else {
                sb.append(ch);
            }
        }
        return sb.toString();
    }

    private static JSONObject regexToRaw(JSONObject r) throws JSONException {
        JSONObject out = new JSONObject();
        out.put("id", r.optString("id", UUID.randomUUID().toString()));
        out.put("scriptName", r.optString("scriptName", ""));
        out.put("findRegex", r.optString("findRegex", ""));
        out.put("replaceString", r.optString("replaceString", ""));
        out.put("trimStrings", copyJsonArray(r.optJSONArray("trimStrings")));
        out.put("placement", copyJsonArray(r.optJSONArray("placement")));
        out.put("disabled", r.optBoolean("disabled", false));
        out.put("markdownOnly", r.optBoolean("markdownOnly", false));
        out.put("promptOnly", r.optBoolean("promptOnly", false));
        out.put("runOnEdit", r.optBoolean("runOnEdit", false));
        out.put("substituteRegex", r.optInt("substituteRegex", 0));
        out.put("minDepth", r.has("minDepth") ? r.get("minDepth") : JSONObject.NULL);
        out.put("maxDepth", r.has("maxDepth") ? r.get("maxDepth") : JSONObject.NULL);
        return out;
    }

    // ---- Import: SillyTavern V1/V2/V3 JSON -> Draft ----

    public static boolean looksLikeCard(JSONObject raw) {
        if (raw == null) return false;
        if (hasAnyCardKey(raw)) return true;
        JSONObject data = raw.optJSONObject("data");
        return data != null && hasAnyCardKey(data);
    }

    private static boolean hasAnyCardKey(JSONObject o) {
        for (int i = 0; i < ST_CARD_KEYS.length; i++) {
            if (o.has(ST_CARD_KEYS[i])) return true;
        }
        return false;
    }

    public void importFromStJson(JSONObject raw, String srcName) throws Exception {
        if (!looksLikeCard(raw)) {
            throw new IllegalArgumentException("JSON 中没有任何角色卡字段（name / description / first_mes …）");
        }
        JSONObject data = raw.optJSONObject("data");
        boolean isWrapped = data != null && (raw.has("spec") || data.has("name")
                || data.has("description") || data.has("first_mes"));
        JSONObject src = isWrapped ? data : raw;

        String spec = "v2";
        String rawSpec = raw.optString("spec", "").toLowerCase(Locale.ROOT);
        if (rawSpec.contains("v3")) spec = "v3";
        else if (rawSpec.contains("v2")) spec = "v2";
        else if (!isWrapped) spec = "v1";

        JSONObject c = createBlankCard();
        c.put("spec", spec);
        String name = firstNonEmpty(src, "name", "char_name");
        if ("未命名角色".equals(name)) name = "";
        c.put("name", name);
        c.put("nickname", src.optString("nickname", ""));
        c.put("description", firstNonEmpty(src, "description", "char_persona"));
        c.put("personality", src.optString("personality", ""));
        c.put("scenario", firstNonEmpty(src, "scenario", "world_scenario"));
        c.put("firstMes", firstNonEmpty(src, "first_mes", "char_greeting"));
        c.put("mesExample", firstNonEmpty(src, "mes_example", "example_dialogue"));
        c.put("creatorNotes", firstNonEmpty(src, "creator_notes", "creatorcomment"));
        c.put("systemPrompt", src.optString("system_prompt", ""));
        c.put("postHistoryInstructions", src.optString("post_history_instructions", ""));
        c.put("creator", src.optString("creator", ""));
        c.put("characterVersion", src.optString("character_version", ""));
        c.put("tags", copyStringArray(src.optJSONArray("tags")));
        c.put("source", copyStringArray(src.optJSONArray("source")));
        c.put("alternateGreetings", copyStringArray(src.optJSONArray("alternate_greetings")));
        c.put("groupOnlyGreetings", copyStringArray(src.optJSONArray("group_only_greetings")));
        c.put("creationDate", Math.max(0L, src.optLong("creation_date", 0L)));
        c.put("modificationDate", Math.max(0L, src.optLong("modification_date", 0L)));

        JSONObject ext = src.optJSONObject("extensions");
        JSONObject thRaw = null;
        if (ext != null) {
            JSONObject dp = ext.optJSONObject("depth_prompt");
            if (dp != null) {
                c.put("depthPrompt", dp.optString("prompt", ""));
                c.put("depthPromptDepth", Math.max(0, Math.min(999, dp.optInt("depth", 4))));
                int role = dp.optInt("role", 0);
                c.put("depthPromptRole", (role >= 0 && role <= 2) ? role : 0);
            }
            JSONArray rx = ext.optJSONArray("regex_scripts");
            if (rx != null) {
                JSONArray outRx = new JSONArray();
                for (int i = 0; i < rx.length(); i++) {
                    JSONObject item = rx.optJSONObject(i);
                    if (item != null) outRx.put(regexFromRaw(item));
                }
                c.put("regex", outRx);
            }
            thRaw = ext.optJSONObject("tavern_helper");
            if (thRaw != null && thRaw.optJSONArray("scripts") != null) {
                c.put("thScripts", copyJsonArray(thRaw.optJSONArray("scripts")));
            }
        }

        // Character book
        JSONObject book = src.optJSONObject("character_book");
        if (book == null) book = raw.optJSONObject("character_book");
        if (book != null) {
            c.put("bookName", book.optString("name", ""));
            c.put("bookDescription", book.optString("description", ""));
            JSONArray rawEntries = extractBookEntriesArray(book);
            if (rawEntries != null) {
                JSONArray normEntries = new JSONArray();
                Set<String> seenIds = new HashSet<String>();
                for (int i = 0; i < rawEntries.length(); i++) {
                    JSONObject re = rawEntries.optJSONObject(i);
                    if (re == null) continue;
                    JSONObject ne = normalizeLoreEntryFromRaw(re, i);
                    String id = ne.optString("id", "e" + i);
                    if (seenIds.contains(id)) {
                        id = id + "#" + i;
                        ne.put("id", id);
                    }
                    seenIds.add(id);
                    normEntries.put(ne);
                }
                c.put("bookEntries", normEntries);
            }
        }

        this.card = c;
        envelope.put("card", c);
        envelope.put("raw", raw);
        if (thRaw != null) {
            envelope.put("rawTh", new JSONObject(thRaw.toString()));
        } else {
            envelope.remove("rawTh");
        }
        envelope.put("srcName", srcName == null ? "" : srcName);
        envelope.put("mvuOwn", false);
        envelope.put("sbOwn", false);
        this.dirty = true;
    }

    public boolean loadFromTavern(Context ctx) throws Exception {
        String cfgStr = CardStore.get(ctx, "aiChatConfig");
        if (cfgStr == null || cfgStr.trim().isEmpty()) return false;
        JSONObject cfg = new JSONObject(cfgStr);
        JSONObject tc = cfg.optJSONObject("tavernCard");
        if (tc == null) return false;
        String spec = tc.optString("spec", "v2");
        if (!"v1".equals(spec) && !"v2".equals(spec) && !"v3".equals(spec)) spec = "v2";

        JSONObject data = new JSONObject();
        data.put("name", tc.optString("name", ""));
        data.put("description", tc.optString("description", ""));
        data.put("personality", tc.optString("personality", ""));
        data.put("scenario", tc.optString("scenario", ""));
        data.put("first_mes", tc.optString("firstMes", ""));
        data.put("mes_example", tc.optString("mesExample", ""));
        data.put("creator_notes", tc.optString("creatorNotes", ""));
        data.put("system_prompt", tc.optString("systemPrompt", ""));
        data.put("post_history_instructions", tc.optString("postHistoryInstructions", ""));
        data.put("alternate_greetings", copyStringArray(tc.optJSONArray("alternateGreetings")));
        data.put("tags", copyStringArray(tc.optJSONArray("tags")));
        data.put("creator", tc.optString("creator", ""));
        data.put("character_version", tc.optString("characterVersion", ""));
        data.put("nickname", tc.optString("nickname", ""));
        data.put("extensions", new JSONObject());

        JSONObject tl = cfg.optJSONObject("tavernLore");
        if (tl != null && tl.optJSONArray("entries") != null) {
            JSONObject book = new JSONObject();
            book.put("name", tl.optString("name", "世界书"));
            book.put("description", tl.optString("description", ""));
            JSONArray outE = new JSONArray();
            JSONArray srcE = tl.optJSONArray("entries");
            for (int i = 0; i < srcE.length(); i++) {
                JSONObject e = srcE.optJSONObject(i);
                if (e != null) outE.put(entryToBookJson(e));
            }
            book.put("entries", outE);
            data.put("character_book", book);
        }

        JSONObject raw = new JSONObject();
        raw.put("spec", "chara_card_" + spec);
        raw.put("spec_version", "v3".equals(spec) ? "3.0" : "2.0");
        raw.put("data", data);

        importFromStJson(raw, "酒馆模式当前卡");
        CardStore.saveAvatar(ctx, null, "", "");
        save(ctx);
        return true;
    }

    private static JSONArray extractBookEntriesArray(JSONObject book) {
        JSONArray a = book.optJSONArray("entries");
        if (a != null) return a;
        JSONObject obj = book.optJSONObject("entries");
        if (obj != null) {
            JSONArray out = new JSONArray();
            Iterator<String> it = obj.keys();
            while (it.hasNext()) {
                JSONObject item = obj.optJSONObject(it.next());
                if (item != null) out.put(item);
            }
            return out;
        }
        return null;
    }

    private static JSONObject normalizeLoreEntryFromRaw(JSONObject re, int idx) throws JSONException {
        JSONObject e = newBlankLoreEntry();
        JSONObject ext = re.optJSONObject("extensions");
        if (ext == null) ext = new JSONObject();

        String id = !re.isNull("uid") ? re.optString("uid", "")
                : (!re.isNull("id") ? re.optString("id", "") : ("e" + idx));
        if (id.isEmpty()) id = UUID.randomUUID().toString();
        e.put("id", id);
        e.put("srcIndex", idx);
        e.put("comment", firstNonEmpty(re, "comment", "name"));
        e.put("content", re.optString("content", ""));

        JSONArray keys = re.optJSONArray("key");
        if (keys == null) keys = re.optJSONArray("keys");
        e.put("keys", filterNonBlankStrings(keys));

        JSONArray secKeys = re.optJSONArray("keysecondary");
        if (secKeys == null) secKeys = re.optJSONArray("secondary_keys");
        e.put("secondaryKeys", filterNonBlankStrings(secKeys));

        e.put("selective", pickBool(re, ext, "selective", true));
        e.put("selectiveLogic", pickInt(re, ext, "selectiveLogic", 0));
        e.put("constant", pickBool(re, ext, "constant", false));

        boolean disabled = pickBool(re, ext, "disable", false);
        boolean enabledFlag = !re.has("enabled") || re.optBoolean("enabled", true);
        e.put("enabled", !disabled && enabledFlag);
        e.put("useRegex", pickBool(re, ext, "useRegex", false));

        int pos = pickInt(re, ext, "position", -1);
        if (pos < 0 || pos > 7) {
            String pStr = re.optString("position", "").toLowerCase(Locale.ROOT);
            pos = ("after_char".equals(pStr) || "after".equals(pStr)) ? 1 : 0;
        }
        e.put("position", pos);
        e.put("depth", Math.max(0, Math.min(999, pickInt(re, ext, "depth", 4))));
        int role = pickInt(re, ext, "role", 0);
        e.put("role", (role >= 0 && role <= 2) ? role : 0);
        int order = pickInt(re, ext, "order", pickInt(re, ext, "insertion_order", 100));
        e.put("order", order);
        e.put("probability", Math.max(0, Math.min(100, pickInt(re, ext, "probability", 100))));
        e.put("useProbability", pickBool(re, ext, "useProbability", true));
        e.put("caseSensitive", pickNullableBool(re, ext, "caseSensitive"));
        e.put("matchWholeWords", pickNullableBool(re, ext, "matchWholeWords"));
        e.put("useGroupScoring", pickNullableBool(re, ext, "useGroupScoring"));
        e.put("excludeRecursion", pickBool(re, ext, "excludeRecursion", false));
        e.put("preventRecursion", pickBool(re, ext, "preventRecursion", false));
        e.put("delayUntilRecursion", pickInt(re, ext, "delayUntilRecursion", 0));
        e.put("scanDepth", pickNullableInt(re, ext, "scanDepth"));
        e.put("group", pickStr(re, ext, "group", ""));
        e.put("groupWeight", pickInt(re, ext, "groupWeight", 100));
        e.put("groupOverride", pickBool(re, ext, "groupOverride", false));
        e.put("sticky", pickNullableInt(re, ext, "sticky"));
        e.put("cooldown", pickNullableInt(re, ext, "cooldown"));
        e.put("delay", pickNullableInt(re, ext, "delay"));
        e.put("outletName", pickStr(re, ext, "outletName", ""));
        e.put("matchPersonaDescription", pickBool(re, ext, "matchPersonaDescription", false));
        e.put("matchCharacterDescription", pickBool(re, ext, "matchCharacterDescription", false));
        e.put("matchCharacterPersonality", pickBool(re, ext, "matchCharacterPersonality", false));
        e.put("matchCharacterDepthPrompt", pickBool(re, ext, "matchCharacterDepthPrompt", false));
        e.put("matchScenario", pickBool(re, ext, "matchScenario", false));
        e.put("matchCreatorNotes", pickBool(re, ext, "matchCreatorNotes", false));

        JSONObject cf = ext.optJSONObject("characterFilter");
        if (cf == null) cf = ext.optJSONObject("character_filter");
        if (cf != null) e.put("characterFilter", new JSONObject(cf.toString()));

        JSONArray triggers = ext.optJSONArray("triggers");
        if (triggers != null) e.put("triggers", copyStringArray(triggers));

        return e;
    }

    private static JSONObject regexFromRaw(JSONObject x) throws JSONException {
        JSONObject r = newBlankRegex();
        String id = x.optString("id", "");
        if (!id.isEmpty()) r.put("id", id);
        r.put("scriptName", firstNonEmpty(x, "scriptName", "script_name"));
        r.put("findRegex", firstNonEmpty(x, "findRegex", "find_regex"));
        r.put("replaceString", firstNonEmpty(x, "replaceString", "replace_string"));
        JSONArray trim = x.optJSONArray("trimStrings");
        if (trim == null) trim = x.optJSONArray("trim_strings");
        r.put("trimStrings", copyStringArray(trim));

        JSONArray plIn = x.optJSONArray("placement");
        JSONArray plOut = new JSONArray();
        if (plIn != null) {
            for (int i = 0; i < plIn.length(); i++) {
                int v = plIn.optInt(i, -1);
                if (v >= 1 && v <= 5) plOut.put(v);
            }
        }
        r.put("placement", plOut);
        r.put("disabled", x.optBoolean("disabled", false));
        r.put("markdownOnly", x.optBoolean("markdownOnly", false) || x.optBoolean("markdown_only", false));
        r.put("promptOnly", x.optBoolean("promptOnly", false) || x.optBoolean("prompt_only", false));
        boolean roe = (!x.has("runOnEdit") || x.optBoolean("runOnEdit", true))
                && (!x.has("run_on_edit") || x.optBoolean("run_on_edit", true));
        r.put("runOnEdit", roe);
        r.put("substituteRegex", x.has("substituteRegex") ? x.optInt("substituteRegex", 0)
                : x.optInt("substitute_regex", 0));
        r.put("minDepth", pickNullableInt(x, new JSONObject(), "minDepth"));
        r.put("maxDepth", pickNullableInt(x, new JSONObject(), "maxDepth"));
        return r;
    }

    private static String firstNonEmpty(JSONObject o, String k1, String k2) {
        String s = o.optString(k1, "");
        if (!s.isEmpty()) return s;
        return o.optString(k2, "");
    }

    private static Object pickCand(JSONObject a, JSONObject b, String camel) {
        String snake = toSnake(camel);
        if (a.has(camel) && !a.isNull(camel)) return a.opt(camel);
        if (a.has(snake) && !a.isNull(snake)) return a.opt(snake);
        if (b.has(camel) && !b.isNull(camel)) return b.opt(camel);
        if (b.has(snake) && !b.isNull(snake)) return b.opt(snake);
        return null;
    }

    private static boolean pickBool(JSONObject a, JSONObject b, String camel, boolean def) {
        Object v = pickCand(a, b, camel);
        if (v == null) return def;
        if (v instanceof Boolean) return ((Boolean) v).booleanValue();
        return "true".equalsIgnoreCase(String.valueOf(v));
    }

    private static Object pickNullableBool(JSONObject a, JSONObject b, String camel) {
        Object v = pickCand(a, b, camel);
        if (v == null) return JSONObject.NULL;
        if (v instanceof Boolean) return v;
        return "true".equalsIgnoreCase(String.valueOf(v));
    }

    private static int pickInt(JSONObject a, JSONObject b, String camel, int def) {
        Object v = pickCand(a, b, camel);
        if (v == null || v instanceof Boolean) return def;
        if (v instanceof Number) return ((Number) v).intValue();
        try {
            return Integer.parseInt(String.valueOf(v).trim());
        } catch (Exception e) {
            return def;
        }
    }

    private static Object pickNullableInt(JSONObject a, JSONObject b, String camel) {
        Object v = pickCand(a, b, camel);
        if (v == null || v instanceof Boolean) return JSONObject.NULL;
        if (v instanceof Number) return ((Number) v).intValue();
        try {
            String s = String.valueOf(v).trim();
            if (s.isEmpty()) return JSONObject.NULL;
            return Integer.parseInt(s);
        } catch (Exception e) {
            return JSONObject.NULL;
        }
    }

    private static String pickStr(JSONObject a, JSONObject b, String camel, String def) {
        Object v = pickCand(a, b, camel);
        return v == null ? def : String.valueOf(v);
    }

    private static JSONArray copyJsonArray(JSONArray src) {
        if (src == null) return new JSONArray();
        try {
            return new JSONArray(src.toString());
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    private static JSONArray copyStringArray(JSONArray src) {
        JSONArray out = new JSONArray();
        if (src == null) return out;
        for (int i = 0; i < src.length(); i++) {
            out.put(src.optString(i, ""));
        }
        return out;
    }

    private static JSONArray filterNonBlankStrings(JSONArray src) {
        JSONArray out = new JSONArray();
        if (src == null) return out;
        for (int i = 0; i < src.length(); i++) {
            String s = src.optString(i, "");
            if (!s.trim().isEmpty()) out.put(s);
        }
        return out;
    }

    public static String joinCsv(JSONArray arr) {
        if (arr == null || arr.length() == 0) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < arr.length(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(arr.optString(i, ""));
        }
        return sb.toString();
    }

    public static JSONArray splitCsv(String text) {
        JSONArray out = new JSONArray();
        if (text == null || text.trim().isEmpty()) return out;
        String[] parts = text.split("[,，\\n]+");
        for (int i = 0; i < parts.length; i++) {
            String s = parts[i].trim();
            if (!s.isEmpty()) out.put(s);
        }
        return out;
    }

    public static String safeFileName(String raw) {
        String s = raw == null ? "" : raw.trim();
        s = s.replaceAll("[\\\\/:*?\"<>|]+", "_");
        if (s.isEmpty()) s = "yansaki-card";
        if (s.length() > 64) s = s.substring(0, 64);
        return s;
    }
}
