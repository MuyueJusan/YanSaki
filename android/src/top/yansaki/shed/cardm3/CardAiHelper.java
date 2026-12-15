package top.yansaki.shed.cardm3;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.json.JSONTokener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Shared prompt builders, preset loaders, and tolerant JSON extractors for:
 *  - Worldbook batch expansion (src/js/268)
 *  - Worldbook single-entry rewrite (src/js/275)
 *  - Greeting generation with injection-ordered lorebook context (src/js/267 & 269)
 *
 * Presets are pushed from the web page via `__ys_ai_presets` (single source of truth).
 */
public final class CardAiHelper {

    public static final class Preset {
        public String id;
        public String label;
        public String text;

        public Preset(String id, String label, String text) {
            this.id = id;
            this.label = label;
            this.text = text;
        }
    }

    public static final class PromptPlan {
        public String system;
        public String user;
        public int count;
    }

    private static final String[] WI_POS_LABELS = new String[] {
        "角色定义之前", "角色定义之后", "作者注释前", "作者注释后",
        "按深度插入", "示例对话前", "示例对话后", "Outlet"
    };

    private CardAiHelper() { }

    // ---- Preset Loading (from __ys_ai_presets pushed by web shim, with safe fallback) ----

    public static List<Preset> loadReqPresets(Context ctx) {
        List<Preset> list = loadPresetList(ctx, "req");
        if (!list.isEmpty()) return list;
        list.add(new Preset("detail", "详细化", "把每个设定点都展开写透：补具体细节、数字、例子、感官描写，篇幅至少是原素材的三倍。"));
        list.add(new Preset("yaml", "YAML 化", "content 用 YAML 组织（键: 值、列表、嵌套），缩进两个空格、不要用 Tab，字段名用英文小写下划线，值用中文。"));
        list.add(new Preset("struct", "结构化", "content 按「概览 / 细节 / 交互 / 备注」四段组织，每段用一行小标题开头。"));
        list.add(new Preset("tighten", "精简", "只保留信息量最大的部分，删掉形容词堆砌和重复表述，每条正文控制在 120 字以内。"));
        list.add(new Preset("flavor", "润色语气", "不改变事实的前提下润色措辞，让文字更有画面感和代入感。"));
        list.add(new Preset("keys", "优化关键词", "给每条配 3~6 个精准触发词，必须是会真实出现在对话里的具体名词，不要用「的」「我」「很」这类泛词。"));
        list.add(new Preset("zh", "中文输出", "除字段名之外全部用简体中文，不要夹英文句子或英文单词。"));
        return list;
    }

    public static List<Preset> loadMoodPresets(Context ctx) {
        List<Preset> list = loadPresetList(ctx, "mood");
        if (!list.isEmpty()) return list;
        list.add(new Preset("auto", "不指定", ""));
        list.add(new Preset("daily", "日常温馨", ""));
        list.add(new Preset("heal", "治愈温柔", ""));
        list.add(new Preset("tense", "紧张悬疑", ""));
        list.add(new Preset("dark", "黑暗沉重", ""));
        list.add(new Preset("funny", "搞笑轻松", ""));
        list.add(new Preset("romance", "浪漫暧昧", ""));
        list.add(new Preset("epic", "史诗壮阔", ""));
        return list;
    }

    public static List<Preset> loadFormatPresets(Context ctx) {
        List<Preset> list = loadPresetList(ctx, "format");
        if (!list.isEmpty()) return list;
        list.add(new Preset("plain", "纯文本", "自然段落，不要任何标记符号，不要小标题。"));
        list.add(new Preset("yaml", "YAML", "YAML 结构，缩进两个空格，不要用 Tab，不要注释。"));
        list.add(new Preset("md", "Markdown", "Markdown，小标题用 ###，要点用 - 开头。"));
        list.add(new Preset("list", "分点列表", "每条一行，用「· 」开头，一行只说一个信息点。"));
        list.add(new Preset("kv", "键值对", "「键：值」逐行排列，键用中文，值尽量短。"));
        return list;
    }

    private static List<Preset> loadPresetList(Context ctx, String key) {
        List<Preset> out = new ArrayList<Preset>();
        String raw = CardStore.get(ctx, "__ys_ai_presets");
        if (raw == null || raw.isEmpty()) return out;
        try {
            JSONObject root = new JSONObject(raw);
            JSONArray arr = root.optJSONArray(key);
            if (arr == null) return out;
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                String id = o.optString("id", "");
                String label = o.optString("label", "");
                if (!id.isEmpty() && !label.isEmpty()) {
                    out.add(new Preset(id, label, o.optString("text", "")));
                }
            }
        } catch (Exception ignored) { }
        return out;
    }

    public static String posLabel(int pos) {
        if (pos >= 0 && pos < WI_POS_LABELS.length) return WI_POS_LABELS[pos];
        return "位置 " + pos;
    }

    public static String moodText(List<Preset> moods, String moodId, String moodFree) {
        if ("free".equals(moodId)) {
            return moodFree == null ? "" : moodFree.trim();
        }
        if ("auto".equals(moodId) || moodId == null || moodId.isEmpty()) return "";
        for (int i = 0; i < moods.size(); i++) {
            if (moods.get(i).id.equals(moodId)) return moods.get(i).label;
        }
        return "";
    }

    public static String formatText(List<Preset> fmts, String fmtId) {
        for (int i = 0; i < fmts.size(); i++) {
            if (fmts.get(i).id.equals(fmtId) && !fmts.get(i).text.isEmpty()) {
                return fmts.get(i).text;
            }
        }
        return "自然段落。";
    }

    // ---- Context Summaries (matches src/js/264, 267, 275) ----

    public static String buildCardBrief(CardModel model, int maxLen) {
        int n = Math.max(80, maxLen);
        List<String> lines = new ArrayList<String>();
        addBriefLine(lines, "角色名", model.getStr("name"), n);
        addBriefLine(lines, "昵称", model.getStr("nickname"), n);
        addBriefLine(lines, "角色描述", model.getStr("description"), n);
        addBriefLine(lines, "性格", model.getStr("personality"), n);
        addBriefLine(lines, "场景", model.getStr("scenario"), n);
        addBriefLine(lines, "系统提示词", model.getStr("systemPrompt"), n);
        addBriefLine(lines, "作者备注", model.getStr("creatorNotes"), n);
        addBriefLine(lines, "现有开场白", model.getStr("firstMes"), n);
        return joinLines(lines, "\n");
    }

    private static void addBriefLine(List<String> lines, String label, String val, int maxLen) {
        if (val == null) return;
        String t = val.trim();
        if (t.isEmpty()) return;
        if (t.length() > maxLen) t = t.substring(0, maxLen) + "…";
        lines.add(label + "：" + t);
    }

    public static String buildBookBrief(CardModel model, int limit) {
        JSONArray list = model.getArray("bookEntries");
        int max = Math.min(list.length(), Math.max(1, limit));
        if (max == 0) return "";
        List<String> lines = new ArrayList<String>();
        for (int i = 0; i < max; i++) {
            JSONObject e = list.optJSONObject(i);
            if (e == null) continue;
            String body = e.optString("content", "").replaceAll("\\s+", " ").trim();
            if (body.length() > 160) body = body.substring(0, 160) + "…";
            String comment = e.optString("comment", "").trim();
            String keys = joinArrayWith(e.optJSONArray("keys"), "、");
            StringBuilder sb = new StringBuilder();
            sb.append("[").append(i + 1).append("] ").append(comment.isEmpty() ? "（无备注）" : comment);
            if (!keys.isEmpty()) sb.append(" | 关键词：").append(keys);
            sb.append(" | ").append(body);
            lines.add(sb.toString());
        }
        return joinLines(lines, "\n");
    }

    private static final class IndexedEntry {
        JSONObject e;
        int index;
        int rank;
    }

    private static int posRank(int p) {
        if (p == 0) return 0;
        if (p == 1) return 1;
        if (p == 2) return 2;
        if (p == 3) return 3;
        if (p == 4) return 4;
        if (p == 5) return 5;
        if (p == 6) return 6;
        return 9;
    }

    public static int countInjectEntries(CardModel model, boolean includeDisabled) {
        return collectInjectRows(model, includeDisabled).size();
    }

    private static List<IndexedEntry> collectInjectRows(CardModel model, boolean includeDisabled) {
        JSONArray list = model.getArray("bookEntries");
        List<IndexedEntry> rows = new ArrayList<IndexedEntry>();
        for (int i = 0; i < list.length(); i++) {
            JSONObject e = list.optJSONObject(i);
            if (e == null) continue;
            if (!includeDisabled && !e.optBoolean("enabled", true)) continue;
            int pos = e.optInt("position", 0);
            if (pos == 7) continue; // Outlet skipped
            if (e.optString("content", "").trim().isEmpty()) continue;
            IndexedEntry row = new IndexedEntry();
            row.e = e;
            row.index = i;
            row.rank = posRank(pos);
            rows.add(row);
        }
        Collections.sort(rows, new Comparator<IndexedEntry>() {
            @Override
            public int compare(IndexedEntry a, IndexedEntry b) {
                if (a.rank != b.rank) return a.rank - b.rank;
                int pa = a.e.optInt("position", 0);
                if (pa == 4) {
                    int da = a.e.optInt("depth", 4);
                    int db = b.e.optInt("depth", 4);
                    if (da != db) return db - da; // higher depth first
                }
                int oa = a.e.optInt("order", 100);
                int ob = b.e.optInt("order", 100);
                if (oa != ob) return oa - ob;
                return a.index - b.index;
            }
        });
        return rows;
    }

    public static String buildInjectText(CardModel model, boolean includeDisabled) {
        List<IndexedEntry> rows = collectInjectRows(model, includeDisabled);
        if (rows.isEmpty()) return "";
        List<String> blocks = new ArrayList<String>();
        for (int n = 0; n < rows.size(); n++) {
            JSONObject e = rows.get(n).e;
            int pos = e.optInt("position", 0);
            StringBuilder head = new StringBuilder();
            head.append("[").append(n + 1).append("] ").append(posLabel(pos));
            if (pos == 4) head.append(" 深度 ").append(e.optInt("depth", 4));
            head.append(" · 顺序 ").append(e.optInt("order", 100));
            if (e.optBoolean("constant", false)) {
                head.append(" · 常驻");
            } else {
                String k = joinArrayWith(e.optJSONArray("keys"), "、");
                head.append(" · 关键词触发：").append(k.isEmpty() ? "（无关键词）" : k);
            }
            if (!e.optBoolean("enabled", true)) head.append(" · ⚠ 已停用");
            head.append("\n").append(e.optString("content", "").trim());
            blocks.add(head.toString());
        }
        return joinLines(blocks, "\n\n");
    }

    public static int countEntryRefs(CardModel model, JSONObject target, String scope) {
        return collectEntryRefs(model, target, scope).size();
    }

    private static List<JSONObject> collectEntryRefs(CardModel model, JSONObject target, String scope) {
        List<JSONObject> out = new ArrayList<JSONObject>();
        if (target == null) return out;
        String tid = target.optString("id", "");
        String tg = target.optString("group", "").trim();
        String effScope = ("same".equals(scope) && tg.isEmpty()) ? "on" : scope;
        JSONArray list = model.getArray("bookEntries");
        for (int i = 0; i < list.length(); i++) {
            JSONObject e = list.optJSONObject(i);
            if (e == null) continue;
            if (!tid.isEmpty() && tid.equals(e.optString("id", ""))) continue;
            if (e.optString("content", "").trim().isEmpty()
                    && (e.optJSONArray("keys") == null || e.optJSONArray("keys").length() == 0)) {
                continue;
            }
            if ("on".equals(effScope) && !e.optBoolean("enabled", true)) continue;
            if ("same".equals(effScope) && !tg.equals(e.optString("group", "").trim())) continue;
            out.add(e);
        }
        return out;
    }

    public static String buildEntryRefText(CardModel model, JSONObject target, String scope) {
        List<JSONObject> rows = collectEntryRefs(model, target, scope);
        if (rows.isEmpty()) return "";
        int max = Math.min(rows.size(), 40);
        List<String> lines = new ArrayList<String>();
        for (int i = 0; i < max; i++) {
            JSONObject e = rows.get(i);
            String body = e.optString("content", "").replaceAll("\\s+", " ").trim();
            if (body.length() > 200) body = body.substring(0, 200) + "…";
            String comment = e.optString("comment", "").trim();
            String keys = joinArrayWith(e.optJSONArray("keys"), "、");
            int pos = e.optInt("position", 0);
            StringBuilder sb = new StringBuilder();
            sb.append("· ").append(comment.isEmpty() ? "（无备注）" : comment);
            if (!keys.isEmpty()) sb.append("｜关键词：").append(keys);
            sb.append("｜").append(posLabel(pos));
            if (pos == 4) sb.append(" 深度 ").append(e.optInt("depth", 4));
            if (!e.optBoolean("enabled", true)) sb.append("（已停用）");
            sb.append("\n  ").append(body);
            lines.add(sb.toString());
        }
        return joinLines(lines, "\n");
    }

    public static String buildEntryBrief(JSONObject e, int maxLen) {
        String body = e.optString("content", "");
        if (body.length() > maxLen) body = body.substring(0, maxLen) + "…";
        int pos = e.optInt("position", 0);
        List<String> lines = new ArrayList<String>();
        String comment = e.optString("comment", "").trim();
        lines.add("备注：" + (comment.isEmpty() ? "（没写）" : comment));
        String keys = joinArrayWith(e.optJSONArray("keys"), "、");
        lines.add("关键词：" + (keys.isEmpty() ? "（空）" : keys));
        String sk = joinArrayWith(e.optJSONArray("secondaryKeys"), "、");
        if (!sk.isEmpty()) lines.add("次关键词：" + sk);
        StringBuilder p = new StringBuilder();
        p.append("位置：").append(posLabel(pos));
        if (pos == 4) p.append("（深度 ").append(e.optInt("depth", 4)).append("）");
        p.append(" · 顺序 ").append(e.optInt("order", 100));
        if (e.optBoolean("constant", false)) p.append(" · 常驻");
        if (!e.optBoolean("enabled", true)) p.append(" · 已停用");
        lines.add(p.toString());
        String group = e.optString("group", "").trim();
        if (!group.isEmpty()) lines.add("包含组：" + group);
        lines.add("正文：\n" + (body.isEmpty() ? "（空）" : body));
        return joinLines(lines, "\n");
    }

    // ---- Prompt Plans (exact parity with src/js/268, 269, 275) ----

    public static PromptPlan buildExpandPlan(Context ctx, CardModel model,
                                             String sourceMode, String freeInput, boolean keepBook,
                                             int countRaw, List<String> reqIds, String reqFree,
                                             String moodId, String moodFree, String formatId) {
        int count = Math.max(1, Math.min(20, countRaw));
        List<String> src = new ArrayList<String>();
        if ("card".equals(sourceMode) || "book".equals(sourceMode)) {
            String brief = buildCardBrief(model, 1200);
            if (!brief.isEmpty()) src.add("【角色卡设定】\n" + brief);
        }
        if ("book".equals(sourceMode)) {
            String bk = buildBookBrief(model, 60);
            if (!bk.isEmpty()) src.add("【已有世界书条目】\n" + bk);
        }
        if ("free".equals(sourceMode)) {
            String f = freeInput == null ? "" : freeInput.trim();
            if (!f.isEmpty()) src.add("【素材】\n" + f);
        }
        if (!"book".equals(sourceMode) && keepBook) {
            String bk = buildBookBrief(model, 60);
            if (!bk.isEmpty()) src.add("【已有世界书条目（务必不要和它们重复）】\n" + bk);
        }

        List<Preset> allReqs = loadReqPresets(ctx);
        List<String> reqTexts = new ArrayList<String>();
        if (reqIds != null) {
            for (int i = 0; i < reqIds.size(); i++) {
                String id = reqIds.get(i);
                for (int j = 0; j < allReqs.size(); j++) {
                    if (allReqs.get(j).id.equals(id)) {
                        reqTexts.add(allReqs.get(j).text);
                        break;
                    }
                }
            }
        }
        if (reqFree != null && !reqFree.trim().isEmpty()) {
            reqTexts.add(reqFree.trim());
        }

        String mood = moodText(loadMoodPresets(ctx), moodId, moodFree);
        String fmt = formatText(loadFormatPresets(ctx), formatId);

        String sys = "你是一位 SillyTavern 角色卡的世界书作者。你的任务是把给定的设定素材扩写成世界书条目。\n\n"
                + "【输出格式（必须严格遵守）】\n"
                + "只输出一个 JSON 对象。不要任何解释、寒暄、前后缀，不要 Markdown 围栏。结构：\n"
                + "{\"entries\":[{\"comment\":\"备注\",\"keys\":[\"关键词1\",\"关键词2\"],\"secondary_keys\":[],"
                + "\"content\":\"条目正文\",\"constant\":false,\"position\":0,\"depth\":4,\"order\":100}]}\n\n"
                + "【字段说明】\n"
                + "· comment：给自己看的备注，一句话，不超过 12 个字。\n"
                + "· keys：触发关键词，3~6 个。必须是会真实出现在对话里的具体名词；不要用「的」「我」「很」「然后」这类泛词。\n"
                + "· secondary_keys：次关键词，没有就留空数组。\n"
                + "· content：条目正文，写法见下面「正文格式」。\n"
                + "· constant：true = 常驻（不看关键词一直生效），false = 靠关键词触发。\n"
                + "· position：0 = 角色定义之前，1 = 角色定义之后，4 = 按深度插入对话。\n"
                + "· depth：只在 position = 4 时有意义，表示插到倒数第几条消息之前，一般 3~6。\n"
                + "· order：插入顺序，默认 100，数字越大越靠后。\n"
                + "· entries 数组的元素个数必须**正好 " + count + " 个**，不能多也不能少。\n"
                + "· 条目之间不要互相重复，也不要和「已有世界书条目」重复。";

        List<String> u = new ArrayList<String>();
        u.add(!src.isEmpty() ? ("【素材】\n" + joinLines(src, "\n\n"))
                : "【素材】\n（没有给出素材。请只根据角色名做最保守的合理发挥，不要编造具体设定。）");
        if (!reqTexts.isEmpty()) {
            StringBuilder rb = new StringBuilder("【扩写要求】\n");
            for (int i = 0; i < reqTexts.size(); i++) {
                if (i > 0) rb.append('\n');
                rb.append(i + 1).append(". ").append(reqTexts.get(i));
            }
            u.add(rb.toString());
        }
        u.add("【氛围】\n" + (mood.isEmpty() ? "不指定，从素材里自己判断，并保持全篇一致。" : mood));
        u.add("【正文格式】\n" + fmt);
        u.add("【条数】\n正好 " + count + " 条。");

        PromptPlan plan = new PromptPlan();
        plan.system = sys;
        plan.user = joinLines(u, "\n\n");
        plan.count = count;
        return plan;
    }

    public static PromptPlan buildEntryRewritePlan(Context ctx, CardModel model, JSONObject target,
                                                   boolean useRef, String refScope, boolean keepMeta,
                                                   List<String> reqIds, String reqFree,
                                                   String moodId, String moodFree, String formatId) {
        String refText = useRef ? buildEntryRefText(model, target, refScope) : "";
        List<Preset> allReqs = loadReqPresets(ctx);
        List<String> reqTexts = new ArrayList<String>();
        if (reqIds != null) {
            for (int i = 0; i < reqIds.size(); i++) {
                String id = reqIds.get(i);
                for (int j = 0; j < allReqs.size(); j++) {
                    if (allReqs.get(j).id.equals(id)) {
                        reqTexts.add(allReqs.get(j).text);
                        break;
                    }
                }
            }
        }
        if (reqFree != null && !reqFree.trim().isEmpty()) {
            reqTexts.add(reqFree.trim());
        }
        String mood = moodText(loadMoodPresets(ctx), moodId, moodFree);
        String fmt = formatText(loadFormatPresets(ctx), formatId);

        String sys = "你是一位 SillyTavern 角色卡的世界书作者。现在只改写**一条**世界书条目。\n\n"
                + "【输出格式（必须严格遵守）】\n"
                + "只输出一个 JSON 对象。不要任何解释、寒暄、前后缀，不要 Markdown 围栏。结构：\n"
                + "{\"comment\":\"备注\",\"keys\":[\"关键词1\",\"关键词2\"],\"secondary_keys\":[],"
                + "\"content\":\"条目正文\",\"constant\":false,\"position\":0,\"depth\":4,\"order\":100}\n\n"
                + "【字段说明】\n"
                + "· comment：给自己看的备注，一句话，不超过 12 个字。\n"
                + "· keys：触发关键词，3~6 个。必须是会真实出现在对话里的具体名词；不要用「的」「我」「很」「然后」这类泛词。\n"
                + "· content：条目正文，写法见下面「正文格式」。\n"
                + "· constant：true = 常驻（不看关键词一直生效），false = 靠关键词触发。\n"
                + "· position：0 = 角色定义之前，1 = 角色定义之后，4 = 按深度插入对话。\n"
                + "· depth：只在 position = 4 时有意义，一般 3~6。\n"
                + "· order：插入顺序，默认 100。\n"
                + "· **只输出这一个对象，不要包成数组。**";

        List<String> u = new ArrayList<String>();
        u.add("【要改写的条目】\n" + buildEntryBrief(target, 2000));
        if (!refText.isEmpty()) {
            u.add("【其他世界书条目（参考用 —— 不要和它们写重，也不要和它们写串）】\n" + refText);
        }
        if (!reqTexts.isEmpty()) {
            StringBuilder rb = new StringBuilder("【改写要求】\n");
            for (int i = 0; i < reqTexts.size(); i++) {
                if (i > 0) rb.append('\n');
                rb.append(i + 1).append(". ").append(reqTexts.get(i));
            }
            u.add(rb.toString());
        }
        u.add("【氛围】\n" + (mood.isEmpty() ? "不指定，跟着原条目走。" : mood));
        u.add("【正文格式】\n" + fmt);
        if (keepMeta) {
            u.add("【额外约束】\n用户会保留原条目的关键词 / 位置 / 深度 / 顺序，所以 keys / position / depth / order 照抄原条目即可，把力气全花在 content 上。");
        }

        PromptPlan plan = new PromptPlan();
        plan.system = sys;
        plan.user = joinLines(u, "\n\n");
        plan.count = 1;
        return plan;
    }

    public static PromptPlan buildGreetPlan(Context ctx, CardModel model,
                                            int countRaw, int lenRaw, boolean includeDisabled,
                                            String moodId, String moodFree, String extra) {
        int count = Math.max(1, Math.min(5, countRaw));
        int len = Math.max(100, Math.min(3000, lenRaw));
        String inject = buildInjectText(model, includeDisabled);
        String mood = moodText(loadMoodPresets(ctx), moodId, moodFree);

        String sys = "你是一位 SillyTavern 角色卡的作者。请根据角色设定与世界观，写开场白（first_mes）——\n"
                + "也就是玩家打开这张卡时看到的第一条消息。\n\n"
                + "【输出格式（必须严格遵守）】\n"
                + "只输出一个 JSON 对象。不要任何解释、寒暄、前后缀，不要 Markdown 围栏。结构：\n"
                + "{\"greetings\":[\"第一段开场白\",\"第二段开场白\"]}\n\n"
                + "【写作要求】\n"
                + "· 站在角色的视角写，可以第二人称也可以第三人称。\n"
                + "· **不要替玩家说话，也不要替玩家决定动作或心理活动。**\n"
                + "· 动作、神态、环境描写放在 *星号* 里。用 {{user}} 指玩家、{{char}} 指角色。\n"
                + "· 开头先立画面：场景、时间、角色的状态，然后再让角色开口。\n"
                + "· 结尾留一个钩子，给玩家回话的空间，不要把事情写死、不要提前推进剧情。\n"
                + "· 每段大约 " + len + " 字，不要太短。\n"
                + "· greetings 数组的元素个数必须**正好 " + count + " 个**，段与段之间场景或切入点要有明显区别，不要只是换几句台词。";

        List<String> u = new ArrayList<String>();
        String brief = buildCardBrief(model, 1500);
        if (!brief.isEmpty()) u.add("【角色卡设定】\n" + brief);
        u.add("【世界观 / 世界书注入】\n"
                + (inject.isEmpty() ? "（这张卡还没有可用的世界书条目。）" : inject)
                + "\n\n上面是按运行时顺序排好的 —— 开场时对话里只有这一条开场白，所以所有「按深度插入」的条目都会插在它之前，这里已经按深度从大到小排给你了。");
        u.add("【氛围】\n" + (mood.isEmpty() ? "不指定，从角色设定里自己判断，并保持全篇一致。" : mood));
        if (extra != null && !extra.trim().isEmpty()) {
            u.add("【额外要求】\n" + extra.trim());
        }
        u.add("【条数】\n正好 " + count + " 段。");

        PromptPlan plan = new PromptPlan();
        plan.system = sys;
        plan.user = joinLines(u, "\n\n");
        plan.count = count;
        return plan;
    }

    // ---- Tolerant JSON Extraction (matches stAiJsonOf in src/js/264) ----

    public static Object extractJson(String raw) throws JSONException {
        if (raw == null || raw.trim().isEmpty()) {
            throw new JSONException("模型返回内容为空");
        }
        String t = raw.trim();
        Matcher fence = Pattern.compile("```(?:json|yaml|javascript|js)?\\s*([\\s\\S]*?)```",
                Pattern.CASE_INSENSITIVE).matcher(t);
        if (fence.find()) {
            t = fence.group(1).trim();
        }
        Object parsed = tryParseJson(t);
        if (parsed != null) return parsed;
        parsed = tryParseJson(repairTrailingCommas(t));
        if (parsed != null) return parsed;

        int i1 = t.indexOf('{');
        int i2 = t.lastIndexOf('}');
        if (i1 >= 0 && i2 > i1) {
            String sub = t.substring(i1, i2 + 1);
            parsed = tryParseJson(sub);
            if (parsed != null) return parsed;
            parsed = tryParseJson(repairTrailingCommas(sub));
            if (parsed != null) return parsed;
        }
        int j1 = t.indexOf('[');
        int j2 = t.lastIndexOf(']');
        if (j1 >= 0 && j2 > j1) {
            String sub = t.substring(j1, j2 + 1);
            parsed = tryParseJson(sub);
            if (parsed != null) return parsed;
            parsed = tryParseJson(repairTrailingCommas(sub));
            if (parsed != null) return parsed;
        }
        throw new JSONException("模型未返回有效的 JSON 格式");
    }

    private static String repairTrailingCommas(String s) {
        return s.replaceAll(",(\\s*[}\\]])", "$1");
    }

    private static Object tryParseJson(String s) {
        if (s == null || s.isEmpty()) return null;
        try {
            Object v = new JSONTokener(s).nextValue();
            if (v instanceof JSONObject || v instanceof JSONArray || v instanceof String) {
                return v;
            }
        } catch (Exception ignored) { }
        return null;
    }

    private static JSONArray pickArray(Object v, String[] keys) {
        if (v instanceof JSONArray) return (JSONArray) v;
        if (!(v instanceof JSONObject)) return null;
        JSONObject obj = (JSONObject) v;
        for (int i = 0; i < keys.length; i++) {
            JSONArray a = obj.optJSONArray(keys[i]);
            if (a != null) return a;
        }
        String[] extras = new String[] { "entries", "items", "list", "data", "results" };
        for (int i = 0; i < extras.length; i++) {
            JSONArray a = obj.optJSONArray(extras[i]);
            if (a != null) return a;
        }
        return null;
    }

    public static List<JSONObject> parseExpandEntries(String raw) throws Exception {
        Object val = extractJson(raw);
        JSONArray arr = pickArray(val, new String[] { "entries", "items", "list", "data" });
        if (arr == null || arr.length() == 0) {
            throw new IllegalArgumentException("返回 JSON 缺少条目数组（entries）");
        }
        List<JSONObject> out = new ArrayList<JSONObject>();
        for (int i = 0; i < arr.length(); i++) {
            JSONObject item = arr.optJSONObject(i);
            JSONObject norm = entryFromAi(item);
            if (norm != null) out.add(norm);
        }
        if (out.isEmpty()) {
            throw new IllegalArgumentException("解析得到的条目均为空（既无正文也无关键词）");
        }
        return out;
    }

    public static JSONObject parseSingleEntry(String raw) throws Exception {
        Object val = extractJson(raw);
        JSONObject obj = null;
        if (val instanceof JSONArray && ((JSONArray) val).length() > 0) {
            obj = ((JSONArray) val).optJSONObject(0);
        } else if (val instanceof JSONObject) {
            JSONObject root = (JSONObject) val;
            if (root.optJSONObject("entry") != null) obj = root.optJSONObject("entry");
            else if (root.optJSONArray("entries") != null && root.optJSONArray("entries").length() > 0) {
                obj = root.optJSONArray("entries").optJSONObject(0);
            } else if (root.optJSONArray("items") != null && root.optJSONArray("items").length() > 0) {
                obj = root.optJSONArray("items").optJSONObject(0);
            } else {
                obj = root;
            }
        }
        JSONObject one = entryFromAi(obj);
        if (one == null) {
            throw new IllegalArgumentException("解析得到的条目为空（既无正文也无关键词）");
        }
        return one;
    }

    public static List<String> parseGreetings(String raw) throws Exception {
        Object val = extractJson(raw);
        JSONArray arr = pickArray(val, new String[] { "greetings", "messages", "items", "list" });
        List<String> out = new ArrayList<String>();
        if (arr != null) {
            for (int i = 0; i < arr.length(); i++) {
                Object g = arr.opt(i);
                String text = "";
                if (g instanceof JSONObject) {
                    JSONObject go = (JSONObject) g;
                    text = go.optString("content", go.optString("text", go.optString("mes", "")));
                } else if (g != null) {
                    text = String.valueOf(g);
                }
                text = text.trim();
                if (!text.isEmpty()) out.add(text);
            }
        } else if (val instanceof String) {
            String s = ((String) val).trim();
            if (!s.isEmpty()) out.add(s);
        } else if (val instanceof JSONObject) {
            JSONObject o = (JSONObject) val;
            String s = o.optString("greeting", o.optString("first_mes", o.optString("content", ""))).trim();
            if (!s.isEmpty()) out.add(s);
        }
        if (out.isEmpty()) {
            throw new IllegalArgumentException("返回 JSON 缺少可用开场白数组（greetings）");
        }
        return out;
    }

    public static JSONObject entryFromAi(JSONObject a) {
        if (a == null) return null;
        JSONObject e = CardModel.newBlankLoreEntry();
        try {
            String comment = a.optString("comment", a.optString("name", a.optString("title", "")));
            if (comment.length() > 200) comment = comment.substring(0, 200);
            String content = a.optString("content", a.optString("text", a.optString("body", "")));
            JSONArray keys = parseKeyList(a.has("keys") ? a.opt("keys") : a.opt("key"));
            JSONArray secKeys = parseKeyList(a.has("secondary_keys") ? a.opt("secondary_keys")
                    : (a.has("secondaryKeys") ? a.opt("secondaryKeys") : a.opt("keysecondary")));
            boolean constant = a.optBoolean("constant", false);
            int pos = a.optInt("position", 0);
            if (pos < 0 || pos > 7) pos = 0;
            int depth = Math.max(0, Math.min(999, a.optInt("depth", 4)));
            int order = Math.max(0, Math.min(999999, a.optInt("order", 100)));
            boolean enabled = !a.has("enabled") || a.optBoolean("enabled", true);

            if (content.trim().isEmpty() && keys.length() == 0 && !constant) return null;

            e.put("comment", comment);
            e.put("content", content);
            e.put("keys", keys);
            e.put("secondaryKeys", secKeys);
            e.put("constant", constant);
            e.put("position", pos);
            e.put("depth", depth);
            e.put("order", order);
            e.put("enabled", enabled);
            return e;
        } catch (JSONException ex) {
            return null;
        }
    }

    private static JSONArray parseKeyList(Object v) {
        JSONArray out = new JSONArray();
        List<String> seen = new ArrayList<String>();
        if (v instanceof JSONArray) {
            JSONArray arr = (JSONArray) v;
            for (int i = 0; i < arr.length(); i++) {
                String s = arr.optString(i, "").trim();
                if (!s.isEmpty() && !seen.contains(s)) {
                    seen.add(s);
                    out.put(s);
                }
            }
        } else if (v instanceof String) {
            String[] parts = ((String) v).split("[\\n,，、;；]+");
            for (int i = 0; i < parts.length; i++) {
                String s = parts[i].trim();
                if (!s.isEmpty() && !seen.contains(s)) {
                    seen.add(s);
                    out.put(s);
                }
            }
        }
        return out;
    }

    public static void copyToClipboard(Context ctx, String label, String text) {
        ClipboardManager cm = (ClipboardManager) ctx.getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText(label, text == null ? "" : text));
        }
    }

    public static String joinArrayWith(JSONArray arr, String sep) {
        if (arr == null || arr.length() == 0) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < arr.length(); i++) {
            String s = arr.optString(i, "").trim();
            if (s.isEmpty()) continue;
            if (sb.length() > 0) sb.append(sep);
            sb.append(s);
        }
        return sb.toString();
    }

    private static String joinLines(List<String> lines, String sep) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lines.size(); i++) {
            if (i > 0) sb.append(sep);
            sb.append(lines.get(i));
        }
        return sb.toString();
    }
}
