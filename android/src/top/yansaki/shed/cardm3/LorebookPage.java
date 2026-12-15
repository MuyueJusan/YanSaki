package top.yansaki.shed.cardm3;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import top.yansaki.shed.R;

/**
 * Worldbook (Lorebook) page: two-level List <-> Entry Editor.
 * Includes:
 *  - Batch AI Worldbook Expansion card in list view (matches src/js/268 & 272)
 *  - Single-entry AI Rewrite card in entry editor view (matches src/js/275)
 * Mutates existing JSONObject entries in place so all 45 normalizeLoreEntry fields are preserved losslessly.
 */
public final class LorebookPage implements CardPage {

    private Context ctx;
    private Host host;
    private final Handler ui = new Handler(Looper.getMainLooper());

    private ScrollView listScroll;
    private ScrollView editorScroll;

    // List widgets
    private EditText etBookName, etBookDesc, etSearch;
    private final TextView[] filterChips = new TextView[4];
    private TextView listCountLabel;
    private LinearLayout listContainer;
    private int filterMode = 0; // 0=all, 1=enabled, 2=constant, 3=disabled
    private String searchQuery = "";

    // ---- Batch AI Expand state & widgets ----
    private boolean exOpen = false;
    private String exSource = "card"; // card / book / free
    private boolean exKeepBook = true;
    private int exCount = 3;
    private final List<String> exReqIds = new ArrayList<String>();
    private String exMoodId = "auto";
    private String exFormatId = "plain";
    private boolean exRunning = false;
    private String exRaw = "";
    private List<JSONObject> exPreview = null;

    private TextView exToggleBtn;
    private TextView exHeaderBadge;
    private LinearLayout exBody;
    private TextView exApiSummary;
    private final TextView[] exSrcChips = new TextView[3];
    private LinearLayout exFreeWrap;
    private EditText exFreeInput;
    private View exKeepBookWrap;
    private Switch exKeepBookSwitch;
    private EditText exCountInput;
    private LinearLayout exReqRow;
    private EditText exReqFreeInput;
    private LinearLayout exMoodRow;
    private EditText exMoodFreeInput;
    private LinearLayout exFmtRow;
    private TextView exRunBtn;
    private TextView exCopyRawBtn;
    private TextView exStatusText;
    private LinearLayout exPreviewWrap;

    // ---- Entry Editor widgets ----
    private int editingIndex = -1;
    private String editingEntryId = "";
    private TextView edHeaderTitle;
    private EditText edComment, edKeys, edSecKeys, edDepth, edOrder, edProb, edGroup, edContent;
    private Switch swEnabled, swConstant, swSelective, swUseRegex;
    private final TextView[] posChips = new TextView[3];
    private TextView posOtherNote;
    private final TextView[] logicChips = new TextView[4];
    private final TextView[] roleChips = new TextView[3];

    // ---- Single-Entry AI Rewrite state & widgets ----
    private boolean enOpen = false;
    private boolean enRef = true;
    private String enRefScope = "on"; // on / all / same
    private boolean enKeepMeta = true;
    private final List<String> enReqIds = new ArrayList<String>();
    private String enMoodId = "auto";
    private String enFormatId = "plain";
    private boolean enRunning = false;
    private String enRunEntryId = "";
    private String enRaw = "";
    private String enPreviewEntryId = "";
    private JSONObject enPreviewEntry = null;

    private TextView enToggleBtn;
    private TextView enHeaderBadge;
    private LinearLayout enBody;
    private TextView enApiSummary;
    private Switch enRefSwitch;
    private TextView enRefCountText;
    private LinearLayout enScopeRow;
    private final TextView[] enScopeChips = new TextView[3];
    private LinearLayout enReqRow;
    private EditText enReqFreeInput;
    private LinearLayout enMoodRow;
    private EditText enMoodFreeInput;
    private LinearLayout enFmtRow;
    private Switch enKeepMetaSwitch;
    private TextView enRunBtn;
    private TextView enCopyRawBtn;
    private TextView enStatusText;
    private LinearLayout enPreviewWrap;

    private static final int[] POS_VALUES = new int[] { 0, 1, 4 };
    private static final String[] POS_LABELS = new String[] { "角色定义前 (0)", "角色定义后 (1)", "对话深度 (4)" };
    private static final String[] LOGIC_LABELS = new String[] { "AND ANY", "NOT ALL", "NOT ANY", "AND ALL" };
    private static final String[] ROLE_LABELS = new String[] { "System", "User", "Assistant" };
    private static final String[] SRC_IDS = new String[] { "card", "book", "free" };
    private static final String[] SRC_LABELS = new String[] { "角色卡设定", "已有世界书", "自由输入" };
    private static final String[] SCOPE_IDS = new String[] { "on", "all", "same" };
    private static final String[] SCOPE_LABELS = new String[] { "仅启用", "全部", "同分组" };

    @Override
    public View build(Context ctx, final Host host) {
        this.ctx = ctx;
        this.host = host;
        if (exReqIds.isEmpty()) exReqIds.add("detail");
        if (enReqIds.isEmpty()) enReqIds.add("detail");

        LinearLayout wrapper = new LinearLayout(ctx);
        wrapper.setOrientation(LinearLayout.VERTICAL);

        listScroll = buildListView();
        editorScroll = buildEditorView();
        editorScroll.setVisibility(View.GONE);

        wrapper.addView(listScroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        wrapper.addView(editorScroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return wrapper;
    }

    private ScrollView buildListView() {
        LinearLayout root = new LinearLayout(ctx);

        // Book meta card
        LinearLayout meta = M3E.tonalCard(ctx);
        meta.addView(M3E.sectionKicker(ctx, "WORLDBOOK · 内置世界书"));
        meta.addView(M3E.headline(ctx, "书目信息"), M3E.lpMatchWrap(2, 6, ctx));

        etBookName = M3E.addLabeledField(ctx, meta, "世界书名称（bookName）", "留空将默认使用「角色名 的世界书」", 1, false,
                new M3E.TextChangeListener() {
                    @Override
                    public void onChanged(String value) {
                        host.model().setStr("bookName", value);
                        host.scheduleSave();
                    }
                });
        etBookDesc = M3E.addLabeledField(ctx, meta, "简介（bookDescription）", "可选世界书说明", 2, false,
                new M3E.TextChangeListener() {
                    @Override
                    public void onChanged(String value) {
                        host.model().setStr("bookDescription", value);
                        host.scheduleSave();
                    }
                });
        root.addView(meta, M3E.lpMatchWrap(4, 12, ctx));

        // ---- AI Worldbook Batch Expand Card ----
        root.addView(buildExpandAiCard(), M3E.lpMatchWrap(0, 12, ctx));

        // Search + Filter + Add bar
        LinearLayout toolbar = M3E.surfaceCard(ctx);
        etSearch = M3E.field(ctx, "🔍 搜索备注、关键词或正文…", 1, false);
        M3E.watch(etSearch, new M3E.TextChangeListener() {
            @Override
            public void onChanged(String value) {
                searchQuery = value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
                rebuildEntryList();
            }
        });
        toolbar.addView(etSearch, M3E.lpMatchWrap(0, 10, ctx));

        LinearLayout chipRow = new LinearLayout(ctx);
        String[] fNames = new String[] { "全部", "已启用", "常驻", "已停用" };
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            TextView ch = M3E.chip(ctx, fNames[i], i == filterMode, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    filterMode = idx;
                    for (int j = 0; j < 4; j++) M3E.styleChip(ctx, filterChips[j], j == filterMode);
                    rebuildEntryList();
                }
            });
            filterChips[i] = ch;
            chipRow.addView(ch, M3E.lpWrapWrap(8, ctx));
        }
        toolbar.addView(M3E.chipBar(ctx, chipRow), M3E.lpMatchWrap(0, 12, ctx));

        LinearLayout actionRow = new LinearLayout(ctx);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);
        actionRow.setGravity(Gravity.CENTER_VERTICAL);
        listCountLabel = M3E.label(ctx, "共 0 条");
        actionRow.addView(listCountLabel, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        actionRow.addView(M3E.filledBtn(ctx, "+ 新建条目", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                JSONArray arr = host.model().getArray("bookEntries");
                arr.put(CardModel.newBlankLoreEntry());
                host.model().markDirty();
                host.scheduleSave();
                openEntryEditor(arr.length() - 1);
            }
        }), M3E.lpWrapWrap(0, ctx));
        toolbar.addView(actionRow, M3E.lpMatchWrap(0, 0, ctx));

        root.addView(toolbar, M3E.lpMatchWrap(0, 12, ctx));

        listContainer = new LinearLayout(ctx);
        listContainer.setOrientation(LinearLayout.VERTICAL);
        root.addView(listContainer, M3E.lpMatchWrap(0, 8, ctx));

        return M3E.scrollPage(ctx, root);
    }

    private LinearLayout buildExpandAiCard() {
        LinearLayout card = M3E.tertiaryCard(ctx);
        LinearLayout head = new LinearLayout(ctx);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout hTxt = new LinearLayout(ctx);
        hTxt.setOrientation(LinearLayout.VERTICAL);
        hTxt.addView(M3E.sectionKicker(ctx, "AI EXPAND · 世界书 AI 辅助创作"));
        LinearLayout titleRow = new LinearLayout(ctx);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        titleRow.addView(M3E.headline(ctx, "✨ AI 批量扩写"), M3E.lpWrapWrap(8, ctx));
        exHeaderBadge = M3E.badge(ctx, "", R.drawable.m3e_btn_filled, R.color.m3e_on_primary);
        exHeaderBadge.setVisibility(View.GONE);
        titleRow.addView(exHeaderBadge, M3E.lpWrapWrap(0, ctx));
        hTxt.addView(titleRow, M3E.lpMatchWrap(2, 0, ctx));
        head.addView(hTxt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        exToggleBtn = M3E.outlinedBtn(ctx, "展开 ▾", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                exOpen = !exOpen;
                exBody.setVisibility(exOpen ? View.VISIBLE : View.GONE);
                exToggleBtn.setText(exOpen ? "收起 ▴" : "展开 ▾");
                if (exOpen) {
                    refreshExpandAiPanel();
                    M3E.springIn(exBody);
                }
            }
        });
        exToggleBtn.setPadding(M3E.dp(ctx, 14), M3E.dp(ctx, 8), M3E.dp(ctx, 14), M3E.dp(ctx, 8));
        head.addView(exToggleBtn, M3E.lpWrapWrap(0, ctx));
        card.addView(head, M3E.lpMatchWrap(0, 0, ctx));

        exBody = new LinearLayout(ctx);
        exBody.setOrientation(LinearLayout.VERTICAL);
        exBody.setVisibility(View.GONE);

        exApiSummary = M3E.caption(ctx, "");
        exBody.addView(exApiSummary, M3E.lpMatchWrap(10, 6, ctx));

        // Source chips
        exBody.addView(M3E.label(ctx, "素材来源"), M3E.lpMatchWrap(6, 6, ctx));
        LinearLayout srcRow = new LinearLayout(ctx);
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            TextView ch = M3E.chip(ctx, SRC_LABELS[i], SRC_IDS[i].equals(exSource), new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    exSource = SRC_IDS[idx];
                    updateExpandSourceUi();
                }
            });
            exSrcChips[i] = ch;
            srcRow.addView(ch, M3E.lpWrapWrap(8, ctx));
        }
        exBody.addView(M3E.chipBar(ctx, srcRow), M3E.lpMatchWrap(0, 6, ctx));

        exFreeWrap = new LinearLayout(ctx);
        exFreeWrap.setOrientation(LinearLayout.VERTICAL);
        exFreeInput = M3E.addLabeledField(ctx, exFreeWrap, "自由素材（背景大纲 / 零散设定）", "粘贴想扩写成世界书的设定片段…", 4, false, null);
        exFreeWrap.setVisibility(View.GONE);
        exBody.addView(exFreeWrap, M3E.lpMatchWrap(0, 4, ctx));

        LinearLayout kbWrap = new LinearLayout(ctx);
        kbWrap.setOrientation(LinearLayout.VERTICAL);
        exKeepBookSwitch = M3E.addSwitchRow(ctx, kbWrap, "附带已有世界书防重复", "将现有条目摘要提供给模型以避免内容重复",
                new M3E.SwitchChangeListener() {
                    @Override
                    public void onChanged(boolean checked) {
                        exKeepBook = checked;
                    }
                });
        M3E.setCheckedQuiet(exKeepBookSwitch, exKeepBook);
        exKeepBookWrap = kbWrap;
        exBody.addView(kbWrap, M3E.lpMatchWrap(0, 4, ctx));

        exCountInput = M3E.addLabeledField(ctx, exBody, "生成条数（1 ~ 20）", "3", 1, true,
                new M3E.TextChangeListener() {
                    @Override
                    public void onChanged(String value) {
                        try {
                            exCount = Math.max(1, Math.min(20, Integer.parseInt(value.trim())));
                        } catch (Exception ignored) { }
                    }
                });
        M3E.setTextQuiet(exCountInput, String.valueOf(exCount));

        exBody.addView(M3E.label(ctx, "扩写要求（可多选）"), M3E.lpMatchWrap(8, 6, ctx));
        exReqRow = new LinearLayout(ctx);
        exBody.addView(M3E.chipBar(ctx, exReqRow), M3E.lpMatchWrap(0, 4, ctx));

        exReqFreeInput = M3E.addLabeledField(ctx, exBody, "额外要求（可选）", "例：重点补充城市派系、金钱体系或魔法代价", 2, false, null);

        exBody.addView(M3E.label(ctx, "氛围风格"), M3E.lpMatchWrap(8, 6, ctx));
        exMoodRow = new LinearLayout(ctx);
        exBody.addView(M3E.chipBar(ctx, exMoodRow), M3E.lpMatchWrap(0, 4, ctx));

        exMoodFreeInput = M3E.field(ctx, "自定义氛围描述（如：冷硬克制、蒸汽朋克）", 1, false);
        exMoodFreeInput.setVisibility(View.GONE);
        exBody.addView(exMoodFreeInput, M3E.lpMatchWrap(4, 4, ctx));

        exBody.addView(M3E.label(ctx, "正文格式"), M3E.lpMatchWrap(8, 6, ctx));
        exFmtRow = new LinearLayout(ctx);
        exBody.addView(M3E.chipBar(ctx, exFmtRow), M3E.lpMatchWrap(0, 12, ctx));

        LinearLayout runRow = new LinearLayout(ctx);
        runRow.setOrientation(LinearLayout.HORIZONTAL);
        exRunBtn = M3E.filledBtn(ctx, "✨ 开始扩写", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                runExpandAi();
            }
        });
        runRow.addView(exRunBtn, M3E.lpWeight(1f, 8, ctx));
        exCopyRawBtn = M3E.outlinedBtn(ctx, "📋 复制原始回复", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                CardAiHelper.copyToClipboard(ctx, "Worldbook AI Raw", exRaw);
                host.toast("已复制原始回复（" + exRaw.length() + " 字）");
            }
        });
        exCopyRawBtn.setVisibility(View.GONE);
        runRow.addView(exCopyRawBtn, M3E.lpWrapWrap(0, ctx));
        exBody.addView(runRow, M3E.lpMatchWrap(0, 6, ctx));

        exStatusText = M3E.caption(ctx, "");
        exBody.addView(exStatusText, M3E.lpMatchWrap(2, 6, ctx));

        exPreviewWrap = new LinearLayout(ctx);
        exPreviewWrap.setOrientation(LinearLayout.VERTICAL);
        exBody.addView(exPreviewWrap, M3E.lpMatchWrap(4, 0, ctx));

        card.addView(exBody, M3E.lpMatchWrap(0, 0, ctx));
        return card;
    }

    private void updateExpandSourceUi() {
        for (int i = 0; i < 3; i++) {
            M3E.styleChip(ctx, exSrcChips[i], SRC_IDS[i].equals(exSource));
        }
        exFreeWrap.setVisibility("free".equals(exSource) ? View.VISIBLE : View.GONE);
        exKeepBookWrap.setVisibility("book".equals(exSource) ? View.GONE : View.VISIBLE);
    }

    private void refreshExpandAiPanel() {
        CardAiClient.Config cfg = CardAiClient.resolveConfig(ctx);
        String modelShow = (cfg.model == null || cfg.model.isEmpty()) ? "未选模型" : cfg.model;
        exApiSummary.setText("当前接口：" + cfg.sourceLabel + " · " + cfg.provider + " · " + modelShow);
        updateExpandSourceUi();
        rebuildReqChips(exReqRow, exReqIds);
        rebuildMoodChips(exMoodRow, exMoodId, exMoodFreeInput, true);
        rebuildFormatChips(exFmtRow, exFormatId, true);
        exCopyRawBtn.setVisibility(exRaw != null && !exRaw.isEmpty() ? View.VISIBLE : View.GONE);
        rebuildExpandPreview();
    }

    private void runExpandAi() {
        if (exRunning) return;
        CardAiClient.Config cfg = CardAiClient.resolveConfig(ctx);
        String notReady = CardAiClient.checkReady(cfg);
        if (notReady != null) {
            exStatusText.setText("⚠ " + notReady);
            return;
        }
        String freeStr = exFreeInput.getText() == null ? "" : exFreeInput.getText().toString();
        String reqFree = exReqFreeInput.getText() == null ? "" : exReqFreeInput.getText().toString();
        String moodFree = exMoodFreeInput.getText() == null ? "" : exMoodFreeInput.getText().toString();
        final CardAiHelper.PromptPlan plan = CardAiHelper.buildExpandPlan(
                ctx, host.model(), exSource, freeStr, exKeepBook, exCount,
                exReqIds, reqFree, exMoodId, moodFree, exFormatId);

        exRunning = true;
        exPreview = null;
        exRaw = "";
        exRunBtn.setText("⏳ 扩写生成中…");
        exRunBtn.setEnabled(false);
        exCopyRawBtn.setVisibility(View.GONE);
        exStatusText.setText("正在请求 " + cfg.provider + " · " + cfg.model + " 生成 " + plan.count + " 条世界书…");
        rebuildExpandPreview();

        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final String raw = CardAiClient.chatRaw(ctx, plan.system, plan.user, 2048);
                    final List<JSONObject> parsed = CardAiHelper.parseExpandEntries(raw);
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            exRunning = false;
                            exRunBtn.setText("✨ 开始扩写");
                            exRunBtn.setEnabled(true);
                            exRaw = raw;
                            exPreview = parsed;
                            exCopyRawBtn.setVisibility(View.VISIBLE);
                            String extra = parsed.size() != plan.count
                                    ? ("（请求 " + plan.count + " 条，模型返回 " + parsed.size() + " 条）") : "";
                            exStatusText.setText("✅ 已生成 " + parsed.size() + " 条世界书预览" + extra + "，确认后点击加入。");
                            rebuildExpandPreview();
                        }
                    });
                } catch (final Exception e) {
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            exRunning = false;
                            exRunBtn.setText("✨ 开始扩写");
                            exRunBtn.setEnabled(true);
                            exCopyRawBtn.setVisibility(exRaw != null && !exRaw.isEmpty() ? View.VISIBLE : View.GONE);
                            exStatusText.setText("❌ 扩写失败：" + (e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName()));
                        }
                    });
                }
            }
        }, "ys-cardm3-expand");
        t.setDaemon(true);
        t.start();
    }

    private void rebuildExpandPreview() {
        exPreviewWrap.removeAllViews();
        if (exPreview == null || exPreview.isEmpty()) {
            exHeaderBadge.setVisibility(View.GONE);
            return;
        }
        exHeaderBadge.setText("待加入 " + exPreview.size() + " 条");
        exHeaderBadge.setVisibility(View.VISIBLE);

        exPreviewWrap.addView(M3E.label(ctx, "生成结果预览（尚未加入世界书）"), M3E.lpMatchWrap(4, 8, ctx));
        for (int i = 0; i < exPreview.size(); i++) {
            JSONObject e = exPreview.get(i);
            exPreviewWrap.addView(buildPreviewEntryCard(i + 1, e), M3E.lpMatchWrap(0, 8, ctx));
        }

        LinearLayout btns = new LinearLayout(ctx);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        btns.addView(M3E.filledBtn(ctx, "✅ 全部加入世界书 (" + exPreview.size() + ")", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (exPreview == null || exPreview.isEmpty()) return;
                JSONArray arr = host.model().getArray("bookEntries");
                int added = exPreview.size();
                for (int i = 0; i < added; i++) {
                    arr.put(exPreview.get(i));
                }
                exPreview = null;
                exRaw = "";
                host.model().markDirty();
                host.flushNow();
                exStatusText.setText("✅ 已将 " + added + " 条新条目加入世界书（现有 " + arr.length() + " 条）。");
                exCopyRawBtn.setVisibility(View.GONE);
                rebuildExpandPreview();
                rebuildEntryList();
                host.toast("✅ 已加入 " + added + " 条世界书条目");
            }
        }), M3E.lpWeight(1f, 8, ctx));
        btns.addView(M3E.dangerBtn(ctx, "丢弃", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                exPreview = null;
                exRaw = "";
                exCopyRawBtn.setVisibility(View.GONE);
                exStatusText.setText("已舍弃本次扩写结果。");
                rebuildExpandPreview();
            }
        }), M3E.lpWrapWrap(0, ctx));
        exPreviewWrap.addView(btns, M3E.lpMatchWrap(4, 0, ctx));
    }

    private LinearLayout buildPreviewEntryCard(int num, JSONObject e) {
        LinearLayout card = M3E.surfaceCard(ctx);
        String comment = e.optString("comment", "").trim();
        String keys = CardAiHelper.joinArrayWith(e.optJSONArray("keys"), "、");
        String content = e.optString("content", "").trim();
        int pos = e.optInt("position", 0);
        String meta = "#" + num + " · " + CardAiHelper.posLabel(pos)
                + (pos == 4 ? (" 深度 " + e.optInt("depth", 4)) : "")
                + " · 顺序 " + e.optInt("order", 100)
                + (e.optBoolean("constant", false) ? " · 常驻" : "");
        card.addView(M3E.caption(ctx, meta));
        card.addView(M3E.text(ctx, comment.isEmpty() ? ("未命名条目 #" + num) : comment,
                15f, R.color.m3e_on_surface, true), M3E.lpMatchWrap(2, 2, ctx));
        if (!keys.isEmpty()) {
            card.addView(M3E.text(ctx, "🔑 " + keys, 12.5f, R.color.m3e_primary, false),
                    M3E.lpMatchWrap(0, 4, ctx));
        }
        String bodyPreview = content.length() > 360 ? content.substring(0, 360) + "…" : content;
        card.addView(M3E.body(ctx, bodyPreview), M3E.lpMatchWrap(2, 0, ctx));
        return card;
    }

    // ---- Entry Editor View (with Single-Entry AI Rewrite Card) ----

    private ScrollView buildEditorView() {
        LinearLayout root = new LinearLayout(ctx);

        // Top back bar
        LinearLayout topBar = new LinearLayout(ctx);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.addView(M3E.tonalBtn(ctx, "← 返回列表", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closeEntryEditor();
            }
        }), M3E.lpWrapWrap(12, ctx));
        edHeaderTitle = M3E.headline(ctx, "编辑条目");
        topBar.addView(edHeaderTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(topBar, M3E.lpMatchWrap(4, 12, ctx));

        // ---- Single-Entry AI Rewrite Card ----
        root.addView(buildEntryRewriteAiCard(), M3E.lpMatchWrap(0, 12, ctx));

        // Card 1: Core info & toggles
        LinearLayout c1 = M3E.surfaceCard(ctx);
        c1.addView(M3E.sectionKicker(ctx, "ENTRY · 条目属性"));
        edComment = M3E.addLabeledField(ctx, c1, "备注 / 标题（comment）", "用于识别这条设定", 1, false,
                new M3E.TextChangeListener() {
                    @Override
                    public void onChanged(String value) {
                        putEntryField("comment", value);
                        edHeaderTitle.setText(value.trim().isEmpty() ? ("条目 #" + (editingIndex + 1)) : value.trim());
                    }
                });

        swEnabled = M3E.addSwitchRow(ctx, c1, "启用此条目", "关闭后不会参与扫描激活", new M3E.SwitchChangeListener() {
            @Override
            public void onChanged(boolean checked) {
                putEntryField("enabled", checked);
            }
        });
        swConstant = M3E.addSwitchRow(ctx, c1, "常驻生效（constant）", "蓝灯：无需匹配关键词始终注入", new M3E.SwitchChangeListener() {
            @Override
            public void onChanged(boolean checked) {
                putEntryField("constant", checked);
            }
        });
        swSelective = M3E.addSwitchRow(ctx, c1, "启用副关键词逻辑（selective）", "绿灯条目开启副关键词联合匹配", new M3E.SwitchChangeListener() {
            @Override
            public void onChanged(boolean checked) {
                putEntryField("selective", checked);
            }
        });
        swUseRegex = M3E.addSwitchRow(ctx, c1, "关键词正则（useRegex）", "V3 兼容开关，原样导出", new M3E.SwitchChangeListener() {
            @Override
            public void onChanged(boolean checked) {
                putEntryField("useRegex", checked);
            }
        });

        edKeys = M3E.addLabeledField(ctx, c1, "主关键词（keys，逗号分隔）", "角色名, 地名, 专有名词", 2, false,
                new M3E.TextChangeListener() {
                    @Override
                    public void onChanged(String value) {
                        putEntryField("keys", CardModel.splitCsv(value));
                    }
                });
        edSecKeys = M3E.addLabeledField(ctx, c1, "副关键词（secondaryKeys，逗号分隔）", "可选", 2, false,
                new M3E.TextChangeListener() {
                    @Override
                    public void onChanged(String value) {
                        putEntryField("secondaryKeys", CardModel.splitCsv(value));
                    }
                });

        c1.addView(M3E.label(ctx, "副关键词逻辑（selectiveLogic）"), M3E.lpMatchWrap(10, 6, ctx));
        LinearLayout logicRow = new LinearLayout(ctx);
        for (int i = 0; i < 4; i++) {
            final int lv = i;
            TextView ch = M3E.chip(ctx, LOGIC_LABELS[i], false, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    putEntryField("selectiveLogic", lv);
                    updateEditorChips();
                }
            });
            logicChips[i] = ch;
            logicRow.addView(ch, M3E.lpWrapWrap(8, ctx));
        }
        c1.addView(M3E.chipBar(ctx, logicRow), M3E.lpMatchWrap(0, 4, ctx));
        root.addView(c1, M3E.lpMatchWrap(0, 12, ctx));

        // Card 2: Insertion & Priority
        LinearLayout c2 = M3E.surfaceCard(ctx);
        c2.addView(M3E.sectionKicker(ctx, "PLACEMENT · 插入位置与排序"));

        c2.addView(M3E.label(ctx, "插入位置（position）"), M3E.lpMatchWrap(8, 6, ctx));
        LinearLayout posRow = new LinearLayout(ctx);
        for (int i = 0; i < 3; i++) {
            final int pv = POS_VALUES[i];
            TextView ch = M3E.chip(ctx, POS_LABELS[i], false, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    putEntryField("position", pv);
                    updateEditorChips();
                }
            });
            posChips[i] = ch;
            posRow.addView(ch, M3E.lpWrapWrap(8, ctx));
        }
        c2.addView(M3E.chipBar(ctx, posRow), M3E.lpMatchWrap(0, 4, ctx));
        posOtherNote = M3E.caption(ctx, "");
        posOtherNote.setVisibility(View.GONE);
        c2.addView(posOtherNote, M3E.lpMatchWrap(2, 4, ctx));

        LinearLayout numRow = new LinearLayout(ctx);
        numRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout colA = new LinearLayout(ctx);
        colA.setOrientation(LinearLayout.VERTICAL);
        edOrder = M3E.addLabeledField(ctx, colA, "顺序（order）", "100", 1, true,
                new M3E.TextChangeListener() {
                    @Override
                    public void onChanged(String value) {
                        try { putEntryField("order", Integer.parseInt(value.trim())); } catch (Exception ignored) { }
                    }
                });
        numRow.addView(colA, M3E.lpWeight(1f, 8, ctx));

        LinearLayout colB = new LinearLayout(ctx);
        colB.setOrientation(LinearLayout.VERTICAL);
        edDepth = M3E.addLabeledField(ctx, colB, "深度（depth）", "4", 1, true,
                new M3E.TextChangeListener() {
                    @Override
                    public void onChanged(String value) {
                        try {
                            int d = Math.max(0, Math.min(999, Integer.parseInt(value.trim())));
                            putEntryField("depth", d);
                        } catch (Exception ignored) { }
                    }
                });
        numRow.addView(colB, M3E.lpWeight(1f, 8, ctx));

        LinearLayout colC = new LinearLayout(ctx);
        colC.setOrientation(LinearLayout.VERTICAL);
        edProb = M3E.addLabeledField(ctx, colC, "概率（%）", "100", 1, true,
                new M3E.TextChangeListener() {
                    @Override
                    public void onChanged(String value) {
                        try {
                            int p = Math.max(0, Math.min(100, Integer.parseInt(value.trim())));
                            putEntryField("probability", p);
                        } catch (Exception ignored) { }
                    }
                });
        numRow.addView(colC, M3E.lpWeight(1f, 0, ctx));
        c2.addView(numRow, M3E.lpMatchWrap(4, 4, ctx));

        c2.addView(M3E.label(ctx, "深度角色（role）"), M3E.lpMatchWrap(8, 6, ctx));
        LinearLayout roleRow = new LinearLayout(ctx);
        for (int i = 0; i < 3; i++) {
            final int rv = i;
            TextView ch = M3E.chip(ctx, ROLE_LABELS[i], false, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    putEntryField("role", rv);
                    updateEditorChips();
                }
            });
            roleChips[i] = ch;
            roleRow.addView(ch, M3E.lpWrapWrap(8, ctx));
        }
        c2.addView(M3E.chipBar(ctx, roleRow), M3E.lpMatchWrap(0, 6, ctx));

        edGroup = M3E.addLabeledField(ctx, c2, "包含分组（group）", "可选，同组条目互斥抽选", 1, false,
                new M3E.TextChangeListener() {
                    @Override
                    public void onChanged(String value) {
                        putEntryField("group", value);
                        refreshEntryRewriteScopeUi();
                    }
                });
        c2.addView(M3E.caption(ctx, "注：其余高级字段（sticky / cooldown / delay / scanDepth / characterFilter / triggers 等）保持原样无损保存。"),
                M3E.lpMatchWrap(6, 0, ctx));
        root.addView(c2, M3E.lpMatchWrap(0, 12, ctx));

        // Card 3: Content
        LinearLayout c3 = M3E.surfaceCard(ctx);
        c3.addView(M3E.sectionKicker(ctx, "CONTENT · 设定正文"));
        edContent = M3E.addLabeledField(ctx, c3, "条目正文（content）", "写入要注入上下文的设定内容…", 8, false,
                new M3E.TextChangeListener() {
                    @Override
                    public void onChanged(String value) {
                        putEntryField("content", value);
                    }
                });
        root.addView(c3, M3E.lpMatchWrap(0, 12, ctx));

        // Footer actions
        LinearLayout foot = new LinearLayout(ctx);
        foot.setOrientation(LinearLayout.HORIZONTAL);
        foot.addView(M3E.filledBtn(ctx, "完成并返回列表", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closeEntryEditor();
            }
        }), M3E.lpWeight(1f, 8, ctx));
        foot.addView(M3E.dangerBtn(ctx, "删除条目", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmDelete(editingIndex);
            }
        }), M3E.lpWrapWrap(0, ctx));
        root.addView(foot, M3E.lpMatchWrap(0, 12, ctx));

        return M3E.scrollPage(ctx, root);
    }

    private LinearLayout buildEntryRewriteAiCard() {
        LinearLayout card = M3E.secondaryCard(ctx);
        LinearLayout head = new LinearLayout(ctx);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout hTxt = new LinearLayout(ctx);
        hTxt.setOrientation(LinearLayout.VERTICAL);
        hTxt.addView(M3E.sectionKicker(ctx, "AI REWRITE · 单条改写"));
        LinearLayout titleRow = new LinearLayout(ctx);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        titleRow.addView(M3E.headline(ctx, "✍ AI 单条改写"), M3E.lpWrapWrap(8, ctx));
        enHeaderBadge = M3E.badge(ctx, "待应用", R.drawable.m3e_btn_filled, R.color.m3e_on_primary);
        enHeaderBadge.setVisibility(View.GONE);
        titleRow.addView(enHeaderBadge, M3E.lpWrapWrap(0, ctx));
        hTxt.addView(titleRow, M3E.lpMatchWrap(2, 0, ctx));
        head.addView(hTxt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        enToggleBtn = M3E.outlinedBtn(ctx, "展开 ▾", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                enOpen = !enOpen;
                enBody.setVisibility(enOpen ? View.VISIBLE : View.GONE);
                enToggleBtn.setText(enOpen ? "收起 ▴" : "展开 ▾");
                if (enOpen) {
                    refreshEntryRewritePanel();
                    M3E.springIn(enBody);
                }
            }
        });
        enToggleBtn.setPadding(M3E.dp(ctx, 14), M3E.dp(ctx, 8), M3E.dp(ctx, 14), M3E.dp(ctx, 8));
        head.addView(enToggleBtn, M3E.lpWrapWrap(0, ctx));
        card.addView(head, M3E.lpMatchWrap(0, 0, ctx));

        enBody = new LinearLayout(ctx);
        enBody.setOrientation(LinearLayout.VERTICAL);
        enBody.setVisibility(View.GONE);

        enApiSummary = M3E.caption(ctx, "");
        enBody.addView(enApiSummary, M3E.lpMatchWrap(10, 4, ctx));

        enRefSwitch = M3E.addSwitchRow(ctx, enBody, "参考其他世界书条目", "避免改写结果与其余条目冲突或重复",
                new M3E.SwitchChangeListener() {
                    @Override
                    public void onChanged(boolean checked) {
                        enRef = checked;
                        refreshEntryRewriteScopeUi();
                    }
                });
        M3E.setCheckedQuiet(enRefSwitch, enRef);

        enRefCountText = M3E.caption(ctx, "");
        enBody.addView(enRefCountText, M3E.lpMatchWrap(0, 4, ctx));

        enScopeRow = new LinearLayout(ctx);
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            TextView ch = M3E.chip(ctx, SCOPE_LABELS[i], SCOPE_IDS[i].equals(enRefScope), new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    enRefScope = SCOPE_IDS[idx];
                    refreshEntryRewriteScopeUi();
                }
            });
            enScopeChips[i] = ch;
            enScopeRow.addView(ch, M3E.lpWrapWrap(8, ctx));
        }
        enBody.addView(M3E.chipBar(ctx, enScopeRow), M3E.lpMatchWrap(0, 6, ctx));

        enBody.addView(M3E.label(ctx, "改写要求（可多选）"), M3E.lpMatchWrap(6, 6, ctx));
        enReqRow = new LinearLayout(ctx);
        enBody.addView(M3E.chipBar(ctx, enReqRow), M3E.lpMatchWrap(0, 4, ctx));

        enReqFreeInput = M3E.addLabeledField(ctx, enBody, "额外要求（可选）", "例：保留核心设定，补足环境感官描写", 2, false, null);

        enBody.addView(M3E.label(ctx, "氛围风格"), M3E.lpMatchWrap(8, 6, ctx));
        enMoodRow = new LinearLayout(ctx);
        enBody.addView(M3E.chipBar(ctx, enMoodRow), M3E.lpMatchWrap(0, 4, ctx));

        enMoodFreeInput = M3E.field(ctx, "自定义氛围描述", 1, false);
        enMoodFreeInput.setVisibility(View.GONE);
        enBody.addView(enMoodFreeInput, M3E.lpMatchWrap(4, 4, ctx));

        enBody.addView(M3E.label(ctx, "正文格式"), M3E.lpMatchWrap(8, 6, ctx));
        enFmtRow = new LinearLayout(ctx);
        enBody.addView(M3E.chipBar(ctx, enFmtRow), M3E.lpMatchWrap(0, 6, ctx));

        enKeepMetaSwitch = M3E.addSwitchRow(ctx, enBody, "仅修改正文，保留原有关键词、位置、深度与顺序",
                "关闭后将同步更新模型返回的备注、关键词与位置参数", new M3E.SwitchChangeListener() {
                    @Override
                    public void onChanged(boolean checked) {
                        enKeepMeta = checked;
                        rebuildEntryRewritePreview();
                    }
                });
        M3E.setCheckedQuiet(enKeepMetaSwitch, enKeepMeta);

        LinearLayout runRow = new LinearLayout(ctx);
        runRow.setOrientation(LinearLayout.HORIZONTAL);
        enRunBtn = M3E.filledBtn(ctx, "✨ 执行改写", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                runEntryRewriteAi();
            }
        });
        runRow.addView(enRunBtn, M3E.lpWeight(1f, 8, ctx));
        enCopyRawBtn = M3E.outlinedBtn(ctx, "📋 复制原始回复", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                CardAiHelper.copyToClipboard(ctx, "Entry Rewrite Raw", enRaw);
                host.toast("已复制原始回复（" + enRaw.length() + " 字）");
            }
        });
        enCopyRawBtn.setVisibility(View.GONE);
        runRow.addView(enCopyRawBtn, M3E.lpWrapWrap(0, ctx));
        enBody.addView(runRow, M3E.lpMatchWrap(8, 6, ctx));

        enStatusText = M3E.caption(ctx, "");
        enBody.addView(enStatusText, M3E.lpMatchWrap(2, 4, ctx));

        enPreviewWrap = new LinearLayout(ctx);
        enPreviewWrap.setOrientation(LinearLayout.VERTICAL);
        enBody.addView(enPreviewWrap, M3E.lpMatchWrap(4, 0, ctx));

        card.addView(enBody, M3E.lpMatchWrap(0, 0, ctx));
        return card;
    }

    private void refreshEntryRewriteScopeUi() {
        JSONObject cur = currentEntry();
        String grp = cur != null ? cur.optString("group", "").trim() : "";
        boolean hasGroup = !grp.isEmpty();
        if (!hasGroup && "same".equals(enRefScope)) enRefScope = "on";
        enScopeChips[2].setVisibility(hasGroup ? View.VISIBLE : View.GONE);
        enScopeRow.setVisibility(enRef ? View.VISIBLE : View.GONE);
        for (int i = 0; i < 3; i++) {
            M3E.styleChip(ctx, enScopeChips[i], SCOPE_IDS[i].equals(enRefScope));
        }
        if (enRef && cur != null) {
            int n = CardAiHelper.countEntryRefs(host.model(), cur, enRefScope);
            enRefCountText.setText("将参考其他 " + n + " 条世界书条目");
        } else {
            enRefCountText.setText("当前未参考其他条目");
        }
    }

    private void refreshEntryRewritePanel() {
        CardAiClient.Config cfg = CardAiClient.resolveConfig(ctx);
        String modelShow = (cfg.model == null || cfg.model.isEmpty()) ? "未选模型" : cfg.model;
        enApiSummary.setText("当前接口：" + cfg.sourceLabel + " · " + cfg.provider + " · " + modelShow);
        refreshEntryRewriteScopeUi();
        rebuildReqChips(enReqRow, enReqIds);
        rebuildMoodChips(enMoodRow, enMoodId, enMoodFreeInput, false);
        rebuildFormatChips(enFmtRow, enFormatId, false);
        boolean sameRaw = enRunEntryId.equals(editingEntryId) && enRaw != null && !enRaw.isEmpty();
        enCopyRawBtn.setVisibility(sameRaw ? View.VISIBLE : View.GONE);
        rebuildEntryRewritePreview();
    }

    private void runEntryRewriteAi() {
        if (enRunning) return;
        final JSONObject target = currentEntry();
        if (target == null) return;
        final String targetId = target.optString("id", "");

        CardAiClient.Config cfg = CardAiClient.resolveConfig(ctx);
        String notReady = CardAiClient.checkReady(cfg);
        if (notReady != null) {
            enStatusText.setText("⚠ " + notReady);
            return;
        }
        String reqFree = enReqFreeInput.getText() == null ? "" : enReqFreeInput.getText().toString();
        String moodFree = enMoodFreeInput.getText() == null ? "" : enMoodFreeInput.getText().toString();
        final CardAiHelper.PromptPlan plan = CardAiHelper.buildEntryRewritePlan(
                ctx, host.model(), target, enRef, enRefScope, enKeepMeta,
                enReqIds, reqFree, enMoodId, moodFree, enFormatId);

        enRunning = true;
        enRunEntryId = targetId;
        enPreviewEntryId = "";
        enPreviewEntry = null;
        enRaw = "";
        enRunBtn.setText("⏳ 改写中…");
        enRunBtn.setEnabled(false);
        enCopyRawBtn.setVisibility(View.GONE);
        enStatusText.setText("正在请求 " + cfg.provider + " · " + cfg.model + " 改写本条目…");
        rebuildEntryRewritePreview();

        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final String raw = CardAiClient.chatRaw(ctx, plan.system, plan.user, 2048);
                    final JSONObject one = CardAiHelper.parseSingleEntry(raw);
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            enRunning = false;
                            enRunBtn.setText("✨ 执行改写");
                            enRunBtn.setEnabled(true);
                            enRaw = raw;
                            enPreviewEntryId = targetId;
                            enPreviewEntry = one;
                            if (targetId.equals(editingEntryId)) {
                                enCopyRawBtn.setVisibility(View.VISIBLE);
                                enStatusText.setText("✅ 改写结果已生成，请预览后决定替换本条或追加为新条目。");
                                rebuildEntryRewritePreview();
                            }
                        }
                    });
                } catch (final Exception e) {
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            enRunning = false;
                            enRunBtn.setText("✨ 执行改写");
                            enRunBtn.setEnabled(true);
                            enStatusText.setText("❌ 改写失败：" + (e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName()));
                        }
                    });
                }
            }
        }, "ys-cardm3-rewrite");
        t.setDaemon(true);
        t.start();
    }

    private void rebuildEntryRewritePreview() {
        enPreviewWrap.removeAllViews();
        JSONObject cur = currentEntry();
        boolean hasMatch = cur != null && enPreviewEntry != null
                && !editingEntryId.isEmpty() && editingEntryId.equals(enPreviewEntryId);
        enHeaderBadge.setVisibility(hasMatch ? View.VISIBLE : View.GONE);
        if (!hasMatch) return;

        int oldLen = cur.optString("content", "").length();
        int newLen = enPreviewEntry.optString("content", "").length();
        enPreviewWrap.addView(M3E.caption(ctx, "正文 " + oldLen + " 字 → " + newLen + " 字 · "
                + (enKeepMeta ? "应用时仅替换正文" : "应用时同步更新备注、关键词与位置")),
                M3E.lpMatchWrap(4, 6, ctx));
        enPreviewWrap.addView(buildPreviewEntryCard(1, enPreviewEntry), M3E.lpMatchWrap(0, 8, ctx));

        LinearLayout btns = new LinearLayout(ctx);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        btns.addView(M3E.filledBtn(ctx, "✅ 替换本条", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                applyEntryRewrite(false);
            }
        }), M3E.lpWeight(1f, 6, ctx));
        btns.addView(M3E.tonalBtn(ctx, "➕ 追加新条", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                applyEntryRewrite(true);
            }
        }), M3E.lpWeight(1f, 6, ctx));
        btns.addView(M3E.dangerBtn(ctx, "丢弃", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                enPreviewEntry = null;
                enPreviewEntryId = "";
                enRaw = "";
                enCopyRawBtn.setVisibility(View.GONE);
                enStatusText.setText("已舍弃本次改写结果。");
                rebuildEntryRewritePreview();
            }
        }), M3E.lpWrapWrap(0, ctx));
        enPreviewWrap.addView(btns, M3E.lpMatchWrap(2, 0, ctx));
    }

    private void applyEntryRewrite(boolean appendNew) {
        JSONObject cur = currentEntry();
        if (cur == null || enPreviewEntry == null || !editingEntryId.equals(enPreviewEntryId)) return;
        try {
            if (appendNew) {
                JSONObject copy = new JSONObject(enPreviewEntry.toString());
                copy.put("id", UUID.randomUUID().toString());
                JSONArray oldArr = host.model().getArray("bookEntries");
                JSONArray next = new JSONArray();
                int insertAt = editingIndex + 1;
                for (int i = 0; i < oldArr.length(); i++) {
                    next.put(oldArr.get(i));
                    if (i == editingIndex) next.put(copy);
                }
                host.model().card().put("bookEntries", next);
                host.model().markDirty();
                host.flushNow();
                enPreviewEntry = null;
                enPreviewEntryId = "";
                enRaw = "";
                openEntryEditor(insertAt);
                host.toast("✅ 已在下一位追加新条目并打开");
            } else {
                cur.put("content", enPreviewEntry.optString("content", ""));
                if (!enKeepMeta) {
                    String nc = enPreviewEntry.optString("comment", "").trim();
                    if (!nc.isEmpty()) cur.put("comment", nc);
                    JSONArray nk = enPreviewEntry.optJSONArray("keys");
                    if (nk != null && nk.length() > 0) cur.put("keys", new JSONArray(nk.toString()));
                    JSONArray nsk = enPreviewEntry.optJSONArray("secondaryKeys");
                    if (nsk != null && nsk.length() > 0) cur.put("secondaryKeys", new JSONArray(nsk.toString()));
                    cur.put("constant", enPreviewEntry.optBoolean("constant", false));
                    cur.put("position", enPreviewEntry.optInt("position", 0));
                    cur.put("depth", enPreviewEntry.optInt("depth", 4));
                    cur.put("order", enPreviewEntry.optInt("order", 100));
                }
                host.model().markDirty();
                host.flushNow();
                enPreviewEntry = null;
                enPreviewEntryId = "";
                enRaw = "";
                enStatusText.setText("✅ 本条目已更新（" + cur.optString("content", "").length() + " 字）。");
                openEntryEditor(editingIndex);
                host.toast("✅ 已替换本条目内容");
            }
        } catch (Exception ignored) { }
    }

    // ---- Shared Chip Builders (Requirements / Mood / Format) ----

    private void rebuildReqChips(final LinearLayout row, final List<String> selected) {
        row.removeAllViews();
        final List<CardAiHelper.Preset> list = CardAiHelper.loadReqPresets(ctx);
        for (int i = 0; i < list.size(); i++) {
            final CardAiHelper.Preset p = list.get(i);
            final boolean on = selected.contains(p.id);
            final TextView ch = M3E.chip(ctx, p.label, on, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (selected.contains(p.id)) selected.remove(p.id);
                    else selected.add(p.id);
                    M3E.styleChip(ctx, (TextView) v, selected.contains(p.id));
                }
            });
            row.addView(ch, M3E.lpWrapWrap(8, ctx));
        }
    }

    private void rebuildMoodChips(final LinearLayout row, final String currentId,
                                  final EditText freeInput, final boolean isExpand) {
        row.removeAllViews();
        List<CardAiHelper.Preset> list = CardAiHelper.loadMoodPresets(ctx);
        list.add(new CardAiHelper.Preset("free", "自由填写", ""));
        for (int i = 0; i < list.size(); i++) {
            final CardAiHelper.Preset p = list.get(i);
            TextView ch = M3E.chip(ctx, p.label, p.id.equals(currentId), new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (isExpand) exMoodId = p.id;
                    else enMoodId = p.id;
                    freeInput.setVisibility("free".equals(p.id) ? View.VISIBLE : View.GONE);
                    rebuildMoodChips(row, p.id, freeInput, isExpand);
                }
            });
            row.addView(ch, M3E.lpWrapWrap(8, ctx));
        }
        freeInput.setVisibility("free".equals(currentId) ? View.VISIBLE : View.GONE);
    }

    private void rebuildFormatChips(final LinearLayout row, final String currentId, final boolean isExpand) {
        row.removeAllViews();
        List<CardAiHelper.Preset> list = CardAiHelper.loadFormatPresets(ctx);
        for (int i = 0; i < list.size(); i++) {
            final CardAiHelper.Preset p = list.get(i);
            TextView ch = M3E.chip(ctx, p.label, p.id.equals(currentId), new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (isExpand) exFormatId = p.id;
                    else enFormatId = p.id;
                    rebuildFormatChips(row, p.id, isExpand);
                }
            });
            row.addView(ch, M3E.lpWrapWrap(8, ctx));
        }
    }

    // ---- Entry CRUD helpers ----

    private JSONObject currentEntry() {
        JSONArray arr = host.model().getArray("bookEntries");
        if (editingIndex < 0 || editingIndex >= arr.length()) return null;
        return arr.optJSONObject(editingIndex);
    }

    private void putEntryField(String key, Object val) {
        JSONObject e = currentEntry();
        if (e == null) return;
        try {
            e.put(key, val);
            host.model().markDirty();
            host.scheduleSave();
        } catch (JSONException ignored) { }
    }

    private void openEntryEditor(int index) {
        JSONArray arr = host.model().getArray("bookEntries");
        if (index < 0 || index >= arr.length()) return;
        editingIndex = index;
        JSONObject e = arr.optJSONObject(index);
        if (e == null) return;
        editingEntryId = e.optString("id", "");

        String title = e.optString("comment", "").trim();
        edHeaderTitle.setText(title.isEmpty() ? ("条目 #" + (index + 1)) : title);
        M3E.setTextQuiet(edComment, e.optString("comment", ""));
        M3E.setCheckedQuiet(swEnabled, e.optBoolean("enabled", true));
        M3E.setCheckedQuiet(swConstant, e.optBoolean("constant", false));
        M3E.setCheckedQuiet(swSelective, e.optBoolean("selective", true));
        M3E.setCheckedQuiet(swUseRegex, e.optBoolean("useRegex", false));
        M3E.setTextQuiet(edKeys, CardModel.joinCsv(e.optJSONArray("keys")));
        M3E.setTextQuiet(edSecKeys, CardModel.joinCsv(e.optJSONArray("secondaryKeys")));
        M3E.setTextQuiet(edOrder, String.valueOf(e.optInt("order", 100)));
        M3E.setTextQuiet(edDepth, String.valueOf(e.optInt("depth", 4)));
        M3E.setTextQuiet(edProb, String.valueOf(e.optInt("probability", 100)));
        M3E.setTextQuiet(edGroup, e.optString("group", ""));
        M3E.setTextQuiet(edContent, e.optString("content", ""));
        updateEditorChips();
        refreshEntryRewritePanel();

        listScroll.setVisibility(View.GONE);
        editorScroll.setVisibility(View.VISIBLE);
        editorScroll.scrollTo(0, 0);
        M3E.springIn(editorScroll);
    }

    private void closeEntryEditor() {
        editingIndex = -1;
        editingEntryId = "";
        editorScroll.setVisibility(View.GONE);
        listScroll.setVisibility(View.VISIBLE);
        rebuildEntryList();
        host.flushNow();
        host.refreshHeader();
    }

    private void updateEditorChips() {
        JSONObject e = currentEntry();
        if (e == null) return;
        int pos = e.optInt("position", 0);
        boolean matchedPos = false;
        for (int i = 0; i < 3; i++) {
            boolean on = POS_VALUES[i] == pos;
            if (on) matchedPos = true;
            M3E.styleChip(ctx, posChips[i], on);
        }
        if (!matchedPos) {
            posOtherNote.setText("当前保留原始扩展位置 position=" + pos + "（点击上方芯片可覆盖）");
            posOtherNote.setVisibility(View.VISIBLE);
        } else {
            posOtherNote.setVisibility(View.GONE);
        }

        int logic = e.optInt("selectiveLogic", 0);
        for (int i = 0; i < 4; i++) {
            M3E.styleChip(ctx, logicChips[i], i == logic);
        }

        int role = e.optInt("role", 0);
        for (int i = 0; i < 3; i++) {
            M3E.styleChip(ctx, roleChips[i], i == role);
        }
    }

    private void rebuildEntryList() {
        listContainer.removeAllViews();
        JSONArray arr = host.model().getArray("bookEntries");
        int total = arr.length();
        int shown = 0;

        for (int i = 0; i < total; i++) {
            JSONObject e = arr.optJSONObject(i);
            if (e == null) continue;
            boolean enabled = e.optBoolean("enabled", true);
            boolean constant = e.optBoolean("constant", false);

            if (filterMode == 1 && !enabled) continue;
            if (filterMode == 2 && !constant) continue;
            if (filterMode == 3 && enabled) continue;

            String comment = e.optString("comment", "");
            String keysStr = CardModel.joinCsv(e.optJSONArray("keys"));
            String content = e.optString("content", "");
            if (!searchQuery.isEmpty()) {
                String hay = (comment + "\n" + keysStr + "\n" + content).toLowerCase(Locale.ROOT);
                if (!hay.contains(searchQuery)) continue;
            }
            shown++;
            listContainer.addView(buildEntryCard(i, e), M3E.lpMatchWrap(0, 10, ctx));
        }

        listCountLabel.setText(shown == total ? ("共 " + total + " 条") : ("显示 " + shown + " / " + total + " 条"));

        if (shown == 0) {
            LinearLayout empty = M3E.tonalCard(ctx);
            empty.setGravity(Gravity.CENTER);
            empty.addView(M3E.headline(ctx, total == 0 ? "暂无世界书条目" : "未找到匹配条目"));
            empty.addView(M3E.caption(ctx, total == 0 ? "点击右上角「+ 新建条目」或上方「✨ AI 批量扩写」开始创作。" : "请尝试清空搜索关键词或切换筛选条件。"),
                    M3E.lpWrapWrap(0, ctx));
            listContainer.addView(empty, M3E.lpMatchWrap(4, 8, ctx));
        }
    }

    private View buildEntryCard(final int index, JSONObject e) {
        LinearLayout card = M3E.surfaceCard(ctx);
        boolean enabled = e.optBoolean("enabled", true);
        boolean constant = e.optBoolean("constant", false);
        int order = e.optInt("order", 100);
        String comment = e.optString("comment", "").trim();
        String keys = CardModel.joinCsv(e.optJSONArray("keys"));
        String content = e.optString("content", "").trim().replace('\n', ' ');
        if (content.length() > 72) content = content.substring(0, 72) + "…";

        LinearLayout top = new LinearLayout(ctx);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        String statusLabel = !enabled ? "停用" : (constant ? "蓝灯·常驻" : "绿灯·关键词");
        int statusBg = !enabled ? R.drawable.m3e_btn_danger
                : (constant ? R.drawable.m3e_btn_tonal : R.drawable.m3e_btn_filled);
        int statusColor = !enabled ? R.color.m3e_on_error_container
                : (constant ? R.color.m3e_on_secondary_container : R.color.m3e_on_primary);
        top.addView(M3E.badge(ctx, statusLabel, statusBg, statusColor), M3E.lpWrapWrap(8, ctx));
        top.addView(M3E.caption(ctx, "顺序 " + order), M3E.lpWrapWrap(0, ctx));
        card.addView(top, M3E.lpMatchWrap(0, 8, ctx));

        card.addView(M3E.text(ctx, comment.isEmpty() ? ("未命名条目 #" + (index + 1)) : comment,
                16f, R.color.m3e_on_surface, true));
        if (!keys.isEmpty()) {
            card.addView(M3E.text(ctx, "🔑 " + keys, 12.5f, R.color.m3e_primary, false),
                    M3E.lpMatchWrap(4, 0, ctx));
        }
        if (!content.isEmpty()) {
            card.addView(M3E.caption(ctx, content), M3E.lpMatchWrap(4, 0, ctx));
        }

        LinearLayout btns = new LinearLayout(ctx);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        btns.addView(M3E.tonalBtn(ctx, "编辑 / AI改写", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openEntryEditor(index);
            }
        }), M3E.lpWeight(1f, 8, ctx));
        btns.addView(M3E.outlinedBtn(ctx, "复制", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                duplicateEntry(index);
            }
        }), M3E.lpWrapWrap(8, ctx));
        btns.addView(M3E.dangerBtn(ctx, "删除", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmDelete(index);
            }
        }), M3E.lpWrapWrap(0, ctx));
        card.addView(btns, M3E.lpMatchWrap(12, 0, ctx));

        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openEntryEditor(index);
            }
        });
        return card;
    }

    private void duplicateEntry(int index) {
        JSONArray arr = host.model().getArray("bookEntries");
        JSONObject orig = arr.optJSONObject(index);
        if (orig == null) return;
        try {
            JSONObject copy = new JSONObject(orig.toString());
            copy.put("id", UUID.randomUUID().toString());
            String c = copy.optString("comment", "");
            copy.put("comment", c.isEmpty() ? "副本" : (c + " (副本)"));
            arr.put(copy);
            host.model().markDirty();
            host.scheduleSave();
            rebuildEntryList();
            host.toast("已复制世界书条目");
        } catch (Exception ignored) { }
    }

    private void confirmDelete(final int index) {
        JSONArray arr = host.model().getArray("bookEntries");
        if (index < 0 || index >= arr.length()) return;
        JSONObject e = arr.optJSONObject(index);
        String name = (e != null && !e.optString("comment", "").trim().isEmpty())
                ? e.optString("comment", "").trim() : ("条目 #" + (index + 1));
        new AlertDialog.Builder(ctx)
                .setTitle("删除世界书条目")
                .setMessage("确定删除「" + name + "」吗？")
                .setNegativeButton("取消", null)
                .setPositiveButton("删除", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        removeEntry(index);
                    }
                })
                .show();
    }

    private void removeEntry(int index) {
        JSONArray oldArr = host.model().getArray("bookEntries");
        JSONArray newArr = new JSONArray();
        for (int i = 0; i < oldArr.length(); i++) {
            if (i != index) {
                Object o = oldArr.opt(i);
                if (o != null) newArr.put(o);
            }
        }
        try {
            host.model().card().put("bookEntries", newArr);
            host.model().markDirty();
            host.flushNow();
        } catch (JSONException ignored) { }
        if (editingIndex >= 0) {
            closeEntryEditor();
        } else {
            rebuildEntryList();
        }
        host.toast("已删除世界书条目");
    }

    @Override
    public void refresh() {
        M3E.setTextQuiet(etBookName, host.model().getStr("bookName"));
        M3E.setTextQuiet(etBookDesc, host.model().getStr("bookDescription"));
        if (exOpen) refreshExpandAiPanel();
        if (editingIndex >= 0) {
            JSONArray arr = host.model().getArray("bookEntries");
            if (editingIndex >= arr.length()) {
                closeEntryEditor();
            } else {
                openEntryEditor(editingIndex);
            }
        } else {
            rebuildEntryList();
        }
    }

    @Override
    public boolean onBackPressed() {
        if (editingIndex >= 0) {
            closeEntryEditor();
            return true;
        }
        return false;
    }
}
