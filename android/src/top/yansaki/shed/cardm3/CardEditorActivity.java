package top.yansaki.shed.cardm3;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.provider.OpenableColumns;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

import top.yansaki.shed.R;

/**
 * APK-exclusive Material 3 Expressive Character Card Editor Activity.
 * Launched from the entry button injected at the end of `#st-tabs` in the WebView card editor.
 */
public class CardEditorActivity extends Activity implements CardPage.Host {

    public static final String EXTRA_JUMP_TAB = "jumpTab";
    public static final String EXTRA_MODIFIED = "modified";

    private static final int REQ_IMPORT_CARD = 2101;
    private static final int REQ_PICK_AVATAR = 2102;

    private static final String[] NAV_ICONS = new String[] { "🏠", "📝", "📖", "💬", "✨" };
    private static final String[] NAV_LABELS = new String[] { "概览", "设定", "世界书", "扩展", "创作" };

    private CardModel model;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable saveTask = new Runnable() {
        @Override
        public void run() {
            flushNow();
        }
    };

    private TextView headerTitle;
    private TextView headerSpec;
    private TextView headerSaveState;
    private FrameLayout contentFrame;

    private final CardPage[] pages = new CardPage[5];
    private final View[] pageViews = new View[5];
    private final LinearLayout[] navItems = new LinearLayout[5];
    private final TextView[] navIconViews = new TextView[5];
    private final TextView[] navLabelViews = new TextView[5];

    private int currentPage = 0;
    private boolean anyMutation = false;
    private String lastExportSummary = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        model = CardModel.load(this);

        pages[0] = new HomePage();
        pages[1] = new BasicPage();
        pages[2] = new LorebookPage();
        pages[3] = new ExtrasPage();
        pages[4] = new StudioPage();

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(M3E.color(this, R.color.m3e_surface));

        // Vertical column: Top Header + Content Frame
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);

        col.addView(buildHeader(), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        contentFrame = new FrameLayout(this);
        col.addView(contentFrame, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        root.addView(col, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Floating Expressive Bottom Navigation Dock
        View dock = buildFloatingDock();
        FrameLayout.LayoutParams dockLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        int hm = M3E.dp(this, 14);
        int bm = M3E.dp(this, 14);
        dockLp.setMargins(hm, 0, hm, bm);
        root.addView(dock, dockLp);

        setContentView(root);
        refreshHeader();
        switchPage(0);
    }

    private View buildHeader() {
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setBackgroundColor(M3E.color(this, R.color.m3e_surface));
        header.setPadding(M3E.dp(this, 18), M3E.dp(this, 14), M3E.dp(this, 18), M3E.dp(this, 8));

        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);

        LinearLayout kickerRow = new LinearLayout(this);
        kickerRow.setOrientation(LinearLayout.HORIZONTAL);
        kickerRow.setGravity(Gravity.CENTER_VERTICAL);
        kickerRow.addView(M3E.sectionKicker(this, "CARD STUDIO · M3E"), M3E.lpWrapWrap(8, this));
        headerSpec = M3E.badge(this, "V2", R.drawable.m3e_btn_tonal, R.color.m3e_on_secondary_container);
        kickerRow.addView(headerSpec, M3E.lpWrapWrap(8, this));
        headerSaveState = M3E.caption(this, "已同步");
        kickerRow.addView(headerSaveState, M3E.lpWrapWrap(0, this));
        left.addView(kickerRow);

        headerTitle = M3E.displayTitle(this, "未命名角色卡");
        headerTitle.setSingleLine(true);
        left.addView(headerTitle, M3E.lpMatchWrap(2, 0, this));

        topRow.addView(left, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView backOldBtn = M3E.tonalBtn(this, "旧版 ↗", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finishWithReturn(null);
            }
        });
        backOldBtn.setPadding(M3E.dp(this, 14), M3E.dp(this, 9), M3E.dp(this, 14), M3E.dp(this, 9));
        topRow.addView(backOldBtn, M3E.lpWrapWrap(0, this));

        header.addView(topRow);
        return header;
    }

    private View buildFloatingDock() {
        LinearLayout dock = new LinearLayout(this);
        dock.setOrientation(LinearLayout.HORIZONTAL);
        dock.setGravity(Gravity.CENTER);
        dock.setBackgroundResource(R.drawable.m3e_floating_nav);
        dock.setElevation(M3E.dp(this, 8));
        int p = M3E.dp(this, 6);
        dock.setPadding(p, p, p, p);

        for (int i = 0; i < 5; i++) {
            final int idx = i;
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER);
            item.setPadding(M3E.dp(this, 4), M3E.dp(this, 6), M3E.dp(this, 4), M3E.dp(this, 6));
            item.setClickable(true);
            item.setFocusable(true);
            item.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    switchPage(idx);
                }
            });

            TextView ico = new TextView(this);
            ico.setText(NAV_ICONS[i]);
            ico.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f);
            ico.setGravity(Gravity.CENTER);
            ico.setPadding(M3E.dp(this, 14), M3E.dp(this, 3), M3E.dp(this, 14), M3E.dp(this, 3));
            item.addView(ico, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            TextView lbl = new TextView(this);
            lbl.setText(NAV_LABELS[i]);
            lbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            lbl.setGravity(Gravity.CENTER);
            item.addView(lbl, M3E.lpWrapWrap(0, this));

            navItems[i] = item;
            navIconViews[i] = ico;
            navLabelViews[i] = lbl;
            dock.addView(item, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        return dock;
    }

    private void updateDockState() {
        for (int i = 0; i < 5; i++) {
            boolean on = (i == currentPage);
            navIconViews[i].setBackgroundResource(on ? R.drawable.m3e_nav_pill : 0);
            navIconViews[i].setTextColor(M3E.color(this,
                    on ? R.color.m3e_on_secondary_container : R.color.m3e_on_surface_variant));
            navLabelViews[i].setTextColor(M3E.color(this,
                    on ? R.color.m3e_on_surface : R.color.m3e_on_surface_variant));
            navLabelViews[i].setTypeface(Typeface.create("sans-serif", on ? Typeface.BOLD : Typeface.NORMAL));
        }
    }

    // ---- CardPage.Host implementation ----

    @Override
    public Context context() {
        return this;
    }

    @Override
    public CardModel model() {
        return model;
    }

    @Override
    public void scheduleSave() {
        anyMutation = true;
        headerSaveState.setText("待保存…");
        handler.removeCallbacks(saveTask);
        handler.postDelayed(saveTask, 500L);
    }

    @Override
    public void flushNow() {
        handler.removeCallbacks(saveTask);
        if (model.saveIfNeeded(this, false)) {
            anyMutation = true;
        }
        headerSaveState.setText("已同步");
    }

    @Override
    public void refreshAll() {
        refreshHeader();
        for (int i = 0; i < 5; i++) {
            if (pageViews[i] != null) {
                pages[i].refresh();
            }
        }
    }

    @Override
    public void refreshHeader() {
        String name = model.getStr("name").trim();
        headerTitle.setText(name.isEmpty() ? "未命名角色卡" : name);
        String spec = model.getStr("spec");
        if (spec.isEmpty()) spec = "v2";
        headerSpec.setText(spec.toUpperCase());
    }

    @Override
    public void switchPage(int pageIndex) {
        if (pageIndex < 0 || pageIndex >= 5) return;
        flushNow();
        currentPage = pageIndex;
        if (pageViews[pageIndex] == null) {
            pageViews[pageIndex] = pages[pageIndex].build(this, this);
            contentFrame.addView(pageViews[pageIndex], new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }
        for (int i = 0; i < 5; i++) {
            if (pageViews[i] != null) {
                pageViews[i].setVisibility(i == pageIndex ? View.VISIBLE : View.GONE);
            }
        }
        pages[pageIndex].refresh();
        M3E.springIn(pageViews[pageIndex]);
        updateDockState();
    }

    @Override
    public void pickImportCard() {
        Intent it = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        it.addCategory(Intent.CATEGORY_OPENABLE);
        it.setType("*/*");
        it.putExtra(Intent.EXTRA_MIME_TYPES, new String[] { "image/png", "application/json", "text/plain" });
        try {
            startActivityForResult(it, REQ_IMPORT_CARD);
        } catch (Exception e) {
            toast("无法打开系统文件选择器");
        }
    }

    @Override
    public void pickAvatarImage() {
        Intent it = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        it.addCategory(Intent.CATEGORY_OPENABLE);
        it.setType("image/*");
        try {
            startActivityForResult(it, REQ_PICK_AVATAR);
        } catch (Exception e) {
            toast("无法打开图片选择器");
        }
    }

    @Override
    public void clearAvatarImage() {
        CardStore.saveAvatar(this, null, "", "");
        anyMutation = true;
        refreshAll();
        toast("已清除角色头像");
    }

    @Override
    public void exportJson() {
        flushNow();
        try {
            JSONObject obj = model.buildExportJson();
            String text = obj.toString(2);
            byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
            String fileName = CardModel.safeFileName(model.getStr("name")) + ".json";
            writeToDownloads(fileName, "application/json", bytes);
            lastExportSummary = "JSON · " + fileName + " · " + bytes.length + " 字节";
            refreshAll();
            toast("✅ 已导出到「下载」：" + fileName);
        } catch (Exception e) {
            toast("❌ 导出 JSON 失败：" + (e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName()));
        }
    }

    @Override
    public void exportPng() {
        flushNow();
        try {
            JSONObject obj = model.buildExportJson();
            String jsonText = obj.toString();
            String spec = model.getStr("spec");
            String keyword = "v3".equals(spec) ? "ccv3" : "chara";
            byte[] basePng = PngCardCodec.ensurePngBytes(
                    CardStore.loadAvatarBytes(this), model.getStr("name"), spec);
            byte[] outPng = PngCardCodec.injectCardChunk(basePng, keyword, jsonText);
            String fileName = CardModel.safeFileName(model.getStr("name")) + ".png";
            writeToDownloads(fileName, "image/png", outPng);
            lastExportSummary = "PNG · " + fileName + " · " + keyword + " 块 · "
                    + Math.max(1, Math.round(outPng.length / 1024f)) + " KB";
            refreshAll();
            toast("✅ 已导出 PNG 到「下载」：" + fileName + "（" + keyword + "）");
        } catch (Exception e) {
            toast("❌ 导出 PNG 失败：" + (e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName()));
        }
    }

    @Override
    public void newCardWithConfirm() {
        boolean hasData = !model.getStr("name").trim().isEmpty()
                || !model.getStr("description").trim().isEmpty()
                || model.getArray("bookEntries").length() > 0
                || model.getArray("regex").length() > 0
                || !model.getStr("firstMes").trim().isEmpty();
        if (!hasData) {
            model.resetToNewCard(this);
            anyMutation = true;
            refreshAll();
            toast("已新建空白角色卡");
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("新建空白角色卡")
                .setMessage("确定清空当前草稿（包含世界书、开场白、正则与头像）吗？")
                .setNegativeButton("取消", null)
                .setPositiveButton("确定新建", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        model.resetToNewCard(CardEditorActivity.this);
                        anyMutation = true;
                        refreshAll();
                        toast("✅ 已新建空白角色卡");
                    }
                })
                .show();
    }

    @Override
    public void loadFromTavern() {
        try {
            if (model.loadFromTavern(this)) {
                anyMutation = true;
                refreshAll();
                toast("✅ 已从酒馆模式载入当前角色卡");
            } else {
                toast("酒馆模式当前没有已导入的角色卡");
            }
        } catch (Exception e) {
            toast("❌ 载入失败：" + (e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName()));
        }
    }

    @Override
    public void jumpToLegacyTab(String tabId) {
        finishWithReturn(tabId);
    }

    @Override
    public void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    @Override
    public String getLastExportSummary() {
        return lastExportSummary;
    }

    // ---- Activity lifecycle & file picking ----

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        if (res == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            if (req == REQ_IMPORT_CARD) {
                handleImportCardUri(uri);
                return;
            }
            if (req == REQ_PICK_AVATAR) {
                handlePickAvatarUri(uri);
                return;
            }
        }
        super.onActivityResult(req, res, data);
    }

    private void handleImportCardUri(Uri uri) {
        try {
            byte[] bytes = readUriBytes(uri);
            String name = queryDisplayName(uri);
            String jsonText;
            boolean isPng = PngCardCodec.isPng(bytes);
            if (isPng) {
                jsonText = PngCardCodec.extractCardJson(bytes);
            } else {
                jsonText = new String(bytes, StandardCharsets.UTF_8);
            }
            JSONObject obj = new JSONObject(jsonText);
            model.importFromStJson(obj, name);
            if (isPng) {
                CardStore.saveAvatar(this, bytes, name, "image/png");
            } else {
                // Prevent cross-card avatar leak when importing JSON card
                CardStore.saveAvatar(this, null, "", "");
            }
            model.save(this);
            anyMutation = true;
            refreshAll();
            toast("✅ 已导入：" + (model.getStr("name").trim().isEmpty() ? name : model.getStr("name").trim()));
        } catch (Exception e) {
            toast("❌ 导入失败：" + (e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName()));
        }
    }

    private void handlePickAvatarUri(Uri uri) {
        try {
            byte[] bytes = readUriBytes(uri);
            String name = queryDisplayName(uri);
            String mime = getContentResolver().getType(uri);
            if (mime == null || mime.isEmpty()) mime = "image/png";
            CardStore.saveAvatar(this, bytes, name, mime);
            anyMutation = true;
            refreshAll();
            toast("✅ 已更新角色头像");
        } catch (Exception e) {
            toast("❌ 读取头像失败：" + (e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName()));
        }
    }

    private byte[] readUriBytes(Uri uri) throws IOException {
        InputStream in = getContentResolver().openInputStream(uri);
        if (in == null) throw new IOException("无法读取所选文件");
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            return bos.toByteArray();
        } finally {
            try { in.close(); } catch (IOException ignored) { }
        }
    }

    private String queryDisplayName(Uri uri) {
        Cursor c = null;
        try {
            c = getContentResolver().query(uri, new String[] { OpenableColumns.DISPLAY_NAME }, null, null, null);
            if (c != null && c.moveToFirst()) {
                String n = c.getString(0);
                if (n != null && !n.trim().isEmpty()) return n.trim();
            }
        } catch (Exception ignored) {
        } finally {
            if (c != null) c.close();
        }
        return "imported-card";
    }

    private void writeToDownloads(String name, String mime, byte[] data) throws IOException {
        ContentValues cv = new ContentValues();
        cv.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
        cv.put(MediaStore.MediaColumns.MIME_TYPE, mime);
        cv.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
        Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
        if (uri == null) throw new IOException("MediaStore 拒绝写入");
        OutputStream out = getContentResolver().openOutputStream(uri);
        if (out == null) throw new IOException("无法打开输出流");
        try {
            out.write(data);
            out.flush();
        } finally {
            try { out.close(); } catch (IOException ignored) { }
        }
    }

    @Override
    protected void onPause() {
        flushNow();
        super.onPause();
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onBackPressed() {
        if (pages[currentPage] != null && pages[currentPage].onBackPressed()) {
            return;
        }
        finishWithReturn(null);
    }

    private void finishWithReturn(String jumpTab) {
        flushNow();
        Intent res = new Intent();
        res.putExtra(EXTRA_MODIFIED, anyMutation || CardStore.hasPending(this));
        if (jumpTab != null && !jumpTab.isEmpty()) {
            res.putExtra(EXTRA_JUMP_TAB, jumpTab);
        }
        setResult(RESULT_OK, res);
        finish();
    }
}
