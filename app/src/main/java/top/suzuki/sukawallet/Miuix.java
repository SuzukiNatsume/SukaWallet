package top.suzuki.sukawallet;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.Checkable;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.function.IntConsumer;

/**
 * Pure Android View implementation aligned with compose-miuix-ui/miuix (used by SukiSU):
 * exact color tokens, typography, 16dp Card surfaces without internal dividers,
 * collapsing TopAppBar (52dp collapsed, 32sp -> 20sp Medium), 49x28dp spring Switch,
 * ArrowPreference (>), OverlayDropdownPreference (up/down double-chevron + 200-288dp ListPopup).
 */
final class Miuix {
    static final class Colors {
        final boolean dark;
        final int primary;
        final int onPrimary;
        final int secondary;
        final int onSecondary;
        final int surface;
        final int onSurface;
        final int onBackground;
        final int onBackgroundVariant;
        final int onSurfaceVariantSummary;
        final int onSurfaceVariantActions;
        final int surfaceContainer;
        final int onSurfaceContainer;
        final int surfaceContainerHigh;
        final int dividerLine;
        final int pressOverlay;
        final float dimAmount;

        private Colors(boolean dark) {
            this.dark = dark;
            if (dark) {
                primary = 0xFF277AF7;
                onPrimary = 0xFFFFFFFF;
                secondary = 0xFF505050;
                onSecondary = 0xFFFFFFFF;
                surface = 0xFF000000;
                onSurface = 0xFFF2F2F2;
                onBackground = 0xE6FFFFFF;
                onBackgroundVariant = 0xFF787E96;
                onSurfaceVariantSummary = 0x80FFFFFF;
                onSurfaceVariantActions = 0x66FFFFFF;
                surfaceContainer = 0xFF242424;
                onSurfaceContainer = 0xE6FFFFFF;
                surfaceContainerHigh = 0xFF292929;
                dividerLine = 0xFF393939;
                pressOverlay = 0x14FFFFFF;
                dimAmount = 0.60f;
            } else {
                primary = 0xFF3482FF;
                onPrimary = 0xFFFFFFFF;
                secondary = 0xFFE6E6E6;
                onSecondary = 0xFFFFFFFF;
                surface = 0xFFF7F7F7;
                onSurface = 0xFF000000;
                onBackground = 0xFF000000;
                onBackgroundVariant = 0xFF8C93B0;
                onSurfaceVariantSummary = 0x99000000;
                onSurfaceVariantActions = 0x66000000;
                surfaceContainer = 0xFFFFFFFF;
                onSurfaceContainer = 0xFF000000;
                surfaceContainerHigh = 0xFFF0F0F0;
                dividerLine = 0xFFE0E0E0;
                pressOverlay = 0x0F000000;
                dimAmount = 0.30f;
            }
        }
    }

    static Colors colors(Context context) {
        boolean dark = (context.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        return new Colors(dark);
    }

    static int dp(Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    static float dpF(Context context, float value) {
        return value * context.getResources().getDisplayMetrics().density;
    }

    static Typeface mediumTypeface() {
        return Typeface.create("sans-serif-medium", Typeface.NORMAL);
    }

    static Typeface regularTypeface() {
        return Typeface.create("sans-serif", Typeface.NORMAL);
    }

    static void applySystemBars(Activity activity, Colors colors) {
        activity.getWindow().setDecorFitsSystemWindows(false);
        activity.getWindow().setStatusBarColor(colors.surface);
        activity.getWindow().setNavigationBarColor(colors.surface);
        activity.getWindow().getDecorView();
        WindowInsetsController ctrl = activity.getWindow().getInsetsController();
        if (ctrl != null) {
            int flags = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                    | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
            ctrl.setSystemBarsAppearance(colors.dark ? 0 : flags, flags);
        }
    }

    /** Miuix Scaffold with collapsible 52dp TopAppBar + 32sp large title -> 20sp Medium small title. */
    static final class Scaffold {
        final LinearLayout root;
        final LinearLayout body;
        final ScrollView scroll;

        Scaffold(Activity activity, Colors colors, CharSequence titleText, Runnable onBack) {
            root = new LinearLayout(activity);
            root.setOrientation(LinearLayout.VERTICAL);
            root.setBackgroundColor(colors.surface);

            // Pinned collapsed TopAppBar (52dp height)
            LinearLayout topBar = new LinearLayout(activity);
            topBar.setOrientation(LinearLayout.HORIZONTAL);
            topBar.setGravity(Gravity.CENTER_VERTICAL);
            topBar.setBackgroundColor(colors.surface);
            topBar.setPadding(dp(activity, 16), 0, dp(activity, 16), 0);

            View backBtn = new BackChevronButton(activity, colors);
            backBtn.setContentDescription(activity.getString(R.string.back));
            backBtn.setFocusable(true);
            backBtn.setClickable(true);
            backBtn.setOnClickListener(v -> onBack.run());
            topBar.addView(backBtn, new LinearLayout.LayoutParams(dp(activity, 40), dp(activity, 40)));

            TextView smallTitle = new TextView(activity);
            smallTitle.setText(titleText);
            smallTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
            smallTitle.setTypeface(mediumTypeface());
            smallTitle.setTextColor(colors.onSurface);
            smallTitle.setSingleLine(true);
            smallTitle.setEllipsize(TextUtils.TruncateAt.END);
            smallTitle.setAlpha(0f);
            smallTitle.setTranslationY(dpF(activity, 6));
            LinearLayout.LayoutParams smallTitleLp = new LinearLayout.LayoutParams(0, -2, 1);
            smallTitleLp.setMarginStart(dp(activity, 12));
            topBar.addView(smallTitle, smallTitleLp);

            root.addView(topBar, new LinearLayout.LayoutParams(-1, dp(activity, 52)));

            scroll = new ScrollView(activity);
            scroll.setFillViewport(true);
            scroll.setClipToPadding(false);
            scroll.setVerticalScrollBarEnabled(false);

            LinearLayout scrollColumn = new LinearLayout(activity);
            scrollColumn.setOrientation(LinearLayout.VERTICAL);
            scroll.addView(scrollColumn, new FrameLayout.LayoutParams(-1, -2));

            // Expanded large title (32sp Regular, 26dp horizontal padding, 4dp bottom padding)
            TextView largeTitle = new TextView(activity);
            largeTitle.setText(titleText);
            largeTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 32);
            largeTitle.setTypeface(regularTypeface());
            largeTitle.setTextColor(colors.onSurface);
            largeTitle.setPadding(dp(activity, 26), 0, dp(activity, 26), dp(activity, 4));
            scrollColumn.addView(largeTitle, new LinearLayout.LayoutParams(-1, -2));

            // Card column (12dp horizontal padding matching SukiSU SettingsMiuix)
            body = new LinearLayout(activity);
            body.setOrientation(LinearLayout.VERTICAL);
            body.setPadding(dp(activity, 12), 0, dp(activity, 12), dp(activity, 28));
            scrollColumn.addView(body, new LinearLayout.LayoutParams(-1, -2));

            root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

            // Drive Miuix TopAppBar collapse transition (largeTitle fades in first 1/3, smallTitle enters at 1/3)
            final boolean[] smallShown = {false};
            final float slideOffset = dpF(activity, 6);
            scroll.setOnScrollChangeListener((v, sx, sy, oldSx, oldSy) -> {
                int range = Math.max(largeTitle.getHeight(), dp(activity, 40));
                float frac = Math.max(0f, Math.min(1f, sy / (float) range));
                float fade = Math.max(0f, Math.min(1f, frac * 3f));
                largeTitle.setAlpha(1f - fade);

                boolean shouldShowSmall = fade >= 1f;
                if (shouldShowSmall != smallShown[0]) {
                    smallShown[0] = shouldShowSmall;
                    smallTitle.animate().cancel();
                    if (shouldShowSmall) {
                        smallTitle.animate()
                                .alpha(1f)
                                .translationY(0f)
                                .setDuration(220)
                                .setInterpolator(new DecelerateInterpolator(2f))
                                .start();
                    } else {
                        smallTitle.animate()
                                .alpha(0f)
                                .translationY(slideOffset)
                                .setDuration(140)
                                .setInterpolator(new DecelerateInterpolator(1.5f))
                                .start();
                    }
                }
            });

            root.setOnApplyWindowInsetsListener((v, insets) -> {
                Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                topBar.setPadding(bars.left + dp(activity, 16), bars.top, bars.right + dp(activity, 16), 0);
                topBar.getLayoutParams().height = bars.top + dp(activity, 52);
                topBar.requestLayout();
                scroll.setPadding(bars.left, 0, bars.right, bars.bottom);
                return insets;
            });
        }
    }

    /** Miuix Card (16dp corner radius, surfaceContainer fill, zero internal dividers). */
    static LinearLayout card(Context context, Colors colors) {
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(colors.surfaceContainer);
        bg.setCornerRadius(dpF(context, 16));
        card.setBackground(bg);
        card.setClipToOutline(true);
        return card;
    }

    static void addCard(LinearLayout body, Context context, View card) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(context, 12);
        body.addView(card, lp);
    }

    /** Miuix SmallTitle (14sp Bold, onBackgroundVariant, 28dp total start inset). */
    static void addSmallTitle(LinearLayout body, Context context, Colors colors, CharSequence text) {
        TextView view = new TextView(context);
        view.setText(text);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        view.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        view.setTextColor(colors.onBackgroundVariant);
        // Body already has 12dp horizontal padding -> +16dp = 28dp (SmallTitleDefaults.InsideMargin)
        view.setPadding(dp(context, 16), dp(context, 16), dp(context, 16), dp(context, 0));
        body.addView(view, new LinearLayout.LayoutParams(-1, -2));
    }

    private static RippleDrawable rowRipple(Colors colors) {
        return new RippleDrawable(ColorStateList.valueOf(colors.pressOverlay), null, new ColorDrawable(Color.WHITE));
    }

    private static LinearLayout createBasicRow(Context context, Colors colors, CharSequence title, CharSequence summary) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(context, 56));
        int pad = dp(context, 16);
        row.setPadding(pad, pad, pad, pad);
        row.setBackground(rowRipple(colors));
        row.setFocusable(true);
        row.setClickable(true);

        LinearLayout textCol = new LinearLayout(context);
        textCol.setOrientation(LinearLayout.VERTICAL);
        TextView titleView = new TextView(context);
        titleView.setText(title);
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        titleView.setTypeface(mediumTypeface());
        titleView.setTextColor(colors.onBackground);
        textCol.addView(titleView, new LinearLayout.LayoutParams(-1, -2));

        if (summary != null && summary.length() > 0) {
            TextView summaryView = new TextView(context);
            summaryView.setText(summary);
            summaryView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            summaryView.setTypeface(regularTypeface());
            summaryView.setTextColor(colors.onSurfaceVariantSummary);
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
            slp.topMargin = dp(context, 2);
            textCol.addView(summaryView, slp);
        }

        row.addView(textCol, new LinearLayout.LayoutParams(0, -2, 1));
        return row;
    }

    /** Miuix ArrowPreference (BasicComponent + trailing 10x16dp chevron tinted onSurfaceVariantActions). */
    static LinearLayout arrowRow(Context context, Colors colors, CharSequence title, CharSequence summary, Runnable onClick) {
        LinearLayout row = createBasicRow(context, colors, title, summary);
        row.setContentDescription(summary != null && summary.length() > 0 ? title + ", " + summary : title);
        View arrow = new ChevronView(context, colors.onSurfaceVariantActions);
        arrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(dp(context, 10), dp(context, 16));
        alp.setMarginStart(dp(context, 8));
        row.addView(arrow, alp);
        if (onClick != null) row.setOnClickListener(v -> onClick.run());
        return row;
    }

    /** Miuix BasicComponent row without trailing arrow (e.g. info / license row). */
    static LinearLayout plainRow(Context context, Colors colors, CharSequence title, CharSequence summary, Runnable onClick) {
        LinearLayout row = createBasicRow(context, colors, title, summary);
        if (onClick != null) {
            row.setOnClickListener(v -> onClick.run());
        } else {
            row.setClickable(false);
            row.setBackground(null);
        }
        return row;
    }

    /** Miuix OverlayDropdownPreference (BasicComponent + 14sp value + CallOutMenu up-down double chevron). */
    static LinearLayout dropdownRow(Context context, Colors colors, CharSequence title, CharSequence value, Runnable onClick) {
        LinearLayout row = createBasicRow(context, colors, title, null);
        row.setContentDescription(title + ", " + value);

        TextView valueView = new TextView(context);
        valueView.setText(value);
        valueView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        valueView.setTypeface(regularTypeface());
        valueView.setTextColor(colors.onSurfaceVariantActions);
        valueView.setGravity(Gravity.END);
        valueView.setSingleLine(true);
        valueView.setEllipsize(TextUtils.TruncateAt.END);
        valueView.setMaxWidth(Math.round(context.getResources().getDisplayMetrics().widthPixels * 0.42f));
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(-2, -2);
        vlp.setMarginStart(dp(context, 8));
        vlp.setMarginEnd(dp(context, 8));
        row.addView(valueView, vlp);

        View doubleArrow = new DropdownArrowsView(context, colors.onSurfaceVariantActions);
        doubleArrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(doubleArrow, new LinearLayout.LayoutParams(dp(context, 10), dp(context, 16)));

        if (onClick != null) row.setOnClickListener(v -> onClick.run());
        return row;
    }

    /** Miuix SwitchPreference (BasicComponent + 49x28dp spring Miuix SwitchView). */
    static LinearLayout switchRow(Context context, Colors colors, CharSequence title, CharSequence summary, SwitchView sw) {
        LinearLayout row = createBasicRow(context, colors, title, summary);
        row.setContentDescription(title);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-2, -2);
        slp.setMarginStart(dp(context, 8));
        row.addView(sw, slp);
        row.setOnClickListener(v -> sw.toggleFromUser());
        return row;
    }

    /**
     * Miuix ListPopup + DropdownImpl:
     * - 200..288dp auto-width, 16dp corner radius, surfaceContainer fill, window dimming (0.3/0.6)
     * - 20dp horizontal padding, 20dp first/last outer vertical padding, 12dp middle vertical padding
     * - 16sp Medium text; selected item text & 16dp checkmark in primary color; zero dividers.
     */
    static PopupWindow showDropdownPopup(Activity activity, View anchor, int[] labels, int selected, IntConsumer choose) {
        Colors colors = colors(activity);
        float density = activity.getResources().getDisplayMetrics().density;
        int minWidth = dp(activity, 200);
        int maxWidth = Math.min(dp(activity, 288), activity.getResources().getDisplayMetrics().widthPixels - dp(activity, 24));

        LinearLayout panel = new LinearLayout(activity);
        panel.setOrientation(LinearLayout.VERTICAL);

        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(false);
        scroll.setVerticalScrollBarEnabled(false);

        GradientDrawable surfaceBg = new GradientDrawable();
        surfaceBg.setColor(colors.surfaceContainer);
        surfaceBg.setCornerRadius(dpF(activity, 16));
        scroll.setBackground(surfaceBg);
        scroll.setClipToOutline(true);
        scroll.addView(panel, new FrameLayout.LayoutParams(-1, -2));

        final PopupWindow[] holder = new PopupWindow[1];
        int maxRowWidth = minWidth;
        Paint measurePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        measurePaint.setTypeface(mediumTypeface());
        measurePaint.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 16, activity.getResources().getDisplayMetrics()));
        int chromeWidth = dp(activity, 20 + 20 + 12 + 16);
        for (int labelRes : labels) {
            int w = Math.round(measurePaint.measureText(activity.getString(labelRes))) + chromeWidth;
            if (w > maxRowWidth) maxRowWidth = w;
        }
        int width = Math.max(minWidth, Math.min(maxWidth, maxRowWidth));

        for (int i = 0; i < labels.length; i++) {
            final int index = i;
            final boolean isSelected = (i == selected);
            final boolean isFirst = (i == 0);
            final boolean isLast = (i == labels.length - 1);

            LinearLayout row = new LinearLayout(activity) {
                @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
                    super.onInitializeAccessibilityNodeInfo(info);
                    info.setClassName("android.widget.RadioButton");
                    info.setCheckable(true);
                    info.setChecked(isSelected);
                }
            };
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(
                    dp(activity, 20),
                    dp(activity, isFirst ? 20 : 12),
                    dp(activity, 20),
                    dp(activity, isLast ? 20 : 12));
            row.setBackground(rowRipple(colors));
            row.setFocusable(true);
            row.setClickable(true);
            row.setContentDescription(activity.getString(labels[i]));

            TextView tv = new TextView(activity);
            tv.setText(labels[i]);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
            tv.setTypeface(mediumTypeface());
            tv.setTextColor(isSelected ? colors.primary : colors.onSurfaceContainer);
            row.addView(tv, new LinearLayout.LayoutParams(0, -2, 1));

            View check = new CheckmarkView(activity, isSelected ? colors.primary : Color.TRANSPARENT);
            check.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(dp(activity, 16), dp(activity, 16));
            clp.setMarginStart(dp(activity, 12));
            row.addView(check, clp);

            row.setOnClickListener(v -> {
                if (holder[0] != null) holder[0].dismiss();
                choose.accept(index);
            });
            panel.addView(row, new LinearLayout.LayoutParams(-1, -2));
        }

        panel.measure(
                View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        Insets bars = Insets.NONE;
        if (activity.getWindow().getDecorView().getRootWindowInsets() != null) {
            bars = activity.getWindow().getDecorView().getRootWindowInsets()
                    .getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
        }
        int margin = dp(activity, 12);
        int screenH = activity.getResources().getDisplayMetrics().heightPixels;
        int screenW = activity.getResources().getDisplayMetrics().widthPixels;
        int topBound = bars.top + margin;
        int bottomBound = screenH - bars.bottom - margin;
        int height = Math.min(panel.getMeasuredHeight(), Math.max(1, bottomBound - topBound));

        int[] loc = new int[2];
        anchor.getLocationOnScreen(loc);
        int x = loc[0] + anchor.getWidth() - width - dp(activity, 4);
        int y = loc[1] + anchor.getHeight() + dp(activity, 4);
        if (y + height > bottomBound) y = loc[1] - height - dp(activity, 4);
        y = Math.max(topBound, Math.min(y, bottomBound - height));
        x = Math.max(bars.left + margin, Math.min(x, screenW - bars.right - margin - width));

        PopupWindow popup = new PopupWindow(scroll, width, height, true);
        holder[0] = popup;
        popup.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        popup.setOutsideTouchable(true);
        popup.setElevation(12f * density);
        popup.setInputMethodMode(PopupWindow.INPUT_METHOD_NOT_NEEDED);
        popup.showAtLocation(activity.getWindow().getDecorView(), Gravity.TOP | Gravity.START, x, y);

        // Apply Miuix windowDimming (0.6f dark / 0.3f light) behind popup
        View container = popup.getContentView().getRootView();
        if (container != null && container.getLayoutParams() instanceof WindowManager.LayoutParams) {
            WindowManager.LayoutParams wlp = (WindowManager.LayoutParams) container.getLayoutParams();
            wlp.flags |= WindowManager.LayoutParams.FLAG_DIM_BEHIND;
            wlp.dimAmount = colors.dimAmount;
            WindowManager wm = (WindowManager) activity.getSystemService(Context.WINDOW_SERVICE);
            if (wm != null) {
                try { wm.updateViewLayout(container, wlp); } catch (Throwable ignored) {}
            }
        }
        return popup;
    }

    /** Crisp Miuix TopAppBar back chevron (<). */
    private static final class BackChevronButton extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();

        BackChevronButton(Context context, Colors colors) {
            super(context);
            paint.setColor(colors.onSurface);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dpF(context, 2.0f));
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            setBackground(new RippleDrawable(ColorStateList.valueOf(colors.pressOverlay), null, null));
        }

        @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
            super.onInitializeAccessibilityNodeInfo(info);
            info.setClassName("android.widget.ImageButton");
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float cx = getWidth() * 0.45f;
            float cy = getHeight() * 0.5f;
            float halfH = dpF(getContext(), 7.5f);
            float dx = dpF(getContext(), 7.5f);
            path.rewind();
            if (getLayoutDirection() == LAYOUT_DIRECTION_RTL) {
                path.moveTo(cx - dx * 0.45f, cy - halfH);
                path.lineTo(cx + dx * 0.55f, cy);
                path.lineTo(cx - dx * 0.45f, cy + halfH);
            } else {
                path.moveTo(cx + dx * 0.45f, cy - halfH);
                path.lineTo(cx - dx * 0.55f, cy);
                path.lineTo(cx + dx * 0.45f, cy + halfH);
            }
            canvas.drawPath(path, paint);
        }
    }

    /** Miuix ArrowPreference trailing > chevron (10dp x 16dp). */
    private static final class ChevronView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();

        ChevronView(Context context, int color) {
            super(context);
            paint.setColor(color);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dpF(context, 1.55f));
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
        }

        @Override protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float h = getHeight();
            float cy = h * 0.5f;
            float halfH = dpF(getContext(), 5.0f);
            float left = w * 0.25f;
            float right = w * 0.78f;
            path.rewind();
            if (getLayoutDirection() == LAYOUT_DIRECTION_RTL) {
                path.moveTo(right, cy - halfH);
                path.lineTo(left, cy);
                path.lineTo(right, cy + halfH);
            } else {
                path.moveTo(left, cy - halfH);
                path.lineTo(right, cy);
                path.lineTo(left, cy + halfH);
            }
            canvas.drawPath(path, paint);
        }
    }

    /** Miuix CallOutMenu up-down double chevron (10dp x 16dp). */
    private static final class DropdownArrowsView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();

        DropdownArrowsView(Context context, int color) {
            super(context);
            paint.setColor(color);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dpF(context, 1.45f));
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
        }

        @Override protected void onDraw(Canvas canvas) {
            float cx = getWidth() * 0.5f;
            float cy = getHeight() * 0.5f;
            float halfW = dpF(getContext(), 3.3f);
            float peak = dpF(getContext(), 2.8f);
            float gap = dpF(getContext(), 2.2f);
            path.rewind();
            // Upper ^
            path.moveTo(cx - halfW, cy - gap);
            path.lineTo(cx, cy - gap - peak);
            path.lineTo(cx + halfW, cy - gap);
            // Lower v
            path.moveTo(cx - halfW, cy + gap);
            path.lineTo(cx, cy + gap + peak);
            path.lineTo(cx + halfW, cy + gap);
            canvas.drawPath(path, paint);
        }
    }

    /** Miuix DropdownImpl trailing 16dp checkmark. */
    private static final class CheckmarkView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final int color;

        CheckmarkView(Context context, int color) {
            super(context);
            this.color = color;
            paint.setColor(color);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dpF(context, 2.1f));
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
        }

        @Override protected void onDraw(Canvas canvas) {
            if (color == Color.TRANSPARENT) return;
            float w = getWidth();
            float h = getHeight();
            path.rewind();
            path.moveTo(w * 0.16f, h * 0.52f);
            path.lineTo(w * 0.40f, h * 0.76f);
            path.lineTo(w * 0.85f, h * 0.25f);
            canvas.drawPath(path, paint);
        }
    }

    /**
     * Faithful pure-Java Miuix Switch:
     * 49dp x 28dp capsule track, 20dp circular thumb, 4dp inset, 21dp travel,
     * spring overshoot on toggle, 1.127x thumb scale on press/drag, haptic feedback.
     */
    static final class SwitchView extends View implements Checkable {
        interface OnCheckedChangeListener {
            void onCheckedChanged(SwitchView view, boolean isChecked);
        }

        private final int trackOnColor;
        private final int trackOffColor;
        private final int thumbOnColor;
        private final int thumbOffColor;
        private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint thumbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF trackRect = new RectF();
        private final int touchSlop;

        private boolean checked;
        private float thumbPos;       // 0f..1f (can slightly overshoot during spring)
        private float colorProgress;  // 0f..1f clamped
        private float thumbScale = 1f;
        private boolean dragging;
        private float downX;
        private float startPos;
        private ValueAnimator posAnim;
        private ValueAnimator colorAnim;
        private ValueAnimator scaleAnim;
        private OnCheckedChangeListener listener;

        SwitchView(Context context, Colors colors) {
            this(context, colors.primary, colors.secondary, colors.onPrimary, colors.onSecondary);
        }

        SwitchView(Context context, int trackOn, int trackOff, int thumbOn, int thumbOff) {
            super(context);
            trackOnColor = trackOn;
            trackOffColor = trackOff;
            thumbOnColor = thumbOn;
            thumbOffColor = thumbOff;
            touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
            setClickable(true);
            setFocusable(false);
        }

        void setOnCheckedChangeListener(OnCheckedChangeListener l) {
            listener = l;
        }

        @Override public boolean isChecked() {
            return checked;
        }

        @Override public void setChecked(boolean value) {
            setCheckedInternal(value, isAttachedToWindow(), false);
        }

        @Override public void toggle() {
            toggleFromUser();
        }

        void toggleFromUser() {
            setCheckedInternal(!checked, true, true);
        }

        private void setCheckedInternal(boolean value, boolean animate, boolean fromUser) {
            if (checked == value && !dragging) return;
            checked = value;
            if (fromUser) {
                int feedback = Build.VERSION.SDK_INT >= 34
                        ? (checked ? HapticFeedbackConstants.TOGGLE_ON : HapticFeedbackConstants.TOGGLE_OFF)
                        : HapticFeedbackConstants.CONTEXT_CLICK;
                performHapticFeedback(feedback);
            }
            animatePosition(checked ? 1f : 0f, animate);
            if (listener != null) {
                listener.onCheckedChanged(this, checked);
            }
        }

        private void animatePosition(float target, boolean animate) {
            if (posAnim != null) posAnim.cancel();
            if (colorAnim != null) colorAnim.cancel();
            if (!animate) {
                thumbPos = target;
                colorProgress = target;
                invalidate();
                return;
            }
            posAnim = ValueAnimator.ofFloat(thumbPos, target);
            posAnim.setDuration(260);
            posAnim.setInterpolator(new OvershootInterpolator(1.25f));
            posAnim.addUpdateListener(a -> {
                thumbPos = (float) a.getAnimatedValue();
                invalidate();
            });
            posAnim.start();

            colorAnim = ValueAnimator.ofFloat(colorProgress, target);
            colorAnim.setDuration(200);
            colorAnim.setInterpolator(new DecelerateInterpolator(1.5f));
            colorAnim.addUpdateListener(a -> {
                colorProgress = (float) a.getAnimatedValue();
                invalidate();
            });
            colorAnim.start();
        }

        private void animateScale(float target) {
            if (scaleAnim != null) scaleAnim.cancel();
            scaleAnim = ValueAnimator.ofFloat(thumbScale, target);
            scaleAnim.setDuration(150);
            scaleAnim.setInterpolator(new DecelerateInterpolator(1.5f));
            scaleAnim.addUpdateListener(a -> {
                thumbScale = (float) a.getAnimatedValue();
                invalidate();
            });
            scaleAnim.start();
        }

        @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            setMeasuredDimension(dp(getContext(), 49), dp(getContext(), 28));
        }

        @Override public boolean onTouchEvent(MotionEvent event) {
            if (!isEnabled()) return false;
            float travelPx = dpF(getContext(), 21);
            boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX = event.getX();
                    startPos = Math.max(0f, Math.min(1f, thumbPos));
                    dragging = false;
                    animateScale(1.127f);
                    return true;
                case MotionEvent.ACTION_MOVE: {
                    float dx = event.getX() - downX;
                    if (!dragging && Math.abs(dx) > touchSlop * 0.5f) {
                        dragging = true;
                        if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                    }
                    if (dragging) {
                        float delta = (rtl ? -dx : dx) / travelPx;
                        thumbPos = Math.max(0f, Math.min(1f, startPos + delta));
                        colorProgress = thumbPos;
                        invalidate();
                    }
                    return true;
                }
                case MotionEvent.ACTION_UP:
                    animateScale(1f);
                    if (dragging) {
                        dragging = false;
                        boolean target = thumbPos >= 0.5f;
                        if (target != checked) {
                            setCheckedInternal(target, true, true);
                        } else {
                            animatePosition(checked ? 1f : 0f, true);
                        }
                    } else {
                        toggleFromUser();
                    }
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    animateScale(1f);
                    if (dragging) {
                        dragging = false;
                        animatePosition(checked ? 1f : 0f, true);
                    }
                    return true;
                default:
                    return super.onTouchEvent(event);
            }
        }

        @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
            super.onInitializeAccessibilityNodeInfo(info);
            info.setClassName("android.widget.Switch");
            info.setCheckable(true);
            info.setChecked(checked);
        }

        @Override protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float h = getHeight();
            float r = h * 0.5f;
            float clamped = Math.max(0f, Math.min(1f, colorProgress));
            trackPaint.setColor(blendArgb(trackOffColor, trackOnColor, clamped));
            trackRect.set(0, 0, w, h);
            canvas.drawRoundRect(trackRect, r, r, trackPaint);

            float inset = dpF(getContext(), 4);
            float baseRadius = dpF(getContext(), 10); // 20dp diameter
            float travel = dpF(getContext(), 21);
            boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
            float renderedPos = rtl ? (1f - thumbPos) : thumbPos;
            float cx = inset + baseRadius + renderedPos * travel;
            float cy = h * 0.5f;
            thumbPaint.setColor(blendArgb(thumbOffColor, thumbOnColor, clamped));
            canvas.drawCircle(cx, cy, baseRadius * thumbScale, thumbPaint);
        }

        private static int blendArgb(int c0, int c1, float t) {
            float inv = 1f - t;
            int a = Math.round(Color.alpha(c0) * inv + Color.alpha(c1) * t);
            int r = Math.round(Color.red(c0) * inv + Color.red(c1) * t);
            int g = Math.round(Color.green(c0) * inv + Color.green(c1) * t);
            int b = Math.round(Color.blue(c0) * inv + Color.blue(c1) * t);
            return Color.argb(a, r, g, b);
        }
    }

    private Miuix() {}
}
