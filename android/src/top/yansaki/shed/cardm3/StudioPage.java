package top.yansaki.shed.cardm3;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.Switch;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import top.yansaki.shed.R;

/**
 * Creative Studio page combining:
 *  - Persona Generator (templates pushed from WebView via __ys_persona_tpls / __ys_persona_sys,
 *    direct native HTTP via CardAiClient, write-back to description or lorebook)
 *  - Import & Export hub (PNG + JSON + Avatar + Legacy Advanced Tabs fallback)
 */
public final class StudioPage implements CardPage {

    private static final class TplItem {
        String id;
        String name;
        String factoryBody;
        boolean builtin;
    }

    private Context ctx;
    private Host host;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private int activeSub = 0; // 0=persona, 1=export

    private final TextView[] subChips = new TextView[2];
    private LinearLayout personaPanel;
    private LinearLayout exportPanel;

    // Persona widgets
    private TextView apiBadge;
    private TextView tplPickerBtn;
    private TextView tplStateHint;
    private EditText etTplBody;
    private EditText etReq;
    private Switch swUseCardName;
    private TextView btnGenerate;
    private TextView statusMsg;
    private EditText etOutput;
    private boolean generating = false;
    private String currentTplId = "builtin";

    // Export widgets
    private TextView exportSummary;
    private TextView lastExportText;

    @Override
    public View build(Context ctx, final Host host) {
        this.ctx = ctx;
        this.host = host;

        LinearLayout root = new LinearLayout(ctx);

        LinearLayout chipRow = new LinearLayout(ctx);
        String[] names = new String[] { "🎭 人设生成器", "💾 导入与导出" };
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

        personaPanel = buildPersonaPanel();
        exportPanel = buildExportPanel();
        exportPanel.setVisibility(View.GONE);

        root.addView(personaPanel, M3E.lpMatchWrap(0, 12, ctx));
        root.addView(exportPanel, M3E.lpMatchWrap(0, 12, ctx));

        return M3E.scrollPage(ctx, root);
    }

    private LinearLayout buildPersonaPanel() {
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);

        // API Source Card
        LinearLayout apiCard = M3E.tertiaryCard(ctx);
        apiCard.addView(M3E.sectionKicker(ctx, "PERSONA STUDIO · AI 人设生成器"));
        apiCard.addView(M3E.headline(ctx, "一键按模板生成人设"), M3E.lpMatchWrap(2, 6, ctx));
        apiBadge = M3E.body(ctx, "接口配置加载中…");
        apiCard.addView(apiBadge, M3E.lpMatchWrap(0, 0, ctx));
        box.addView(apiCard, M3E.lpMatchWrap(0, 12, ctx));

        // Template Card
        LinearLayout tplCard = M3E.surfaceCard(ctx);
        tplCard.addView(M3E.sectionKicker(ctx, "TEMPLATE · 模板库"));

        LinearLayout pickerRow = new LinearLayout(ctx);
        pickerRow.setOrientation(LinearLayout.HORIZONTAL);
        pickerRow.setGravity(Gravity.CENTER_VERTICAL);
        tplPickerBtn = M3E.tonalBtn(ctx, "选择模板 ▾", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showTemplateMenu(v);
            }
        });
        pickerRow.addView(tplPickerBtn, M3E.lpWeight(1f, 8, ctx));
        pickerRow.addView(M3E.outlinedBtn(ctx, "恢复默认", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                resetCurrentBuiltinTemplate();
            }
        }), M3E.lpWrapWrap(0, ctx));
        tplCard.addView(pickerRow, M3E.lpMatchWrap(8, 4, ctx));

        tplStateHint = M3E.caption(ctx, "");
        tplCard.addView(tplStateHint, M3E.lpMatchWrap(2, 6, ctx));

        etTplBody = M3E.addLabeledField(ctx, tplCard, "模板正文（支持直接微调）", "每行以冒号结尾的字段模板…", 6, false,
                new M3E.TextChangeListener() {
                    @Override
                    public void onChanged(String value) {
                        saveTemplateBody(value);
                    }
                });
        box.addView(tplCard, M3E.lpMatchWrap(0, 12, ctx));

        // Requirement & Generate Card
        LinearLayout reqCard = M3E.surfaceCard(ctx);
        reqCard.addView(M3E.sectionKicker(ctx, "PROMPT · 设定要求"));

        swUseCardName = M3E.addSwitchRow(ctx, reqCard, "将角色卡名称作为人物姓名", "关闭后由 AI 自动拟定姓名", null);
        M3E.setCheckedQuiet(swUseCardName, true);

        etReq = M3E.addLabeledField(ctx, reqCard, "设定与人设要求", "例：冷淡但内心温柔的吸血鬼女仆，偏爱红茶与古典乐…", 4, false, null);

        btnGenerate = M3E.filledBtn(ctx, "✨ 生成人设", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                runGenerate();
            }
        });
        reqCard.addView(btnGenerate, M3E.lpMatchWrap(12, 6, ctx));

        statusMsg = M3E.caption(ctx, "");
        reqCard.addView(statusMsg, M3E.lpMatchWrap(2, 0, ctx));
        box.addView(reqCard, M3E.lpMatchWrap(0, 12, ctx));

        // Output Preview & Write-back Card
        LinearLayout outCard = M3E.surfaceCard(ctx);
        outCard.addView(M3E.sectionKicker(ctx, "RESULT · 生成结果与写回"));
        etOutput = M3E.addLabeledField(ctx, outCard, "结果预览（可手动修改后再写入角色卡）", "点击「生成人设」后，生成结果将显示于此…", 7, false, null);

        LinearLayout writeRow = new LinearLayout(ctx);
        writeRow.setOrientation(LinearLayout.HORIZONTAL);
        writeRow.addView(M3E.filledBtn(ctx, "覆盖角色描述", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                writeOutputToDescription(true);
            }
        }), M3E.lpWeight(1f, 8, ctx));
        writeRow.addView(M3E.tonalBtn(ctx, "追加到描述", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                writeOutputToDescription(false);
            }
        }), M3E.lpWeight(1f, 0, ctx));
        outCard.addView(writeRow, M3E.lpMatchWrap(10, 8, ctx));

        outCard.addView(M3E.tertiaryBtn(ctx, "📖 追加为世界书条目", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                appendOutputToLorebook();
            }
        }), M3E.lpMatchWrap(0, 0, ctx));
        box.addView(outCard, M3E.lpMatchWrap(0, 0, ctx));

        return box;
    }

    private LinearLayout buildExportPanel() {
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);

        LinearLayout card = M3E.heroCard(ctx);
        card.addView(M3E.sectionKicker(ctx, "EXPORT & IMPORT · 角色卡导出与导入"));
        card.addView(M3E.headline(ctx, "标准 SillyTavern 角色卡"), M3E.lpMatchWrap(2, 6, ctx));
        exportSummary = M3E.body(ctx, "");
        card.addView(exportSummary, M3E.lpMatchWrap(0, 14, ctx));

        card.addView(M3E.filledBtn(ctx, "🖼 导出 PNG 角色卡（写入下载目录）", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                host.exportPng();
            }
        }), M3E.lpMatchWrap(0, 10, ctx));

        card.addView(M3E.tonalBtn(ctx, "📄 导出 JSON 角色卡（写入下载目录）", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                host.exportJson();
            }
        }), M3E.lpMatchWrap(0, 10, ctx));

        lastExportText = M3E.caption(ctx, "");
        card.addView(lastExportText, M3E.lpMatchWrap(4, 0, ctx));
        box.addView(card, M3E.lpMatchWrap(0, 12, ctx));

        LinearLayout impCard = M3E.surfaceCard(ctx);
        impCard.addView(M3E.sectionKicker(ctx, "IMPORT & AVATAR · 导入与封面"));
        impCard.addView(M3E.headline(ctx, "文件与头像"), M3E.lpMatchWrap(2, 10, ctx));

        LinearLayout r1 = new LinearLayout(ctx);
        r1.setOrientation(LinearLayout.HORIZONTAL);
        r1.addView(M3E.filledBtn(ctx, "📥 导入 PNG / JSON", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                host.pickImportCard();
            }
        }), M3E.lpWeight(1f, 8, ctx));
        r1.addView(M3E.tonalBtn(ctx, "🖼 选择头像图片", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                host.pickAvatarImage();
            }
        }), M3E.lpWeight(1f, 0, ctx));
        impCard.addView(r1, M3E.lpMatchWrap(0, 8, ctx));

        impCard.addView(M3E.caption(ctx, "导入 PNG 会自动解析 ccv3 / chara 数据块并提取原图作头像；未设头像导出 PNG 时会自动绘制 M3 封面。"),
                M3E.lpMatchWrap(4, 0, ctx));
        box.addView(impCard, M3E.lpMatchWrap(0, 12, ctx));

        LinearLayout legacy = M3E.tonalCard(ctx);
        legacy.addView(M3E.sectionKicker(ctx, "LEGACY WEB TABS · 回到网页版高级模块"));
        legacy.addView(M3E.caption(ctx, "修改会自动同步回网页草稿，点击可直达对应选项卡："), M3E.lpMatchWrap(4, 10, ctx));
        LinearLayout lr = new LinearLayout(ctx);
        lr.setOrientation(LinearLayout.HORIZONTAL);
        lr.addView(M3E.outlinedBtn(ctx, "🧮 MVU", new View.OnClickListener() {
            @Override
            public void onClick(View v) { host.jumpToLegacyTab("mvu"); }
        }), M3E.lpWeight(1f, 6, ctx));
        lr.addView(M3E.outlinedBtn(ctx, "🎨 状态栏", new View.OnClickListener() {
            @Override
            public void onClick(View v) { host.jumpToLegacyTab("sb"); }
        }), M3E.lpWeight(1f, 6, ctx));
        lr.addView(M3E.outlinedBtn(ctx, "⌨ Code", new View.OnClickListener() {
            @Override
            public void onClick(View v) { host.jumpToLegacyTab("code"); }
        }), M3E.lpWeight(1f, 0, ctx));
        legacy.addView(lr, M3E.lpMatchWrap(0, 0, ctx));
        box.addView(legacy, M3E.lpMatchWrap(0, 0, ctx));

        return box;
    }

    private void selectSub(int idx) {
        activeSub = idx;
        for (int i = 0; i < 2; i++) M3E.styleChip(ctx, subChips[i], i == idx);
        personaPanel.setVisibility(idx == 0 ? View.VISIBLE : View.GONE);
        exportPanel.setVisibility(idx == 1 ? View.VISIBLE : View.GONE);
        M3E.springIn(idx == 0 ? personaPanel : exportPanel);
    }

    // ---- Template Library Logic (aligned with src/js/301) ----

    private List<TplItem> loadAllTemplates() {
        List<TplItem> list = new ArrayList<TplItem>();
        String builtinRaw = CardStore.get(ctx, "__ys_persona_tpls");
        if (builtinRaw != null && !builtinRaw.isEmpty()) {
            try {
                JSONArray arr = new JSONArray(builtinRaw);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.optJSONObject(i);
                    if (o == null) continue;
                    TplItem it = new TplItem();
                    it.id = o.optString("id", "builtin:" + i);
                    it.name = o.optString("name", "内置模板 " + (i + 1));
                    it.factoryBody = o.optString("body", "");
                    it.builtin = true;
                    list.add(it);
                }
            } catch (Exception ignored) { }
        }
        String customRaw = CardStore.get(ctx, "stPersonaTpls");
        if (customRaw != null && !customRaw.isEmpty()) {
            try {
                JSONArray arr = new JSONArray(customRaw);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.optJSONObject(i);
                    if (o == null) continue;
                    String id = o.optString("id", "");
                    String name = o.optString("name", "");
                    if (id.isEmpty() || name.isEmpty()) continue;
                    TplItem it = new TplItem();
                    it.id = id;
                    it.name = name;
                    it.factoryBody = o.optString("body", "");
                    it.builtin = false;
                    list.add(it);
                }
            } catch (Exception ignored) { }
        }
        return list;
    }

    private JSONObject loadOverrides() {
        String raw = CardStore.get(ctx, "stPersonaTplDefOv");
        if (raw != null && !raw.isEmpty()) {
            try { return new JSONObject(raw); } catch (Exception ignored) { }
        }
        return new JSONObject();
    }

    private TplItem findTemplate(List<TplItem> list, String id) {
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id.equals(id)) return list.get(i);
        }
        return list.isEmpty() ? null : list.get(0);
    }

    private String effectiveTemplateBody(TplItem item) {
        if (item == null) return "";
        if (item.builtin) {
            JSONObject ov = loadOverrides();
            String custom = ov.optString(item.id, "");
            return custom.trim().isEmpty() ? item.factoryBody : custom;
        }
        return item.factoryBody;
    }

    private void showTemplateMenu(View anchor) {
        final List<TplItem> list = loadAllTemplates();
        if (list.isEmpty()) {
            host.toast("未读取到模板列表，请先从网页版进入一次以同步内置模板");
            return;
        }
        PopupMenu pm = new PopupMenu(ctx, anchor);
        for (int i = 0; i < list.size(); i++) {
            TplItem it = list.get(i);
            String label = (it.builtin ? "[内置] " : "[自定义] ") + it.name;
            pm.getMenu().add(0, i, i, label);
        }
        pm.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() {
            @Override
            public boolean onMenuItemClick(MenuItem item) {
                int idx = item.getItemId();
                if (idx >= 0 && idx < list.size()) {
                    currentTplId = list.get(idx).id;
                    CardStore.putNative(ctx, "stPersonaTplId", currentTplId);
                    refreshTemplateUi();
                }
                return true;
            }
        });
        pm.show();
    }

    private void saveTemplateBody(String body) {
        List<TplItem> list = loadAllTemplates();
        TplItem cur = findTemplate(list, currentTplId);
        if (cur == null) return;
        String safe = body == null ? "" : body;
        if (cur.builtin) {
            // Built-in rule: clearing or matching factory body deletes override key -> falls back cleanly
            JSONObject ov = loadOverrides();
            if (safe.trim().isEmpty() || safe.equals(cur.factoryBody)) {
                ov.remove(cur.id);
                CardStore.putNative(ctx, "stPersonaTplDefOv", ov.toString());
                if (safe.trim().isEmpty()) {
                    M3E.setTextQuiet(etTplBody, cur.factoryBody);
                    host.toast("内置模板已恢复出厂正文");
                }
                tplStateHint.setText("内置模板 · 出厂正文");
            } else {
                try {
                    ov.put(cur.id, safe);
                    CardStore.putNative(ctx, "stPersonaTplDefOv", ov.toString());
                    tplStateHint.setText("内置模板 · 已自定义修改");
                } catch (JSONException ignored) { }
            }
        } else {
            String raw = CardStore.get(ctx, "stPersonaTpls");
            try {
                JSONArray arr = raw != null && !raw.isEmpty() ? new JSONArray(raw) : new JSONArray();
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.optJSONObject(i);
                    if (o != null && cur.id.equals(o.optString("id", ""))) {
                        o.put("body", safe);
                        break;
                    }
                }
                CardStore.putNative(ctx, "stPersonaTpls", arr.toString());
            } catch (Exception ignored) { }
        }
    }

    private void resetCurrentBuiltinTemplate() {
        List<TplItem> list = loadAllTemplates();
        TplItem cur = findTemplate(list, currentTplId);
        if (cur == null) return;
        if (!cur.builtin) {
            currentTplId = "builtin";
            CardStore.putNative(ctx, "stPersonaTplId", currentTplId);
            cur = findTemplate(list, currentTplId);
        }
        if (cur != null) {
            JSONObject ov = loadOverrides();
            ov.remove(cur.id);
            CardStore.putNative(ctx, "stPersonaTplDefOv", ov.toString());
            refreshTemplateUi();
            host.toast("已恢复模板「" + cur.name + "」为出厂默认");
        }
    }

    private void refreshTemplateUi() {
        List<TplItem> list = loadAllTemplates();
        String savedId = CardStore.get(ctx, "stPersonaTplId");
        if (savedId != null && !savedId.isEmpty()) currentTplId = savedId;
        TplItem cur = findTemplate(list, currentTplId);
        if (cur == null) {
            tplPickerBtn.setText("暂无内置模板");
            tplStateHint.setText("请返回网页版加载后再进入");
            return;
        }
        currentTplId = cur.id;
        tplPickerBtn.setText("当前模板：" + cur.name + " ▾");
        String body = effectiveTemplateBody(cur);
        M3E.setTextQuiet(etTplBody, body);
        if (cur.builtin) {
            boolean modified = !body.equals(cur.factoryBody);
            tplStateHint.setText(modified ? "内置模板 · 已修改（清空内容或点击「恢复默认」可还原）" : "内置模板 · 出厂正文");
        } else {
            tplStateHint.setText("自定义模板 · 实时保存");
        }
    }

    private void runGenerate() {
        if (generating) return;
        final String req = etReq.getText() == null ? "" : etReq.getText().toString().trim();
        if (req.isEmpty()) {
            statusMsg.setText("⚠ 请先输入人设要求（例如「冷淡的吸血鬼女仆，喜欢红茶」）。");
            return;
        }
        final String tpl = etTplBody.getText() == null ? "" : etTplBody.getText().toString().trim();
        if (tpl.isEmpty()) {
            statusMsg.setText("⚠ 当前模板正文为空，请填写模板或切换回内置模板。");
            return;
        }

        CardAiClient.Config cfg = CardAiClient.resolveConfig(ctx);
        String notReady = CardAiClient.checkReady(cfg);
        if (notReady != null) {
            statusMsg.setText("⚠ " + notReady);
            return;
        }

        String pushedSys = CardStore.get(ctx, "__ys_persona_sys");
        final String sysPrompt = (pushedSys != null && !pushedSys.trim().isEmpty())
                ? pushedSys
                : "你是角色卡人设写手。严格按用户提供的模板逐项填写，只输出填好的人设本身，用中文。";

        StringBuilder userBuilder = new StringBuilder();
        userBuilder.append("用户的要求：").append(req).append("\n\n");
        String cardName = host.model().getStr("name").trim();
        if (swUseCardName.isChecked() && !cardName.isEmpty()) {
            userBuilder.append("## 这张卡的现状（跟它保持一致，别冲突）\n")
                    .append("这张卡现在的名字：").append(cardName).append("\n\n");
        }
        userBuilder.append("## 模板（照它的结构逐项填）\n").append(tpl);
        final String userPrompt = userBuilder.toString();

        generating = true;
        btnGenerate.setText("⏳ 正在生成人设…");
        btnGenerate.setEnabled(false);
        statusMsg.setText("正在请求 " + cfg.provider + " · " + cfg.model + " …");

        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final String out = CardAiClient.generatePersona(ctx, sysPrompt, userPrompt);
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            generating = false;
                            btnGenerate.setText("✨ 生成人设");
                            btnGenerate.setEnabled(true);
                            if (out == null || out.trim().isEmpty()) {
                                statusMsg.setText("❌ 模型返回内容为空，请调整要求或检查接口配置。");
                            } else {
                                M3E.setTextQuiet(etOutput, out);
                                statusMsg.setText("✅ 生成完成（" + out.length() + " 字）。可微调后写入角色描述或世界书。");
                            }
                        }
                    });
                } catch (final Exception e) {
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            generating = false;
                            btnGenerate.setText("✨ 生成人设");
                            btnGenerate.setEnabled(true);
                            statusMsg.setText("❌ 生成失败：" + (e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName()));
                        }
                    });
                }
            }
        }, "ys-cardm3-persona");
        t.setDaemon(true);
        t.start();
    }

    private void writeOutputToDescription(final boolean replace) {
        final String out = etOutput.getText() == null ? "" : etOutput.getText().toString().trim();
        if (out.isEmpty()) {
            host.toast("暂无可写入的人设内容");
            return;
        }
        String cur = host.model().getStr("description").trim();
        if (replace && !cur.isEmpty()) {
            new AlertDialog.Builder(ctx)
                    .setTitle("覆盖角色描述")
                    .setMessage("当前角色描述已有 " + cur.length() + " 字，确定覆盖吗？")
                    .setNegativeButton("取消", null)
                    .setPositiveButton("覆盖", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            host.model().setStr("description", out);
                            host.flushNow();
                            host.toast("✅ 已覆盖写入角色描述");
                        }
                    })
                    .show();
            return;
        }
        String next = (replace || cur.isEmpty()) ? out : (cur + "\n\n" + out);
        host.model().setStr("description", next);
        host.flushNow();
        host.toast(replace ? "✅ 已写入角色描述" : "✅ 已追加到角色描述末尾");
    }

    private void appendOutputToLorebook() {
        String out = etOutput.getText() == null ? "" : etOutput.getText().toString().trim();
        if (out.isEmpty()) {
            host.toast("暂无可追加的人设内容");
            return;
        }
        String extracted = extractPersonaName(out);
        String name = !extracted.isEmpty() ? extracted : host.model().getStr("name").trim();
        JSONObject entry = CardModel.newBlankLoreEntry();
        try {
            entry.put("comment", name.isEmpty() ? "人设设定" : (name + " · 人设"));
            JSONArray keys = new JSONArray();
            if (!name.isEmpty()) keys.put(name);
            entry.put("keys", keys);
            entry.put("content", out);
            host.model().getArray("bookEntries").put(entry);
            host.model().markDirty();
            host.flushNow();
            host.toast("✅ 已追加为世界书条目" + (name.isEmpty() ? "" : ("「" + name + "」")));
        } catch (JSONException ignored) { }
    }

    private static String extractPersonaName(String text) {
        String norm = text.replace("\r\n", "\n").replace('\r', '\n');
        Matcher m = Pattern.compile("^[ \\t\\-*]*姓名[ \\t]*[:：][ \\t]*(.*)$", Pattern.MULTILINE).matcher(norm);
        if (m.find()) {
            return m.group(1).replaceAll("^[*`\\s]+|[*`\\s]+$", "");
        }
        return "";
    }

    @Override
    public void refresh() {
        CardAiClient.Config cfg = CardAiClient.resolveConfig(ctx);
        String modelShow = (cfg.model == null || cfg.model.isEmpty()) ? "（未选模型）" : cfg.model;
        apiBadge.setText("当前来源：" + cfg.sourceLabel + "\n服务商：" + cfg.provider + " · 协议：" + cfg.proto + "\n模型：" + modelShow);

        refreshTemplateUi();

        CardModel m = host.model();
        String name = m.getStr("name").trim();
        String spec = m.getStr("spec").toUpperCase();
        if (spec.isEmpty()) spec = "V2";
        String kw = "V3".equals(spec) ? "ccv3" : "chara";
        exportSummary.setText("角色：" + (name.isEmpty() ? "未命名角色" : name)
                + " · 规格：" + spec + "（PNG 块 " + kw + "）\n"
                + "世界书 " + m.getArray("bookEntries").length() + " 条 · "
                + "备选开场白 " + m.getArray("alternateGreetings").length() + " 条 · "
                + "正则 " + m.getArray("regex").length() + " 条");
        String last = host.getLastExportSummary();
        lastExportText.setText(last.isEmpty() ? "本次会话尚未导出。" : ("上次导出：" + last));
    }

    @Override
    public boolean onBackPressed() {
        return false;
    }
}
