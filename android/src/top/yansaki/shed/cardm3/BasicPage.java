package top.yansaki.shed.cardm3;

import android.content.Context;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import top.yansaki.shed.R;

/**
 * Basic character settings page with 4 Expressive segmented sections:
 * 身份与规格 / 角色设定 / 提示词 / 元信息.
 */
public final class BasicPage implements CardPage {

    private Context ctx;
    private Host host;
    private int activeSub = 0;

    private final TextView[] subChips = new TextView[4];
    private final LinearLayout[] subPanels = new LinearLayout[4];

    private final TextView[] specChips = new TextView[3];
    private TextView specDesc;

    private EditText etName, etNickname, etCreator, etVersion;
    private EditText etDesc, etPersonality, etScenario, etExample;
    private EditText etSysPrompt, etPostHistory, etDepthPrompt, etDepthNum;
    private final TextView[] roleChips = new TextView[3];
    private EditText etTags, etCreatorNotes, etSource;

    private static final String[] SPEC_IDS = new String[] { "v1", "v2", "v3" };
    private static final String[] SPEC_LABELS = new String[] { "V1 扁平卡", "V2 通用规范", "V3 新规范" };
    private static final String[] SPEC_DESCS = new String[] {
        "V1 传统扁平格式：仅含 name / description / personality / scenario / first_mes / mes_example。",
        "V2（chara_card_v2）最通用：完整支持世界书、正则、系统提示词、备选开场白与元信息。",
        "V3（chara_card_v3）：在 V2 之上新增 nickname、group_only_greetings、source 与时间戳，PNG 写入 ccv3。"
    };
    private static final String[] ROLE_LABELS = new String[] { "System", "User", "Assistant" };

    @Override
    public View build(Context ctx, final Host host) {
        this.ctx = ctx;
        this.host = host;

        LinearLayout root = new LinearLayout(ctx);

        // Segmented sub-navigation chips
        LinearLayout chipRow = new LinearLayout(ctx);
        String[] subNames = new String[] { "📛 身份与规格", "📝 角色设定", "⚙ 提示词", "ℹ 元信息" };
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            TextView ch = M3E.chip(ctx, subNames[i], i == activeSub, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectSub(idx);
                }
            });
            subChips[i] = ch;
            chipRow.addView(ch, M3E.lpWrapWrap(8, ctx));
        }
        root.addView(M3E.chipBar(ctx, chipRow), M3E.lpMatchWrap(4, 14, ctx));

        // ---- Sub 0: Identity & Spec ----
        LinearLayout p0 = M3E.surfaceCard(ctx);
        p0.addView(M3E.sectionKicker(ctx, "IDENTITY · 角色身份与规格"));
        p0.addView(M3E.headline(ctx, "基础身份"), M3E.lpMatchWrap(2, 8, ctx));

        etName = M3E.addLabeledField(ctx, p0, "角色名（name）", "输入角色名称", 1, false,
                new M3E.TextChangeListener() {
                    @Override
                    public void onChanged(String value) {
                        host.model().setStr("name", value);
                        host.refreshHeader();
                        host.scheduleSave();
                    }
                });

        p0.addView(M3E.label(ctx, "角色卡规格（spec）"), M3E.lpMatchWrap(12, 6, ctx));
        LinearLayout specRow = new LinearLayout(ctx);
        specRow.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            TextView sc = M3E.chip(ctx, SPEC_LABELS[i], false, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    host.model().setStr("spec", SPEC_IDS[idx]);
                    updateSpecChips();
                    host.refreshHeader();
                    host.scheduleSave();
                }
            });
            specChips[i] = sc;
            specRow.addView(sc, M3E.lpWrapWrap(8, ctx));
        }
        p0.addView(M3E.chipBar(ctx, specRow), M3E.lpMatchWrap(0, 6, ctx));

        specDesc = M3E.caption(ctx, SPEC_DESCS[1]);
        p0.addView(specDesc, M3E.lpMatchWrap(0, 8, ctx));

        etNickname = M3E.addLabeledField(ctx, p0, "昵称（nickname · V3）", "可选，用于替代 {{char}}", 1, false,
                new M3E.TextChangeListener() {
                    @Override
                    public void onChanged(String value) {
                        host.model().setStr("nickname", value);
                        host.scheduleSave();
                    }
                });
        etCreator = M3E.addLabeledField(ctx, p0, "创作者（creator）", "作者名", 1, false,
                new M3E.TextChangeListener() {
                    @Override
                    public void onChanged(String value) {
                        host.model().setStr("creator", value);
                        host.scheduleSave();
                    }
                });
        etVersion = M3E.addLabeledField(ctx, p0, "版本号（character_version）", "如 1.0", 1, false,
                new M3E.TextChangeListener() {
                    @Override
                    public void onChanged(String value) {
                        host.model().setStr("characterVersion", value);
                        host.scheduleSave();
                    }
                });
        subPanels[0] = p0;
        root.addView(p0, M3E.lpMatchWrap(0, 12, ctx));

        // ---- Sub 1: Character Description ----
        LinearLayout p1 = M3E.surfaceCard(ctx);
        p1.addView(M3E.sectionKicker(ctx, "CHARACTER · 角色设定"));
        p1.addView(M3E.headline(ctx, "人设与背景"), M3E.lpMatchWrap(2, 8, ctx));

        etDesc = M3E.addLabeledField(ctx, p1, "角色描述（description）", "外貌、身份、背景故事、行为逻辑…", 7, false,
                new M3E.TextChangeListener() {
                    @Override
                    public void onChanged(String value) {
                        host.model().setStr("description", value);
                        host.scheduleSave();
                    }
                });
        etPersonality = M3E.addLabeledField(ctx, p1, "性格摘要（personality）", "简短性格关键词或句子", 3, false,
                new M3E.TextChangeListener() {
                    @Override
                    public void onChanged(String value) {
                        host.model().setStr("personality", value);
                        host.scheduleSave();
                    }
                });
        etScenario = M3E.addLabeledField(ctx, p1, "场景设定（scenario）", "当前发生的时间、地点、关系背景", 4, false,
                new M3E.TextChangeListener() {
                    @Override
                    public void onChanged(String value) {
                        host.model().setStr("scenario", value);
                        host.scheduleSave();
                    }
                });
        etExample = M3E.addLabeledField(ctx, p1, "示例对话（mes_example）", "<START>\n{{user}}: …\n{{char}}: …", 5, false,
                new M3E.TextChangeListener() {
                    @Override
                    public void onChanged(String value) {
                        host.model().setStr("mesExample", value);
                        host.scheduleSave();
                    }
                });
        subPanels[1] = p1;
        root.addView(p1, M3E.lpMatchWrap(0, 12, ctx));

        // ---- Sub 2: Prompts ----
        LinearLayout p2 = M3E.surfaceCard(ctx);
        p2.addView(M3E.sectionKicker(ctx, "PROMPTS · 系统与深度提示词"));
        p2.addView(M3E.headline(ctx, "提示词覆盖"), M3E.lpMatchWrap(2, 8, ctx));

        etSysPrompt = M3E.addLabeledField(ctx, p2, "系统提示词（system_prompt）", "覆盖默认系统提示词（留空不覆盖）", 5, false,
                new M3E.TextChangeListener() {
                    @Override
                    public void onChanged(String value) {
                        host.model().setStr("systemPrompt", value);
                        host.scheduleSave();
                    }
                });
        etPostHistory = M3E.addLabeledField(ctx, p2, "历史后指令（post_history_instructions）", "追加在对话历史之后的指令", 5, false,
                new M3E.TextChangeListener() {
                    @Override
                    public void onChanged(String value) {
                        host.model().setStr("postHistoryInstructions", value);
                        host.scheduleSave();
                    }
                });

        p2.addView(M3E.divider(ctx));
        p2.addView(M3E.sectionKicker(ctx, "DEPTH PROMPT · 角色深度注释"));
        etDepthPrompt = M3E.addLabeledField(ctx, p2, "深度提示词（extensions.depth_prompt）", "按深度插入对话中的提示词", 4, false,
                new M3E.TextChangeListener() {
                    @Override
                    public void onChanged(String value) {
                        host.model().setStr("depthPrompt", value);
                        host.scheduleSave();
                    }
                });
        etDepthNum = M3E.addLabeledField(ctx, p2, "插入深度（depth）", "4", 1, true,
                new M3E.TextChangeListener() {
                    @Override
                    public void onChanged(String value) {
                        try {
                            int d = Integer.parseInt(value.trim());
                            host.model().setInt("depthPromptDepth", Math.max(0, Math.min(999, d)));
                            host.scheduleSave();
                        } catch (Exception ignored) { }
                    }
                });

        p2.addView(M3E.label(ctx, "深度提示词角色（role）"), M3E.lpMatchWrap(10, 6, ctx));
        LinearLayout roleRow = new LinearLayout(ctx);
        roleRow.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < 3; i++) {
            final int roleIdx = i;
            TextView rc = M3E.chip(ctx, ROLE_LABELS[i], false, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    host.model().setInt("depthPromptRole", roleIdx);
                    updateRoleChips();
                    host.scheduleSave();
                }
            });
            roleChips[i] = rc;
            roleRow.addView(rc, M3E.lpWrapWrap(8, ctx));
        }
        p2.addView(M3E.chipBar(ctx, roleRow), M3E.lpMatchWrap(0, 4, ctx));
        subPanels[2] = p2;
        root.addView(p2, M3E.lpMatchWrap(0, 12, ctx));

        // ---- Sub 3: Meta ----
        LinearLayout p3 = M3E.surfaceCard(ctx);
        p3.addView(M3E.sectionKicker(ctx, "METADATA · 标签与备注"));
        p3.addView(M3E.headline(ctx, "元信息"), M3E.lpMatchWrap(2, 8, ctx));

        etTags = M3E.addLabeledField(ctx, p3, "标签（tags，逗号分隔）", "例：校园, 治愈, 原创", 2, false,
                new M3E.TextChangeListener() {
                    @Override
                    public void onChanged(String value) {
                        try {
                            host.model().card().put("tags", CardModel.splitCsv(value));
                            host.model().markDirty();
                            host.scheduleSave();
                        } catch (Exception ignored) { }
                    }
                });
        etCreatorNotes = M3E.addLabeledField(ctx, p3, "创作者备注（creator_notes）", "使用说明、推荐模型、开场白简介（不发送给模型）", 6, false,
                new M3E.TextChangeListener() {
                    @Override
                    public void onChanged(String value) {
                        host.model().setStr("creatorNotes", value);
                        host.scheduleSave();
                    }
                });
        etSource = M3E.addLabeledField(ctx, p3, "来源链接（source · V3，逗号分隔）", "可选 URL 或出处", 2, false,
                new M3E.TextChangeListener() {
                    @Override
                    public void onChanged(String value) {
                        try {
                            host.model().card().put("source", CardModel.splitCsv(value));
                            host.model().markDirty();
                            host.scheduleSave();
                        } catch (Exception ignored) { }
                    }
                });
        subPanels[3] = p3;
        root.addView(p3, M3E.lpMatchWrap(0, 12, ctx));

        selectSub(0);
        return M3E.scrollPage(ctx, root);
    }

    private void selectSub(int idx) {
        activeSub = idx;
        for (int i = 0; i < 4; i++) {
            M3E.styleChip(ctx, subChips[i], i == idx);
            subPanels[i].setVisibility(i == idx ? View.VISIBLE : View.GONE);
        }
        M3E.springIn(subPanels[idx]);
    }

    private void updateSpecChips() {
        String spec = host.model().getStr("spec");
        if (spec.isEmpty()) spec = "v2";
        int active = 1;
        for (int i = 0; i < 3; i++) {
            boolean on = SPEC_IDS[i].equals(spec);
            if (on) active = i;
            M3E.styleChip(ctx, specChips[i], on);
        }
        specDesc.setText(SPEC_DESCS[active]);
    }

    private void updateRoleChips() {
        int role = host.model().getInt("depthPromptRole", 0);
        for (int i = 0; i < 3; i++) {
            M3E.styleChip(ctx, roleChips[i], i == role);
        }
    }

    @Override
    public void refresh() {
        CardModel m = host.model();
        M3E.setTextQuiet(etName, m.getStr("name"));
        M3E.setTextQuiet(etNickname, m.getStr("nickname"));
        M3E.setTextQuiet(etCreator, m.getStr("creator"));
        M3E.setTextQuiet(etVersion, m.getStr("characterVersion"));
        updateSpecChips();

        M3E.setTextQuiet(etDesc, m.getStr("description"));
        M3E.setTextQuiet(etPersonality, m.getStr("personality"));
        M3E.setTextQuiet(etScenario, m.getStr("scenario"));
        M3E.setTextQuiet(etExample, m.getStr("mesExample"));

        M3E.setTextQuiet(etSysPrompt, m.getStr("systemPrompt"));
        M3E.setTextQuiet(etPostHistory, m.getStr("postHistoryInstructions"));
        M3E.setTextQuiet(etDepthPrompt, m.getStr("depthPrompt"));
        M3E.setTextQuiet(etDepthNum, String.valueOf(m.getInt("depthPromptDepth", 4)));
        updateRoleChips();

        M3E.setTextQuiet(etTags, CardModel.joinCsv(m.getArray("tags")));
        M3E.setTextQuiet(etCreatorNotes, m.getStr("creatorNotes"));
        M3E.setTextQuiet(etSource, CardModel.joinCsv(m.getArray("source")));
    }

    @Override
    public boolean onBackPressed() {
        return false;
    }
}
