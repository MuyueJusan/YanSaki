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
import android.widget.Switch;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.List;
import java.util.UUID;

import top.yansaki.shed.R;

/**
 * Extensions page combining:
 *  - Greetings (AI Greeting Generator + first_mes + alternate_greetings + V3 group_only_greetings)
 *  - Regex Scripts (list <-> editor preserving all 13 regex fields)
 */
public final class ExtrasPage implements CardPage {

    private Context ctx;
    private Host host;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private int activeSub = 0; // 0=greetings, 1=regex

    private final TextView[] subChips = new TextView[2];
    private LinearLayout greetPanel;
    private LinearLayout regexPanel;

    // ---- AI Greeting Generator state & widgets ----
    private boolean grOpen = false;
    private int grCount = 1;
    private int grLen = 600;
    private boolean grIncOff = false;
    private String grMoodId = "auto";
    private String grTarget = "main"; // main / alt
    private boolean grRunning = false;
    private String grRaw = "";
    private List<String> grPreview = null;

    private TextView grToggleBtn;
    private TextView grHeaderBadge;
    private LinearLayout grBody;
    private TextView grApiSummary;
    private TextView grInjectSummary;
    private Switch grIncOffSwitch;
    private EditText grCountInput;
    private EditText grLenInput;
    private LinearLayout grMoodRow;
    private EditText grMoodFreeInput;
    private EditText grExtraInput;
    private final TextView[] grTargetChips = new TextView[2];
    private TextView grRunBtn;
    private TextView grCopyRawBtn;
    private TextView grStatusText;
    private LinearLayout grPreviewWrap;

    // Greetings widgets
    private EditText etFirstMes;
    private LinearLayout altContainer;
    private LinearLayout groupContainer;

    // Regex widgets
    private LinearLayout regexListWrap;
    private LinearLayout regexEditorWrap;
    private LinearLayout regexListItems;
    private int editingRegexIndex = -1;
    private TextView rxEditorTitle;
    private EditText rxName, rxFind, rxReplace;
    private Switch rxDisabled, rxMarkdown, rxPromptOnly, rxRunOnEdit;
    private final TextView[] placementChips = new TextView[5];

    private static final int[] PLACE_VALS = new int[] { 1, 2, 3, 4, 5 };
    private static final String[] PLACE_LABELS = new String[] { "用户输入", "AI 输出", "斜杠命令", "世界书", "思维链" };
    private static final String[] TARGET_IDS = new String[] { "main", "alt" };
    private static final String[] TARGET_LABELS = new String[] { "覆盖主开场白", "追加为备选" };

    @Override
    public View build(Context ctx, final Host host) {
        this.ctx = ctx;
        this.host = host;

        LinearLayout root = new LinearLayout(ctx);

        LinearLayout chipRow = new LinearLayout(ctx);
        String[] names = new String[] { "💬 开场白", "🔧 正则脚本" };
        for (int i = 0; i < 2; i++) {
            final int idx = i;
            TextView ch = M3E.chip(ctx, names[i], i == activeSub, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectSub(idx);
                }
            });
            subChips[i] = ch;
            chipRow.addView(ch, M3E.lpWrapWrap(8, ctx));
        }
        root.addView(M3E.chipBar(ctx, chipRow), M3E.lpMatchWrap(4, 14, ctx));

        greetPanel = buildGreetingsPanel();
        regexPanel = buildRegexPanel();
        regexPanel.setVisibility(View.GONE);

        root.addView(greetPanel, M3E.lpMatchWrap(0, 12, ctx));
        root.addView(regexPanel, M3E.lpMatchWrap(0, 12, ctx));

        return M3E.scrollPage(ctx, root);
    }

    private LinearLayout buildGreetingsPanel() {
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);

        // ---- AI Greeting Assistant Card ----
        box.addView(buildGreetAiCard(), M3E.lpMatchWrap(0, 12, ctx));

        LinearLayout mainCard = M3E.surfaceCard(ctx);
        mainCard.addView(M3E.sectionKicker(ctx, "FIRST MESSAGE · 主开场白"));
        mainCard.addView(M3E.headline(ctx, "第一句对话"), M3E.lpMatchWrap(2, 6, ctx));
        etFirstMes = M3E.addLabeledField(ctx, mainCard, "主开场白（first_mes）", "角色向 {{user}} 说出的第一段话…", 6, false,
                new M3E.TextChangeListener() {
                    @Override
                    public void onChanged(String value) {
                        host.model().setStr("firstMes", value);
                        host.scheduleSave();
                    }
                });
        box.addView(mainCard, M3E.lpMatchWrap(0, 12, ctx));

        LinearLayout altCard = M3E.surfaceCard(ctx);
        LinearLayout altHeader = new LinearLayout(ctx);
        altHeader.setOrientation(LinearLayout.HORIZONTAL);
        altHeader.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout ahText = new LinearLayout(ctx);
        ahText.setOrientation(LinearLayout.VERTICAL);
        ahText.addView(M3E.sectionKicker(ctx, "ALTERNATE · 备选开场白"));
        ahText.addView(M3E.headline(ctx, "多开场白列表"));
        altHeader.addView(ahText, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        altHeader.addView(M3E.filledBtn(ctx, "+ 添加", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                host.model().getArray("alternateGreetings").put("");
                host.model().markDirty();
                host.scheduleSave();
                rebuildAltGreetings();
            }
        }), M3E.lpWrapWrap(0, ctx));
        altCard.addView(altHeader, M3E.lpMatchWrap(0, 10, ctx));

        altContainer = new LinearLayout(ctx);
        altContainer.setOrientation(LinearLayout.VERTICAL);
        altCard.addView(altContainer, M3E.lpMatchWrap(0, 0, ctx));
        box.addView(altCard, M3E.lpMatchWrap(0, 12, ctx));

        // V3 group_only_greetings
        LinearLayout grpCard = M3E.tonalCard(ctx);
        LinearLayout grpHeader = new LinearLayout(ctx);
        grpHeader.setOrientation(LinearLayout.HORIZONTAL);
        grpHeader.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout ghText = new LinearLayout(ctx);
        ghText.setOrientation(LinearLayout.VERTICAL);
        ghText.addView(M3E.sectionKicker(ctx, "V3 GROUP · 群聊专属开场白"));
        ghText.addView(M3E.caption(ctx, "仅 V3 规格导出 group_only_greetings"));
        grpHeader.addView(ghText, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        grpHeader.addView(M3E.outlinedBtn(ctx, "+ 群聊开场白", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                host.model().getArray("groupOnlyGreetings").put("");
                host.model().markDirty();
                host.scheduleSave();
                rebuildGroupGreetings();
            }
        }), M3E.lpWrapWrap(0, ctx));
        grpCard.addView(grpHeader, M3E.lpMatchWrap(0, 8, ctx));
        groupContainer = new LinearLayout(ctx);
        groupContainer.setOrientation(LinearLayout.VERTICAL);
        grpCard.addView(groupContainer, M3E.lpMatchWrap(0, 0, ctx));
        box.addView(grpCard, M3E.lpMatchWrap(0, 0, ctx));

        return box;
    }

    private LinearLayout buildGreetAiCard() {
        LinearLayout card = M3E.tertiaryCard(ctx);
        LinearLayout head = new LinearLayout(ctx);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout hTxt = new LinearLayout(ctx);
        hTxt.setOrientation(LinearLayout.VERTICAL);
        hTxt.addView(M3E.sectionKicker(ctx, "AI GREETING · 开场白 AI 辅助创作"));
        LinearLayout titleRow = new LinearLayout(ctx);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        titleRow.addView(M3E.headline(ctx, "✨ AI 生成开场白"), M3E.lpWrapWrap(8, ctx));
        grHeaderBadge = M3E.badge(ctx, "", R.drawable.m3e_btn_filled, R.color.m3e_on_primary);
        grHeaderBadge.setVisibility(View.GONE);
        titleRow.addView(grHeaderBadge, M3E.lpWrapWrap(0, ctx));
        hTxt.addView(titleRow, M3E.lpMatchWrap(2, 0, ctx));
        head.addView(hTxt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        grToggleBtn = M3E.outlinedBtn(ctx, "展开 ▾", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                grOpen = !grOpen;
                grBody.setVisibility(grOpen ? View.VISIBLE : View.GONE);
                grToggleBtn.setText(grOpen ? "收起 ▴" : "展开 ▾");
                if (grOpen) {
                    refreshGreetAiPanel();
                    M3E.springIn(grBody);
                }
            }
        });
        grToggleBtn.setPadding(M3E.dp(ctx, 14), M3E.dp(ctx, 8), M3E.dp(ctx, 14), M3E.dp(ctx, 8));
        head.addView(grToggleBtn, M3E.lpWrapWrap(0, ctx));
        card.addView(head, M3E.lpMatchWrap(0, 0, ctx));

        grBody = new LinearLayout(ctx);
        grBody.setOrientation(LinearLayout.VERTICAL);
        grBody.setVisibility(View.GONE);

        grApiSummary = M3E.caption(ctx, "");
        grBody.addView(grApiSummary, M3E.lpMatchWrap(10, 4, ctx));

        grInjectSummary = M3E.caption(ctx, "");
        grBody.addView(grInjectSummary, M3E.lpMatchWrap(0, 4, ctx));

        grIncOffSwitch = M3E.addSwitchRow(ctx, grBody, "包含已停用的世界书条目",
                "开启后停用的世界书设定也会按注入顺序参与参考", new M3E.SwitchChangeListener() {
                    @Override
                    public void onChanged(boolean checked) {
                        grIncOff = checked;
                        updateGreetInjectSummary();
                    }
                });
        M3E.setCheckedQuiet(grIncOffSwitch, grIncOff);

        LinearLayout numRow = new LinearLayout(ctx);
        numRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout cA = new LinearLayout(ctx);
        cA.setOrientation(LinearLayout.VERTICAL);
        grCountInput = M3E.addLabeledField(ctx, cA, "生成段数（1~5）", "1", 1, true,
                new M3E.TextChangeListener() {
                    @Override
                    public void onChanged(String value) {
                        try {
                            grCount = Math.max(1, Math.min(5, Integer.parseInt(value.trim())));
                        } catch (Exception ignored) { }
                    }
                });
        M3E.setTextQuiet(grCountInput, String.valueOf(grCount));
        numRow.addView(cA, M3E.lpWeight(1f, 8, ctx));

        LinearLayout cB = new LinearLayout(ctx);
        cB.setOrientation(LinearLayout.VERTICAL);
        grLenInput = M3E.addLabeledField(ctx, cB, "预期每段字数", "600", 1, true,
                new M3E.TextChangeListener() {
                    @Override
                    public void onChanged(String value) {
                        try {
                            grLen = Math.max(100, Math.min(3000, Integer.parseInt(value.trim())));
                        } catch (Exception ignored) { }
                    }
                });
        M3E.setTextQuiet(grLenInput, String.valueOf(grLen));
        numRow.addView(cB, M3E.lpWeight(1f, 0, ctx));
        grBody.addView(numRow, M3E.lpMatchWrap(4, 4, ctx));

        grBody.addView(M3E.label(ctx, "氛围风格"), M3E.lpMatchWrap(6, 6, ctx));
        grMoodRow = new LinearLayout(ctx);
        grBody.addView(M3E.chipBar(ctx, grMoodRow), M3E.lpMatchWrap(0, 4, ctx));

        grMoodFreeInput = M3E.field(ctx, "自定义氛围描述（如：雨夜寂静、轻松吐槽）", 1, false);
        grMoodFreeInput.setVisibility(View.GONE);
        grBody.addView(grMoodFreeInput, M3E.lpMatchWrap(4, 4, ctx));

        grExtraInput = M3E.addLabeledField(ctx, grBody, "额外场景 / 剧情要求（可选）",
                "例：在放学后的旧校舍偶遇，角色手里拿着一把坏掉的雨伞…", 3, false, null);

        grBody.addView(M3E.label(ctx, "应用目标"), M3E.lpMatchWrap(8, 6, ctx));
        LinearLayout tgtRow = new LinearLayout(ctx);
        for (int i = 0; i < 2; i++) {
            final int idx = i;
            TextView ch = M3E.chip(ctx, TARGET_LABELS[i], TARGET_IDS[i].equals(grTarget), new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    grTarget = TARGET_IDS[idx];
                    updateGreetTargetChips();
                }
            });
            grTargetChips[i] = ch;
            tgtRow.addView(ch, M3E.lpWrapWrap(8, ctx));
        }
        grBody.addView(M3E.chipBar(ctx, tgtRow), M3E.lpMatchWrap(0, 12, ctx));

        LinearLayout runRow = new LinearLayout(ctx);
        runRow.setOrientation(LinearLayout.HORIZONTAL);
        grRunBtn = M3E.filledBtn(ctx, "✨ 生成开场白", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                runGreetAi();
            }
        });
        runRow.addView(grRunBtn, M3E.lpWeight(1f, 8, ctx));
        grCopyRawBtn = M3E.outlinedBtn(ctx, "📋 复制原始回复", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                CardAiHelper.copyToClipboard(ctx, "Greeting AI Raw", grRaw);
                host.toast("已复制原始回复（" + grRaw.length() + " 字）");
            }
        });
        grCopyRawBtn.setVisibility(View.GONE);
        runRow.addView(grCopyRawBtn, M3E.lpWrapWrap(0, ctx));
        grBody.addView(runRow, M3E.lpMatchWrap(0, 6, ctx));

        grStatusText = M3E.caption(ctx, "");
        grBody.addView(grStatusText, M3E.lpMatchWrap(2, 4, ctx));

        grPreviewWrap = new LinearLayout(ctx);
        grPreviewWrap.setOrientation(LinearLayout.VERTICAL);
        grBody.addView(grPreviewWrap, M3E.lpMatchWrap(4, 0, ctx));

        card.addView(grBody, M3E.lpMatchWrap(0, 0, ctx));
        return card;
    }

    private void updateGreetInjectSummary() {
        int n = CardAiHelper.countInjectEntries(host.model(), grIncOff);
        grInjectSummary.setText("将按运行时注入顺序参考 " + n + " 条世界书条目（↑Char → ↓Char → @D 深度倒序）");
    }

    private void updateGreetTargetChips() {
        for (int i = 0; i < 2; i++) {
            M3E.styleChip(ctx, grTargetChips[i], TARGET_IDS[i].equals(grTarget));
        }
    }

    private void rebuildGreetMoodChips() {
        grMoodRow.removeAllViews();
        List<CardAiHelper.Preset> list = CardAiHelper.loadMoodPresets(ctx);
        list.add(new CardAiHelper.Preset("free", "自由填写", ""));
        for (int i = 0; i < list.size(); i++) {
            final CardAiHelper.Preset p = list.get(i);
            TextView ch = M3E.chip(ctx, p.label, p.id.equals(grMoodId), new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    grMoodId = p.id;
                    grMoodFreeInput.setVisibility("free".equals(p.id) ? View.VISIBLE : View.GONE);
                    rebuildGreetMoodChips();
                }
            });
            grMoodRow.addView(ch, M3E.lpWrapWrap(8, ctx));
        }
        grMoodFreeInput.setVisibility("free".equals(grMoodId) ? View.VISIBLE : View.GONE);
    }

    private void refreshGreetAiPanel() {
        CardAiClient.Config cfg = CardAiClient.resolveConfig(ctx);
        String modelShow = (cfg.model == null || cfg.model.isEmpty()) ? "未选模型" : cfg.model;
        grApiSummary.setText("当前接口：" + cfg.sourceLabel + " · " + cfg.provider + " · " + modelShow);
        updateGreetInjectSummary();
        updateGreetTargetChips();
        rebuildGreetMoodChips();
        grCopyRawBtn.setVisibility(grRaw != null && !grRaw.isEmpty() ? View.VISIBLE : View.GONE);
        rebuildGreetPreview();
    }

    private void runGreetAi() {
        if (grRunning) return;
        CardAiClient.Config cfg = CardAiClient.resolveConfig(ctx);
        String notReady = CardAiClient.checkReady(cfg);
        if (notReady != null) {
            grStatusText.setText("⚠ " + notReady);
            return;
        }
        String moodFree = grMoodFreeInput.getText() == null ? "" : grMoodFreeInput.getText().toString();
        String extra = grExtraInput.getText() == null ? "" : grExtraInput.getText().toString();
        final CardAiHelper.PromptPlan plan = CardAiHelper.buildGreetPlan(
                ctx, host.model(), grCount, grLen, grIncOff, grMoodId, moodFree, extra);

        grRunning = true;
        grPreview = null;
        grRaw = "";
        grRunBtn.setText("⏳ 生成开场白中…");
        grRunBtn.setEnabled(false);
        grCopyRawBtn.setVisibility(View.GONE);
        grStatusText.setText("正在请求 " + cfg.provider + " · " + cfg.model + " 生成 " + plan.count + " 段开场白…");
        rebuildGreetPreview();

        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final String raw = CardAiClient.chatRaw(ctx, plan.system, plan.user, 2048);
                    final List<String> list = CardAiHelper.parseGreetings(raw);
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            grRunning = false;
                            grRunBtn.setText("✨ 生成开场白");
                            grRunBtn.setEnabled(true);
                            grRaw = raw;
                            grPreview = list;
                            grCopyRawBtn.setVisibility(View.VISIBLE);
                            String extraTip = list.size() != plan.count
                                    ? ("（请求 " + plan.count + " 段，模型返回 " + list.size() + " 段）") : "";
                            grStatusText.setText("✅ 已生成 " + list.size() + " 段开场白预览" + extraTip + "，确认后点击应用。");
                            rebuildGreetPreview();
                        }
                    });
                } catch (final Exception e) {
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            grRunning = false;
                            grRunBtn.setText("✨ 生成开场白");
                            grRunBtn.setEnabled(true);
                            grStatusText.setText("❌ 生成失败：" + (e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName()));
                        }
                    });
                }
            }
        }, "ys-cardm3-greet");
        t.setDaemon(true);
        t.start();
    }

    private void rebuildGreetPreview() {
        grPreviewWrap.removeAllViews();
        if (grPreview == null || grPreview.isEmpty()) {
            grHeaderBadge.setVisibility(View.GONE);
            return;
        }
        grHeaderBadge.setText("待应用 " + grPreview.size() + " 段");
        grHeaderBadge.setVisibility(View.VISIBLE);

        grPreviewWrap.addView(M3E.label(ctx, "生成结果预览（尚未写入角色卡）"), M3E.lpMatchWrap(4, 8, ctx));
        for (int i = 0; i < grPreview.size(); i++) {
            String g = grPreview.get(i);
            LinearLayout card = M3E.surfaceCard(ctx);
            card.addView(M3E.caption(ctx, "开场白 #" + (i + 1) + " · " + g.length() + " 字"));
            card.addView(M3E.body(ctx, g), M3E.lpMatchWrap(4, 0, ctx));
            grPreviewWrap.addView(card, M3E.lpMatchWrap(0, 8, ctx));
        }

        LinearLayout btns = new LinearLayout(ctx);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        String applyLabel = "alt".equals(grTarget)
                ? ("✅ 追加到备选 (" + grPreview.size() + " 段)")
                : "✅ 覆盖主开场白";
        btns.addView(M3E.filledBtn(ctx, applyLabel, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                applyGreetPreview();
            }
        }), M3E.lpWeight(1f, 8, ctx));
        btns.addView(M3E.dangerBtn(ctx, "丢弃", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                grPreview = null;
                grRaw = "";
                grCopyRawBtn.setVisibility(View.GONE);
                grStatusText.setText("已舍弃本次生成的开场白结果。");
                rebuildGreetPreview();
            }
        }), M3E.lpWrapWrap(0, ctx));
        grPreviewWrap.addView(btns, M3E.lpMatchWrap(4, 0, ctx));
    }

    private void applyGreetPreview() {
        if (grPreview == null || grPreview.isEmpty()) return;
        if ("alt".equals(grTarget)) {
            JSONArray alt = host.model().getArray("alternateGreetings");
            int added = grPreview.size();
            for (int i = 0; i < added; i++) {
                alt.put(grPreview.get(i));
            }
            grPreview = null;
            grRaw = "";
            grCopyRawBtn.setVisibility(View.GONE);
            host.model().markDirty();
            host.flushNow();
            rebuildAltGreetings();
            rebuildGreetPreview();
            grStatusText.setText("✅ 已追加 " + added + " 段备选开场白（现有 " + alt.length() + " 段）。");
            host.toast("✅ 已追加 " + added + " 段备选开场白");
            return;
        }
        final String first = grPreview.get(0);
        final int extraCount = grPreview.size() - 1;
        String curMain = host.model().getStr("firstMes").trim();
        if (!curMain.isEmpty()) {
            new AlertDialog.Builder(ctx)
                    .setTitle("覆盖主开场白")
                    .setMessage("当前主开场白已有 " + curMain.length() + " 字，确定要覆盖吗？")
                    .setNegativeButton("取消", null)
                    .setPositiveButton("覆盖", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            commitMainGreeting(first, extraCount);
                        }
                    })
                    .show();
            return;
        }
        commitMainGreeting(first, extraCount);
    }

    private void commitMainGreeting(String first, int extraCount) {
        host.model().setStr("firstMes", first);
        host.flushNow();
        M3E.setTextQuiet(etFirstMes, first);
        grPreview = null;
        grRaw = "";
        grCopyRawBtn.setVisibility(View.GONE);
        rebuildGreetPreview();
        String tip = "✅ 已覆盖主开场白（" + first.length() + " 字）。"
                + (extraCount > 0 ? ("其余 " + extraCount + " 段未使用，如需全部保留请选择「追加为备选」。") : "");
        grStatusText.setText(tip);
        host.toast("✅ 已写入主开场白");
    }

    private LinearLayout buildRegexPanel() {
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);

        // Regex List View
        regexListWrap = new LinearLayout(ctx);
        regexListWrap.setOrientation(LinearLayout.VERTICAL);

        LinearLayout headerCard = M3E.tonalCard(ctx);
        LinearLayout hRow = new LinearLayout(ctx);
        hRow.setOrientation(LinearLayout.HORIZONTAL);
        hRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout hTxt = new LinearLayout(ctx);
        hTxt.setOrientation(LinearLayout.VERTICAL);
        hTxt.addView(M3E.sectionKicker(ctx, "REGEX SCRIPTS · 卡内正则"));
        hTxt.addView(M3E.headline(ctx, "正则替换脚本"));
        hRow.addView(hTxt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        hRow.addView(M3E.filledBtn(ctx, "+ 新建正则", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                JSONArray arr = host.model().getArray("regex");
                arr.put(CardModel.newBlankRegex());
                host.model().markDirty();
                host.scheduleSave();
                openRegexEditor(arr.length() - 1);
            }
        }), M3E.lpWrapWrap(0, ctx));
        headerCard.addView(hRow, M3E.lpMatchWrap(0, 0, ctx));
        regexListWrap.addView(headerCard, M3E.lpMatchWrap(0, 12, ctx));

        regexListItems = new LinearLayout(ctx);
        regexListItems.setOrientation(LinearLayout.VERTICAL);
        regexListWrap.addView(regexListItems, M3E.lpMatchWrap(0, 0, ctx));
        box.addView(regexListWrap, M3E.lpMatchWrap(0, 0, ctx));

        // Regex Editor View
        regexEditorWrap = new LinearLayout(ctx);
        regexEditorWrap.setOrientation(LinearLayout.VERTICAL);
        regexEditorWrap.setVisibility(View.GONE);

        LinearLayout edBar = new LinearLayout(ctx);
        edBar.setOrientation(LinearLayout.HORIZONTAL);
        edBar.setGravity(Gravity.CENTER_VERTICAL);
        edBar.addView(M3E.tonalBtn(ctx, "← 返回正则列表", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closeRegexEditor();
            }
        }), M3E.lpWrapWrap(12, ctx));
        rxEditorTitle = M3E.headline(ctx, "编辑正则");
        edBar.addView(rxEditorTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        regexEditorWrap.addView(edBar, M3E.lpMatchWrap(0, 12, ctx));

        LinearLayout edCard = M3E.surfaceCard(ctx);
        rxName = M3E.addLabeledField(ctx, edCard, "脚本名称（scriptName）", "例：隐藏思维链", 1, false,
                new M3E.TextChangeListener() {
                    @Override
                    public void onChanged(String value) {
                        putRegexField("scriptName", value);
                        rxEditorTitle.setText(value.trim().isEmpty() ? ("正则 #" + (editingRegexIndex + 1)) : value.trim());
                    }
                });
        rxFind = M3E.addLabeledField(ctx, edCard, "查找正则（findRegex）", "/<think>[\\s\\S]*?<\\/think>/g", 3, false,
                new M3E.TextChangeListener() {
                    @Override
                    public void onChanged(String value) {
                        putRegexField("findRegex", value);
                    }
                });
        rxReplace = M3E.addLabeledField(ctx, edCard, "替换为（replaceString）", "留空表示删除匹配内容", 4, false,
                new M3E.TextChangeListener() {
                    @Override
                    public void onChanged(String value) {
                        putRegexField("replaceString", value);
                    }
                });

        edCard.addView(M3E.label(ctx, "作用范围（placement，可多选）"), M3E.lpMatchWrap(10, 6, ctx));
        LinearLayout pRow = new LinearLayout(ctx);
        for (int i = 0; i < 5; i++) {
            final int pv = PLACE_VALS[i];
            TextView ch = M3E.chip(ctx, PLACE_LABELS[i], false, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    togglePlacement(pv);
                }
            });
            placementChips[i] = ch;
            pRow.addView(ch, M3E.lpWrapWrap(8, ctx));
        }
        edCard.addView(M3E.chipBar(ctx, pRow), M3E.lpMatchWrap(0, 8, ctx));

        rxDisabled = M3E.addSwitchRow(ctx, edCard, "禁用此脚本（disabled）", "开启后暂时不执行",
                new M3E.SwitchChangeListener() {
                    @Override
                    public void onChanged(boolean checked) {
                        putRegexField("disabled", checked);
                    }
                });
        rxMarkdown = M3E.addSwitchRow(ctx, edCard, "仅格式显示（markdownOnly）", "仅影响界面显示，不修改提示词",
                new M3E.SwitchChangeListener() {
                    @Override
                    public void onChanged(boolean checked) {
                        putRegexField("markdownOnly", checked);
                    }
                });
        rxPromptOnly = M3E.addSwitchRow(ctx, edCard, "仅提示词生效（promptOnly）", "仅影响发送给模型的文本",
                new M3E.SwitchChangeListener() {
                    @Override
                    public void onChanged(boolean checked) {
                        putRegexField("promptOnly", checked);
                    }
                });
        rxRunOnEdit = M3E.addSwitchRow(ctx, edCard, "编辑消息时运行（runOnEdit）", "手动编辑消息后重新应用",
                new M3E.SwitchChangeListener() {
                    @Override
                    public void onChanged(boolean checked) {
                        putRegexField("runOnEdit", checked);
                    }
                });
        edCard.addView(M3E.caption(ctx, "注：trimStrings / substituteRegex / minDepth / maxDepth 保持原样无损保存。"),
                M3E.lpMatchWrap(6, 0, ctx));
        regexEditorWrap.addView(edCard, M3E.lpMatchWrap(0, 12, ctx));

        LinearLayout foot = new LinearLayout(ctx);
        foot.setOrientation(LinearLayout.HORIZONTAL);
        foot.addView(M3E.filledBtn(ctx, "完成并返回", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closeRegexEditor();
            }
        }), M3E.lpWeight(1f, 8, ctx));
        foot.addView(M3E.dangerBtn(ctx, "删除正则", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmDeleteRegex(editingRegexIndex);
            }
        }), M3E.lpWrapWrap(0, ctx));
        regexEditorWrap.addView(foot, M3E.lpMatchWrap(0, 0, ctx));

        box.addView(regexEditorWrap, M3E.lpMatchWrap(0, 0, ctx));
        return box;
    }

    private void selectSub(int idx) {
        activeSub = idx;
        for (int i = 0; i < 2; i++) {
            M3E.styleChip(ctx, subChips[i], i == idx);
        }
        greetPanel.setVisibility(idx == 0 ? View.VISIBLE : View.GONE);
        regexPanel.setVisibility(idx == 1 ? View.VISIBLE : View.GONE);
        M3E.springIn(idx == 0 ? greetPanel : regexPanel);
    }

    private void rebuildAltGreetings() {
        rebuildStringListPanel(altContainer, "alternateGreetings", "备选开场白");
    }

    private void rebuildGroupGreetings() {
        rebuildStringListPanel(groupContainer, "groupOnlyGreetings", "群聊开场白");
    }

    private void rebuildStringListPanel(LinearLayout container, final String key, final String labelPrefix) {
        container.removeAllViews();
        final JSONArray arr = host.model().getArray(key);
        if (arr.length() == 0) {
            container.addView(M3E.caption(ctx, "暂无" + labelPrefix + "。"), M3E.lpMatchWrap(4, 4, ctx));
            return;
        }
        for (int i = 0; i < arr.length(); i++) {
            final int idx = i;
            LinearLayout item = M3E.tonalCard(ctx);
            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.addView(M3E.label(ctx, labelPrefix + " #" + (idx + 1)),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            if (idx > 0) {
                row.addView(M3E.outlinedBtn(ctx, "↑", new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        swapStringItem(key, idx, idx - 1);
                    }
                }), M3E.lpWrapWrap(6, ctx));
            }
            if (idx < arr.length() - 1) {
                row.addView(M3E.outlinedBtn(ctx, "↓", new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        swapStringItem(key, idx, idx + 1);
                    }
                }), M3E.lpWrapWrap(6, ctx));
            }
            row.addView(M3E.dangerBtn(ctx, "删除", new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    removeStringItem(key, idx);
                }
            }), M3E.lpWrapWrap(0, ctx));
            item.addView(row, M3E.lpMatchWrap(0, 8, ctx));

            EditText et = M3E.field(ctx, "输入" + labelPrefix + "内容…", 4, false);
            M3E.setTextQuiet(et, arr.optString(idx, ""));
            M3E.watch(et, new M3E.TextChangeListener() {
                @Override
                public void onChanged(String value) {
                    try {
                        host.model().getArray(key).put(idx, value);
                        host.model().markDirty();
                        host.scheduleSave();
                    } catch (JSONException ignored) { }
                }
            });
            item.addView(et, M3E.lpMatchWrap(0, 0, ctx));
            container.addView(item, M3E.lpMatchWrap(0, 10, ctx));
        }
    }

    private void swapStringItem(String key, int a, int b) {
        JSONArray arr = host.model().getArray(key);
        if (a < 0 || b < 0 || a >= arr.length() || b >= arr.length()) return;
        try {
            String va = arr.optString(a, "");
            String vb = arr.optString(b, "");
            arr.put(a, vb);
            arr.put(b, va);
            host.model().markDirty();
            host.scheduleSave();
            if ("alternateGreetings".equals(key)) rebuildAltGreetings();
            else rebuildGroupGreetings();
        } catch (JSONException ignored) { }
    }

    private void removeStringItem(String key, int idx) {
        JSONArray oldArr = host.model().getArray(key);
        JSONArray newArr = new JSONArray();
        for (int i = 0; i < oldArr.length(); i++) {
            if (i != idx) newArr.put(oldArr.optString(i, ""));
        }
        try {
            host.model().card().put(key, newArr);
            host.model().markDirty();
            host.scheduleSave();
        } catch (JSONException ignored) { }
        if ("alternateGreetings".equals(key)) rebuildAltGreetings();
        else rebuildGroupGreetings();
    }

    // ---- Regex helpers ----

    private JSONObject currentRegex() {
        JSONArray arr = host.model().getArray("regex");
        if (editingRegexIndex < 0 || editingRegexIndex >= arr.length()) return null;
        return arr.optJSONObject(editingRegexIndex);
    }

    private void putRegexField(String key, Object val) {
        JSONObject r = currentRegex();
        if (r == null) return;
        try {
            r.put(key, val);
            host.model().markDirty();
            host.scheduleSave();
        } catch (JSONException ignored) { }
    }

    private void togglePlacement(int pv) {
        JSONObject r = currentRegex();
        if (r == null) return;
        JSONArray pl = r.optJSONArray("placement");
        if (pl == null) pl = new JSONArray();
        boolean exists = false;
        JSONArray next = new JSONArray();
        for (int i = 0; i < pl.length(); i++) {
            int v = pl.optInt(i, -1);
            if (v == pv) exists = true;
            else if (v >= 1 && v <= 5) next.put(v);
        }
        if (!exists) next.put(pv);
        putRegexField("placement", next);
        updatePlacementChips();
    }

    private void updatePlacementChips() {
        JSONObject r = currentRegex();
        JSONArray pl = r != null ? r.optJSONArray("placement") : null;
        for (int i = 0; i < 5; i++) {
            boolean on = false;
            if (pl != null) {
                for (int j = 0; j < pl.length(); j++) {
                    if (pl.optInt(j, -1) == PLACE_VALS[i]) {
                        on = true;
                        break;
                    }
                }
            }
            M3E.styleChip(ctx, placementChips[i], on);
        }
    }

    private void openRegexEditor(int index) {
        JSONArray arr = host.model().getArray("regex");
        if (index < 0 || index >= arr.length()) return;
        editingRegexIndex = index;
        JSONObject r = arr.optJSONObject(index);
        if (r == null) return;

        String name = r.optString("scriptName", "").trim();
        rxEditorTitle.setText(name.isEmpty() ? ("正则 #" + (index + 1)) : name);
        M3E.setTextQuiet(rxName, r.optString("scriptName", ""));
        M3E.setTextQuiet(rxFind, r.optString("findRegex", ""));
        M3E.setTextQuiet(rxReplace, r.optString("replaceString", ""));
        M3E.setCheckedQuiet(rxDisabled, r.optBoolean("disabled", false));
        M3E.setCheckedQuiet(rxMarkdown, r.optBoolean("markdownOnly", false));
        M3E.setCheckedQuiet(rxPromptOnly, r.optBoolean("promptOnly", false));
        M3E.setCheckedQuiet(rxRunOnEdit, r.optBoolean("runOnEdit", false));
        updatePlacementChips();

        regexListWrap.setVisibility(View.GONE);
        regexEditorWrap.setVisibility(View.VISIBLE);
        M3E.springIn(regexEditorWrap);
    }

    private void closeRegexEditor() {
        editingRegexIndex = -1;
        regexEditorWrap.setVisibility(View.GONE);
        regexListWrap.setVisibility(View.VISIBLE);
        rebuildRegexList();
        host.flushNow();
    }

    private void rebuildRegexList() {
        regexListItems.removeAllViews();
        JSONArray arr = host.model().getArray("regex");
        if (arr.length() == 0) {
            LinearLayout empty = M3E.surfaceCard(ctx);
            empty.setGravity(Gravity.CENTER);
            empty.addView(M3E.headline(ctx, "暂无卡内正则脚本"));
            empty.addView(M3E.caption(ctx, "点击「+ 新建正则」添加美化、清洗或状态栏替换脚本。"), M3E.lpWrapWrap(0, ctx));
            regexListItems.addView(empty, M3E.lpMatchWrap(0, 8, ctx));
            return;
        }
        for (int i = 0; i < arr.length(); i++) {
            final int idx = i;
            JSONObject r = arr.optJSONObject(i);
            if (r == null) continue;
            LinearLayout card = M3E.surfaceCard(ctx);
            boolean disabled = r.optBoolean("disabled", false);
            String name = r.optString("scriptName", "").trim();
            String find = r.optString("findRegex", "").trim();

            LinearLayout top = new LinearLayout(ctx);
            top.setOrientation(LinearLayout.HORIZONTAL);
            top.setGravity(Gravity.CENTER_VERTICAL);
            top.addView(M3E.badge(ctx, disabled ? "已禁用" : "启用中",
                    disabled ? R.drawable.m3e_btn_danger : R.drawable.m3e_btn_filled,
                    disabled ? R.color.m3e_on_error_container : R.color.m3e_on_primary),
                    M3E.lpWrapWrap(8, ctx));
            top.addView(M3E.caption(ctx, placementSummary(r.optJSONArray("placement"))), M3E.lpWrapWrap(0, ctx));
            card.addView(top, M3E.lpMatchWrap(0, 8, ctx));

            card.addView(M3E.text(ctx, name.isEmpty() ? ("未命名正则 #" + (idx + 1)) : name,
                    16f, R.color.m3e_on_surface, true));
            if (!find.isEmpty()) {
                String snip = find.length() > 64 ? find.substring(0, 64) + "…" : find;
                card.addView(M3E.caption(ctx, "匹配：" + snip), M3E.lpMatchWrap(4, 0, ctx));
            }

            LinearLayout btns = new LinearLayout(ctx);
            btns.setOrientation(LinearLayout.HORIZONTAL);
            btns.addView(M3E.tonalBtn(ctx, "编辑", new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openRegexEditor(idx);
                }
            }), M3E.lpWeight(1f, 8, ctx));
            btns.addView(M3E.outlinedBtn(ctx, "复制", new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    duplicateRegex(idx);
                }
            }), M3E.lpWrapWrap(8, ctx));
            btns.addView(M3E.dangerBtn(ctx, "删除", new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    confirmDeleteRegex(idx);
                }
            }), M3E.lpWrapWrap(0, ctx));
            card.addView(btns, M3E.lpMatchWrap(12, 0, ctx));
            card.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openRegexEditor(idx);
                }
            });
            regexListItems.addView(card, M3E.lpMatchWrap(0, 10, ctx));
        }
    }

    private static String placementSummary(JSONArray pl) {
        if (pl == null || pl.length() == 0) return "未选范围";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < pl.length(); i++) {
            int v = pl.optInt(i, 0);
            if (v >= 1 && v <= 5) {
                if (sb.length() > 0) sb.append(" / ");
                sb.append(PLACE_LABELS[v - 1]);
            }
        }
        return sb.length() == 0 ? "未选范围" : sb.toString();
    }

    private void duplicateRegex(int idx) {
        JSONArray arr = host.model().getArray("regex");
        JSONObject orig = arr.optJSONObject(idx);
        if (orig == null) return;
        try {
            JSONObject copy = new JSONObject(orig.toString());
            copy.put("id", UUID.randomUUID().toString());
            String n = copy.optString("scriptName", "");
            copy.put("scriptName", n.isEmpty() ? "正则副本" : (n + " (副本)"));
            arr.put(copy);
            host.model().markDirty();
            host.scheduleSave();
            rebuildRegexList();
            host.toast("已复制正则脚本");
        } catch (Exception ignored) { }
    }

    private void confirmDeleteRegex(final int idx) {
        JSONArray arr = host.model().getArray("regex");
        if (idx < 0 || idx >= arr.length()) return;
        JSONObject r = arr.optJSONObject(idx);
        String name = (r != null && !r.optString("scriptName", "").trim().isEmpty())
                ? r.optString("scriptName", "").trim() : ("正则 #" + (idx + 1));
        new AlertDialog.Builder(ctx)
                .setTitle("删除正则脚本")
                .setMessage("确定删除「" + name + "」吗？")
                .setNegativeButton("取消", null)
                .setPositiveButton("删除", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        JSONArray oldArr = host.model().getArray("regex");
                        JSONArray next = new JSONArray();
                        for (int i = 0; i < oldArr.length(); i++) {
                            if (i != idx) {
                                Object o = oldArr.opt(i);
                                if (o != null) next.put(o);
                            }
                        }
                        try {
                            host.model().card().put("regex", next);
                            host.model().markDirty();
                            host.flushNow();
                        } catch (JSONException ignored) { }
                        if (editingRegexIndex >= 0) closeRegexEditor();
                        else rebuildRegexList();
                        host.toast("已删除正则脚本");
                    }
                })
                .show();
    }

    @Override
    public void refresh() {
        M3E.setTextQuiet(etFirstMes, host.model().getStr("firstMes"));
        if (grOpen) refreshGreetAiPanel();
        rebuildAltGreetings();
        rebuildGroupGreetings();
        if (editingRegexIndex >= 0) {
            if (editingRegexIndex >= host.model().getArray("regex").length()) {
                closeRegexEditor();
            } else {
                openRegexEditor(editingRegexIndex);
            }
        } else {
            rebuildRegexList();
        }
    }

    @Override
    public boolean onBackPressed() {
        if (activeSub == 1 && editingRegexIndex >= 0) {
            closeRegexEditor();
            return true;
        }
        return false;
    }
}
