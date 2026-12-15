package top.yansaki.shed.cardm3;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import top.yansaki.shed.R;

/**
 * Home overview page: Hero card with avatar + live stats + quick actions + honest legacy tab handoff.
 */
public final class HomePage implements CardPage {

    private Host host;
    private Context ctx;
    private ImageView avatarView;
    private TextView avatarInitial;
    private TextView heroName;
    private TextView heroMeta;
    private TextView specBadge;
    private TextView statBook;
    private TextView statGreet;
    private TextView statRegex;

    @Override
    public View build(Context ctx, final Host host) {
        this.ctx = ctx;
        this.host = host;

        LinearLayout root = new LinearLayout(ctx);

        // ---- Expressive Hero Card ----
        LinearLayout hero = M3E.heroCard(ctx);
        LinearLayout topRow = new LinearLayout(ctx);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);

        // Avatar container (76dp rounded square)
        LinearLayout avWrap = new LinearLayout(ctx);
        avWrap.setGravity(Gravity.CENTER);
        avWrap.setBackgroundResource(R.drawable.m3e_card);
        avWrap.setClipToOutline(true);
        int avSize = M3E.dp(ctx, 78);
        LinearLayout.LayoutParams avLp = new LinearLayout.LayoutParams(avSize, avSize);
        avLp.rightMargin = M3E.dp(ctx, 16);

        avatarView = new ImageView(ctx);
        avatarView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        avatarView.setVisibility(View.GONE);
        avWrap.addView(avatarView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        avatarInitial = M3E.text(ctx, "卡", 28f, R.color.m3e_primary, true);
        avatarInitial.setGravity(Gravity.CENTER);
        avWrap.addView(avatarInitial);
        avWrap.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                host.pickAvatarImage();
            }
        });
        topRow.addView(avWrap, avLp);

        LinearLayout info = new LinearLayout(ctx);
        info.setOrientation(LinearLayout.VERTICAL);
        specBadge = M3E.badge(ctx, "V2", R.drawable.m3e_btn_filled, R.color.m3e_on_primary);
        info.addView(specBadge, M3E.lpWrapWrap(0, ctx));

        heroName = M3E.text(ctx, "未命名角色卡", 22f, R.color.m3e_on_primary_container, true);
        info.addView(heroName, M3E.lpMatchWrap(6, 2, ctx));

        heroMeta = M3E.text(ctx, "点击头像可更换封面图片", 12.5f, R.color.m3e_on_primary_container, false);
        heroMeta.setAlpha(0.82f);
        info.addView(heroMeta, M3E.lpMatchWrap(0, 0, ctx));

        topRow.addView(info, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        hero.addView(topRow, M3E.lpMatchWrap(0, 14, ctx));

        // Stats row (3 expressive tonal tiles)
        LinearLayout stats = new LinearLayout(ctx);
        stats.setOrientation(LinearLayout.HORIZONTAL);
        statBook = addStatTile(stats, "0", "世界书", 2);
        statGreet = addStatTile(stats, "0", "开场白", 3);
        statRegex = addStatTile(stats, "0", "正则", 3);
        hero.addView(stats, M3E.lpMatchWrap(0, 14, ctx));

        // Primary hero actions
        LinearLayout heroBtns = new LinearLayout(ctx);
        heroBtns.setOrientation(LinearLayout.HORIZONTAL);
        heroBtns.addView(M3E.filledBtn(ctx, "📥 导入卡", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                host.pickImportCard();
            }
        }), M3E.lpWeight(1f, 8, ctx));
        heroBtns.addView(M3E.outlinedBtn(ctx, "🖼 导出 PNG", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                host.exportPng();
            }
        }), M3E.lpWeight(1f, 0, ctx));
        hero.addView(heroBtns, M3E.lpMatchWrap(0, 0, ctx));

        root.addView(hero, M3E.lpMatchWrap(4, 14, ctx));

        // ---- Quick Actions Card ----
        LinearLayout quick = M3E.surfaceCard(ctx);
        quick.addView(M3E.sectionKicker(ctx, "QUICK ACTIONS · 快捷工作流"));
        quick.addView(M3E.headline(ctx, "常用操作"), M3E.lpMatchWrap(2, 12, ctx));

        LinearLayout row1 = new LinearLayout(ctx);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        row1.addView(M3E.tonalBtn(ctx, "✨ 新建空白卡", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                host.newCardWithConfirm();
            }
        }), M3E.lpWeight(1f, 8, ctx));
        row1.addView(M3E.tonalBtn(ctx, "🍺 载入酒馆当前卡", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                host.loadFromTavern();
            }
        }), M3E.lpWeight(1f, 0, ctx));
        quick.addView(row1, M3E.lpMatchWrap(0, 8, ctx));

        LinearLayout row2 = new LinearLayout(ctx);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        row2.addView(M3E.tertiaryBtn(ctx, "🎭 AI 生成人设", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                host.switchPage(4);
            }
        }), M3E.lpWeight(1f, 8, ctx));
        row2.addView(M3E.outlinedBtn(ctx, "📄 导出 JSON", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                host.exportJson();
            }
        }), M3E.lpWeight(1f, 0, ctx));
        quick.addView(row2, M3E.lpMatchWrap(0, 8, ctx));

        LinearLayout row3 = new LinearLayout(ctx);
        row3.setOrientation(LinearLayout.HORIZONTAL);
        row3.addView(M3E.outlinedBtn(ctx, "🖼 更换头像", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                host.pickAvatarImage();
            }
        }), M3E.lpWeight(1f, 8, ctx));
        row3.addView(M3E.dangerBtn(ctx, "清除头像", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                host.clearAvatarImage();
            }
        }), M3E.lpWeight(1f, 0, ctx));
        quick.addView(row3, M3E.lpMatchWrap(0, 0, ctx));
        root.addView(quick, M3E.lpMatchWrap(0, 14, ctx));

        // ---- Legacy Advanced Tabs (Honest handoff to WebView editor) ----
        LinearLayout adv = M3E.tonalCard(ctx);
        adv.addView(M3E.sectionKicker(ctx, "ADVANCED · 网页版专属模块"));
        adv.addView(M3E.headline(ctx, "高级编辑器直达"), M3E.lpMatchWrap(2, 4, ctx));
        adv.addView(M3E.caption(ctx, "以下模块依赖网页画布/脚本环境，点击会自动保存当前草稿并在旧版编写器打开对应选项卡："),
                M3E.lpMatchWrap(0, 12, ctx));

        addLegacyRow(adv, "🧮 MVU 变量框架", "mvu", "🎨 状态栏外观", "sb");
        addLegacyRow(adv, "🧩 酒馆助手脚本", "th", "⌨ Code 助手", "code");
        addLegacyRow(adv, "🤖 编写器 AI 助手", "ai", "💾 旧版导出页", "export");

        root.addView(adv, M3E.lpMatchWrap(0, 8, ctx));

        return M3E.scrollPage(ctx, root);
    }

    private TextView addStatTile(LinearLayout parent, String num, String label, final int targetPage) {
        LinearLayout tile = M3E.card(ctx, R.drawable.m3e_card, 12);
        tile.setGravity(Gravity.CENTER);
        TextView tvNum = M3E.text(ctx, num, 20f, R.color.m3e_primary, true);
        tile.addView(tvNum);
        tile.addView(M3E.caption(ctx, label), M3E.lpWrapWrap(0, ctx));
        tile.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                host.switchPage(targetPage);
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        int m = M3E.dp(ctx, 4);
        lp.leftMargin = m;
        lp.rightMargin = m;
        parent.addView(tile, lp);
        return tvNum;
    }

    private void addLegacyRow(LinearLayout parent, String l1, final String id1,
                              String l2, final String id2) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.addView(M3E.outlinedBtn(ctx, l1, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                host.jumpToLegacyTab(id1);
            }
        }), M3E.lpWeight(1f, 8, ctx));
        row.addView(M3E.outlinedBtn(ctx, l2, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                host.jumpToLegacyTab(id2);
            }
        }), M3E.lpWeight(1f, 0, ctx));
        parent.addView(row, M3E.lpMatchWrap(0, 8, ctx));
    }

    @Override
    public void refresh() {
        CardModel m = host.model();
        String name = m.getStr("name").trim();
        heroName.setText(name.isEmpty() ? "未命名角色卡" : name);

        String spec = m.getStr("spec");
        if (spec.isEmpty()) spec = "v2";
        specBadge.setText(spec.toUpperCase() + " 规格");

        String src = m.getSrcName();
        int descLen = m.getStr("description").length();
        String meta = "描述 " + descLen + " 字";
        if (!src.isEmpty()) meta += " · 来源 " + src;
        heroMeta.setText(meta);

        int bookN = m.getArray("bookEntries").length();
        int greetN = (m.getStr("firstMes").trim().isEmpty() ? 0 : 1)
                + m.getArray("alternateGreetings").length();
        int regexN = m.getArray("regex").length();
        statBook.setText(String.valueOf(bookN));
        statGreet.setText(String.valueOf(greetN));
        statRegex.setText(String.valueOf(regexN));

        byte[] av = CardStore.loadAvatarBytes(ctx);
        if (av != null && av.length > 0) {
            Bitmap bmp = BitmapFactory.decodeByteArray(av, 0, av.length);
            if (bmp != null) {
                avatarView.setImageBitmap(bmp);
                avatarView.setVisibility(View.VISIBLE);
                avatarInitial.setVisibility(View.GONE);
                return;
            }
        }
        avatarView.setVisibility(View.GONE);
        avatarInitial.setVisibility(View.VISIBLE);
        avatarInitial.setText(name.isEmpty() ? "卡" : name.substring(0, 1));
    }

    @Override
    public boolean onBackPressed() {
        return false;
    }
}
