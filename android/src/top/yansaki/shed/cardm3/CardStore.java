package top.yansaki.shed.cardm3;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.Map;

/**
 * Bidirectional storage bridge between WebView localStorage and native CardEditorActivity.
 *
 * Uses TWO separate SharedPreferences files:
 *  - ys_cardm3_mirror: mirrored snapshot from WebView (replaced on syncAll)
 *  - ys_cardm3_pending: mutations made natively, drained back to WebView without getting wiped by syncAll
 *
 * Also caches avatar raw bytes in filesDir so large PNG avatars work natively even when > ST_AVATAR_MAX.
 */
public final class CardStore {

    private static final String PREF_MIRROR = "ys_cardm3_mirror";
    private static final String PREF_PENDING = "ys_cardm3_pending";
    private static final String PENDING_REMOVED = "\u0000__YS_REMOVED__\u0000";

    private static final String AVATAR_BYTES_FILE = "cardm3_avatar_bytes.bin";
    private static final String AVATAR_META_FILE = "cardm3_avatar_meta.txt";
    public static final int WEB_AVATAR_DATA_URL_MAX = 900 * 1024;

    private CardStore() { }

    private static SharedPreferences mirror(Context ctx) {
        return ctx.getApplicationContext().getSharedPreferences(PREF_MIRROR, Context.MODE_PRIVATE);
    }

    private static SharedPreferences pending(Context ctx) {
        return ctx.getApplicationContext().getSharedPreferences(PREF_PENDING, Context.MODE_PRIVATE);
    }

    public static synchronized void syncAllFromWeb(Context ctx, String jsonMap) {
        if (jsonMap == null || jsonMap.isEmpty()) return;
        try {
            JSONObject obj = new JSONObject(jsonMap);
            SharedPreferences.Editor ed = mirror(ctx).edit();
            ed.clear();
            Iterator<String> it = obj.keys();
            while (it.hasNext()) {
                String k = it.next();
                if (!obj.isNull(k)) {
                    ed.putString(k, obj.optString(k, ""));
                }
            }
            ed.apply();
        } catch (Exception ignored) { }
    }

    public static synchronized void putFromWeb(Context ctx, String key, String value) {
        if (key == null) return;
        mirror(ctx).edit().putString(key, value == null ? "" : value).apply();
    }

    public static synchronized void removeFromWeb(Context ctx, String key) {
        if (key == null) return;
        mirror(ctx).edit().remove(key).apply();
    }

    public static synchronized void clearFromWeb(Context ctx) {
        mirror(ctx).edit().clear().apply();
    }

    public static synchronized String get(Context ctx, String key) {
        if (key == null) return null;
        SharedPreferences p = pending(ctx);
        if (p.contains(key)) {
            String v = p.getString(key, null);
            return PENDING_REMOVED.equals(v) ? null : v;
        }
        return mirror(ctx).getString(key, null);
    }

    public static synchronized void putNative(Context ctx, String key, String value) {
        if (key == null) return;
        String safe = value == null ? "" : value;
        mirror(ctx).edit().putString(key, safe).apply();
        pending(ctx).edit().putString(key, safe).apply();
    }

    public static synchronized void removeNative(Context ctx, String key) {
        if (key == null) return;
        mirror(ctx).edit().remove(key).apply();
        pending(ctx).edit().putString(key, PENDING_REMOVED).apply();
    }

    /**
     * Drains pending mutations as a JSON array of {"k":key,"v":valOrNull}.
     */
    public static synchronized String drainPendingJson(Context ctx) {
        SharedPreferences p = pending(ctx);
        Map<String, ?> all = p.getAll();
        if (all == null || all.isEmpty()) return "[]";
        JSONArray arr = new JSONArray();
        for (Map.Entry<String, ?> en : all.entrySet()) {
            try {
                JSONObject item = new JSONObject();
                item.put("k", en.getKey());
                Object val = en.getValue();
                if (val == null || PENDING_REMOVED.equals(val)) {
                    item.put("v", JSONObject.NULL);
                } else {
                    item.put("v", String.valueOf(val));
                }
                arr.put(item);
            } catch (Exception ignored) { }
        }
        p.edit().clear().apply();
        return arr.toString();
    }

    public static synchronized boolean hasPending(Context ctx) {
        Map<String, ?> all = pending(ctx).getAll();
        return all != null && !all.isEmpty();
    }

    // ---- Avatar storage (file-backed + synced with stCardAvatar when <= 900KB) ----

    public static synchronized void saveAvatar(Context ctx, byte[] bytes, String name, String mime) {
        File dir = ctx.getApplicationContext().getFilesDir();
        File bf = new File(dir, AVATAR_BYTES_FILE);
        File mf = new File(dir, AVATAR_META_FILE);
        if (bytes == null || bytes.length == 0) {
            if (bf.exists()) bf.delete();
            if (mf.exists()) mf.delete();
            removeNative(ctx, "stCardAvatar");
            return;
        }
        try {
            FileOutputStream fos = new FileOutputStream(bf);
            try {
                fos.write(bytes);
                fos.flush();
            } finally {
                fos.close();
            }
            JSONObject meta = new JSONObject();
            meta.put("name", name == null ? "avatar.png" : name);
            meta.put("mime", mime == null || mime.isEmpty() ? "image/png" : mime);
            FileOutputStream mfos = new FileOutputStream(mf);
            try {
                mfos.write(meta.toString().getBytes(StandardCharsets.UTF_8));
                mfos.flush();
            } finally {
                mfos.close();
            }
            String b64 = Base64.encodeToString(bytes, Base64.NO_WRAP);
            String dataUrl = "data:" + (mime == null || mime.isEmpty() ? "image/png" : mime)
                    + ";base64," + b64;
            if (dataUrl.length() <= WEB_AVATAR_DATA_URL_MAX) {
                JSONObject av = new JSONObject();
                av.put("name", name == null ? "avatar.png" : name);
                av.put("data", dataUrl);
                putNative(ctx, "stCardAvatar", av.toString());
            } else {
                removeNative(ctx, "stCardAvatar");
            }
        } catch (Exception ignored) { }
    }

    public static synchronized byte[] loadAvatarBytes(Context ctx) {
        // First try localStorage mirror stCardAvatar (most recent if edited on web)
        String raw = get(ctx, "stCardAvatar");
        if (raw != null && !raw.isEmpty()) {
            try {
                JSONObject av = new JSONObject(raw);
                String dataUrl = av.optString("data", "");
                int comma = dataUrl.indexOf(',');
                if (comma > 0) {
                    byte[] decoded = Base64.decode(dataUrl.substring(comma + 1), Base64.DEFAULT);
                    if (decoded != null && decoded.length > 0) return decoded;
                }
            } catch (Exception ignored) { }
        }
        // Fallback to native file cache (for >900KB PNG avatars)
        File bf = new File(ctx.getApplicationContext().getFilesDir(), AVATAR_BYTES_FILE);
        if (!bf.exists()) return null;
        try {
            FileInputStream fis = new FileInputStream(bf);
            try {
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = fis.read(buf)) > 0) bos.write(buf, 0, n);
                return bos.toByteArray();
            } finally {
                fis.close();
            }
        } catch (Exception e) {
            return null;
        }
    }

    public static synchronized String loadAvatarName(Context ctx) {
        String raw = get(ctx, "stCardAvatar");
        if (raw != null && !raw.isEmpty()) {
            try {
                String n = new JSONObject(raw).optString("name", "");
                if (!n.isEmpty()) return n;
            } catch (Exception ignored) { }
        }
        File mf = new File(ctx.getApplicationContext().getFilesDir(), AVATAR_META_FILE);
        if (!mf.exists()) return "";
        try {
            FileInputStream fis = new FileInputStream(mf);
            try {
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                byte[] buf = new byte[1024];
                int n;
                while ((n = fis.read(buf)) > 0) bos.write(buf, 0, n);
                return new JSONObject(new String(bos.toByteArray(), StandardCharsets.UTF_8))
                        .optString("name", "");
            } finally {
                fis.close();
            }
        } catch (Exception e) {
            return "";
        }
    }

    public static synchronized void clearNativeAvatarFileOnly(Context ctx) {
        File dir = ctx.getApplicationContext().getFilesDir();
        File bf = new File(dir, AVATAR_BYTES_FILE);
        File mf = new File(dir, AVATAR_META_FILE);
        if (bf.exists()) bf.delete();
        if (mf.exists()) mf.delete();
    }
}
