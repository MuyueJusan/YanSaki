package top.yansaki.shed.cardm3;

import android.content.Context;
import android.graphics.Typeface;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.OvershootInterpolator;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import top.yansaki.shed.R;

/**
 * Hand-written Material 3 Expressive component toolbox (zero AndroidX/Gradle).
 * Emphasizes bold typographic hierarchy, large rounded surfaces (24-32dp),
 * pill-shaped controls, tonal containers, and spring-overshoot motion.
 */
public final class M3E {

    public interface TextChangeListener {
        void onChanged(String value);
    }

    public interface SwitchChangeListener {
        void onChanged(boolean checked);
    }

    private M3E() { }

    public static int dp(Context ctx, int dp) {
        return Math.round(dp * ctx.getResources().getDisplayMetrics().density);
    }

    public static int color(Context ctx, int resId) {
        return ctx.getColor(resId);
    }

    public static LinearLayout.LayoutParams lpMatchWrap(int topDp, int bottomDp, Context ctx) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(ctx, topDp);
        lp.bottomMargin = dp(ctx, bottomDp);
        return lp;
    }

    public static LinearLayout.LayoutParams lpWrapWrap(int rightDp, Context ctx) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = dp(ctx, rightDp);
        return lp;
    }

    public static LinearLayout.LayoutParams lpWeight(float w, int rightDp, Context ctx) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, w);
        lp.rightMargin = dp(ctx, rightDp);
        return lp;
    }

    public static ScrollView scrollPage(Context ctx, LinearLayout inner) {
        ScrollView sv = new ScrollView(ctx);
        sv.setFillViewport(true);
        sv.setOverScrollMode(View.OVER_SCROLL_ALWAYS);
        sv.setVerticalScrollBarEnabled(false);
        inner.setOrientation(LinearLayout.VERTICAL);
        inner.setPadding(dp(ctx, 16), dp(ctx, 10), dp(ctx, 16), dp(ctx, 104));
        sv.addView(inner, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return sv;
    }

    public static TextView text(Context ctx, String s, float sp, int colorRes, boolean bold) {
        TextView tv = new TextView(ctx);
        tv.setText(s == null ? "" : s);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        tv.setTextColor(color(ctx, colorRes));
        tv.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        return tv;
    }

    public static TextView displayTitle(Context ctx, String s) {
        TextView tv = text(ctx, s, 26f, R.color.m3e_on_surface, true);
        tv.setLetterSpacing(-0.02f);
        return tv;
    }

    public static TextView headline(Context ctx, String s) {
        TextView tv = text(ctx, s, 20f, R.color.m3e_on_surface, true);
        tv.setLetterSpacing(-0.01f);
        return tv;
    }

    public static TextView sectionKicker(Context ctx, String s) {
        TextView tv = text(ctx, s, 12f, R.color.m3e_primary, true);
        tv.setLetterSpacing(0.06f);
        return tv;
    }

    public static TextView label(Context ctx, String s) {
        return text(ctx, s, 13f, R.color.m3e_on_surface_variant, true);
    }

    public static TextView body(Context ctx, String s) {
        TextView tv = text(ctx, s, 14f, R.color.m3e_on_surface, false);
        tv.setLineSpacing(dp(ctx, 3), 1.0f);
        return tv;
    }

    public static TextView caption(Context ctx, String s) {
        TextView tv = text(ctx, s, 12f, R.color.m3e_on_surface_variant, false);
        tv.setLineSpacing(dp(ctx, 2), 1.0f);
        return tv;
    }

    public static LinearLayout card(Context ctx, int bgRes, int padDp) {
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackgroundResource(bgRes);
        int p = dp(ctx, padDp);
        box.setPadding(p, p, p, p);
        return box;
    }

    public static LinearLayout surfaceCard(Context ctx) {
        return card(ctx, R.drawable.m3e_card, 18);
    }

    public static LinearLayout tonalCard(Context ctx) {
        return card(ctx, R.drawable.m3e_card_tonal, 18);
    }

    public static LinearLayout heroCard(Context ctx) {
        return card(ctx, R.drawable.m3e_hero_card, 20);
    }

    public static LinearLayout secondaryCard(Context ctx) {
        return card(ctx, R.drawable.m3e_card_secondary, 18);
    }

    public static LinearLayout tertiaryCard(Context ctx) {
        return card(ctx, R.drawable.m3e_card_tertiary, 18);
    }

    public static TextView pillButton(Context ctx, String label, int bgRes, int textColorRes,
                                      View.OnClickListener onClick) {
        TextView btn = text(ctx, label, 14f, textColorRes, true);
        btn.setGravity(Gravity.CENTER);
        btn.setBackgroundResource(bgRes);
        btn.setPadding(dp(ctx, 18), dp(ctx, 12), dp(ctx, 18), dp(ctx, 12));
        btn.setClickable(true);
        btn.setFocusable(true);
        btn.setOnClickListener(onClick);
        return btn;
    }

    public static TextView filledBtn(Context ctx, String label, View.OnClickListener onClick) {
        return pillButton(ctx, label, R.drawable.m3e_btn_filled, R.color.m3e_on_primary, onClick);
    }

    public static TextView tonalBtn(Context ctx, String label, View.OnClickListener onClick) {
        return pillButton(ctx, label, R.drawable.m3e_btn_tonal, R.color.m3e_on_secondary_container, onClick);
    }

    public static TextView tertiaryBtn(Context ctx, String label, View.OnClickListener onClick) {
        return pillButton(ctx, label, R.drawable.m3e_btn_tertiary, R.color.m3e_on_tertiary_container, onClick);
    }

    public static TextView outlinedBtn(Context ctx, String label, View.OnClickListener onClick) {
        return pillButton(ctx, label, R.drawable.m3e_btn_outlined, R.color.m3e_on_surface, onClick);
    }

    public static TextView dangerBtn(Context ctx, String label, View.OnClickListener onClick) {
        return pillButton(ctx, label, R.drawable.m3e_btn_danger, R.color.m3e_on_error_container, onClick);
    }

    public static TextView chip(Context ctx, String label, boolean selected, View.OnClickListener onClick) {
        TextView tv = text(ctx, label, 13f,
                selected ? R.color.m3e_on_primary : R.color.m3e_on_surface_variant, true);
        tv.setGravity(Gravity.CENTER);
        tv.setBackgroundResource(selected ? R.drawable.m3e_chip_on : R.drawable.m3e_chip_off);
        tv.setPadding(dp(ctx, 14), dp(ctx, 8), dp(ctx, 14), dp(ctx, 8));
        tv.setClickable(true);
        tv.setFocusable(true);
        tv.setOnClickListener(onClick);
        return tv;
    }

    public static void styleChip(Context ctx, TextView tv, boolean selected) {
        tv.setTextColor(color(ctx, selected ? R.color.m3e_on_primary : R.color.m3e_on_surface_variant));
        tv.setBackgroundResource(selected ? R.drawable.m3e_chip_on : R.drawable.m3e_chip_off);
    }

    public static TextView badge(Context ctx, String label, int bgRes, int textColorRes) {
        TextView tv = text(ctx, label, 11f, textColorRes, true);
        tv.setBackgroundResource(bgRes);
        tv.setPadding(dp(ctx, 10), dp(ctx, 4), dp(ctx, 10), dp(ctx, 4));
        return tv;
    }

    public static HorizontalScrollView chipBar(Context ctx, LinearLayout row) {
        HorizontalScrollView hsv = new HorizontalScrollView(ctx);
        hsv.setHorizontalScrollBarEnabled(false);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        hsv.addView(row, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return hsv;
    }

    public static EditText field(Context ctx, String hint, int minLines, boolean numberOnly) {
        EditText et = new EditText(ctx);
        et.setHint(hint);
        et.setHintTextColor(color(ctx, R.color.m3e_outline));
        et.setTextColor(color(ctx, R.color.m3e_on_surface));
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        et.setBackgroundResource(R.drawable.m3e_field);
        et.setPadding(dp(ctx, 14), dp(ctx, 12), dp(ctx, 14), dp(ctx, 12));
        if (numberOnly) {
            et.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_SIGNED);
            et.setSingleLine(true);
        } else if (minLines <= 1) {
            et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
            et.setSingleLine(true);
        } else {
            et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
            et.setMinLines(minLines);
            et.setGravity(Gravity.TOP | Gravity.START);
        }
        return et;
    }

    public static EditText addLabeledField(Context ctx, LinearLayout parent, String title,
                                           String hint, int minLines, boolean numberOnly,
                                           final TextChangeListener onChange) {
        TextView lbl = label(ctx, title);
        parent.addView(lbl, lpMatchWrap(10, 4, ctx));
        EditText et = field(ctx, hint, minLines, numberOnly);
        parent.addView(et, lpMatchWrap(0, 4, ctx));
        if (onChange != null) {
            watch(et, onChange);
        }
        return et;
    }

    public static void watch(final EditText et, final TextChangeListener onChange) {
        et.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) { }

            @Override
            public void afterTextChanged(Editable s) {
                Object tag = et.getTag(R.id.tag_m3e_binding);
                if (Boolean.TRUE.equals(tag)) return;
                onChange.onChanged(s == null ? "" : s.toString());
            }
        });
    }

    public static void setTextQuiet(EditText et, String value) {
        String safe = value == null ? "" : value;
        if (safe.equals(et.getText() == null ? "" : et.getText().toString())) return;
        et.setTag(R.id.tag_m3e_binding, Boolean.TRUE);
        et.setText(safe);
        et.setTag(R.id.tag_m3e_binding, Boolean.FALSE);
    }

    public static Switch addSwitchRow(Context ctx, LinearLayout parent, String title, String sub,
                                      final SwitchChangeListener onChange) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(ctx, 8), 0, dp(ctx, 8));

        LinearLayout texts = new LinearLayout(ctx);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.addView(text(ctx, title, 14.5f, R.color.m3e_on_surface, true));
        if (sub != null && !sub.isEmpty()) {
            texts.addView(caption(ctx, sub), lpMatchWrap(2, 0, ctx));
        }
        row.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final Switch sw = new Switch(ctx);
        if (onChange != null) {
            sw.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                @Override
                public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                    Object tag = sw.getTag(R.id.tag_m3e_binding);
                    if (Boolean.TRUE.equals(tag)) return;
                    onChange.onChanged(isChecked);
                }
            });
        }
        row.addView(sw, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        parent.addView(row, lpMatchWrap(0, 0, ctx));
        return sw;
    }

    public static void setCheckedQuiet(Switch sw, boolean checked) {
        if (sw.isChecked() == checked) return;
        sw.setTag(R.id.tag_m3e_binding, Boolean.TRUE);
        sw.setChecked(checked);
        sw.setTag(R.id.tag_m3e_binding, Boolean.FALSE);
    }

    public static View divider(Context ctx) {
        View v = new View(ctx);
        v.setBackgroundColor(color(ctx, R.color.m3e_outline_variant));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(ctx, 1)));
        lp.topMargin = dp(ctx, 10);
        lp.bottomMargin = dp(ctx, 10);
        v.setLayoutParams(lp);
        return v;
    }

    public static void springIn(View v) {
        v.setAlpha(0f);
        v.setTranslationY(dp(v.getContext(), 14));
        v.setScaleX(0.985f);
        v.setScaleY(0.985f);
        v.animate()
                .alpha(1f)
                .translationY(0f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(280)
                .setInterpolator(new OvershootInterpolator(1.08f))
                .start();
    }
}
