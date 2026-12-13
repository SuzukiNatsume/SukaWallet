package top.suzuki.sukawallet;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.RenderEffect;
import android.graphics.RenderNode;
import android.graphics.RuntimeShader;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ScrollView;
import java.util.ArrayList;
import java.util.List;

/**
 * Standard Android View implementation of HyperOS 4 Soft-light Glass aesthetics:
 * - Ambient color-perceiving backdrop (Android 12+ system dynamic accent + refined fallback)
 * - API 33+ AGSL RuntimeShader 2.5D convex edge refraction, chromatic rim & vibrancy
 * - API 31+ RenderEffect live hardware-accelerated backdrop blur
 * - Full API 30+ multi-layer frosted surfaces, 2.5D specular bevels & touch-reactive flowing light
 */
final class SoftGlass {
    static final int KIND_CARD = 0;
    static final int KIND_GROUP = 1;
    static final int KIND_ACCENT_PILL = 2;
    static final int KIND_NAV_PILL = 3;
    static final int KIND_POPUP = 4;

    private static final String GLASS_AGSL =
            "uniform shader content;\n" +
            "uniform float4 rect;\n" +
            "uniform float radius;\n" +
            "uniform float2 touch;\n" +
            "uniform float touchAlpha;\n" +
            "uniform float4 tintColor;\n" +
            "uniform float darkMode;\n" +
            "uniform float edgeIntensity;\n" +
            "float sdRoundRect(float2 p, float2 halfSize, float r) {\n" +
            "    float2 q = abs(p) - halfSize + float2(r);\n" +
            "    return length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - r;\n" +
            "}\n" +
            "half4 main(float2 fragCoord) {\n" +
            "    float2 center = 0.5 * (rect.xy + rect.zw);\n" +
            "    float2 halfSize = max(0.5 * (rect.zw - rect.xy), float2(1.0));\n" +
            "    float r = min(radius, min(halfSize.x, halfSize.y));\n" +
            "    float2 p = fragCoord - center;\n" +
            "    float d = sdRoundRect(p, halfSize, r);\n" +
            "    float eps = 1.5;\n" +
            "    float gx = sdRoundRect(p + float2(eps, 0.0), halfSize, r) - sdRoundRect(p - float2(eps, 0.0), halfSize, r);\n" +
            "    float gy = sdRoundRect(p + float2(0.0, eps), halfSize, r) - sdRoundRect(p - float2(0.0, eps), halfSize, r);\n" +
            "    float2 n = float2(gx, gy);\n" +
            "    float nLen = length(n);\n" +
            "    n = nLen > 0.0001 ? n / nLen : float2(0.0, -1.0);\n" +
            "    float inside = max(-d, 0.0);\n" +
            "    float bezel = min(22.0, min(halfSize.x, halfSize.y) * 0.48);\n" +
            "    float edgeBand = 1.0 - smoothstep(0.0, max(bezel, 1.0), inside);\n" +
            "    float refractCurve = edgeBand * edgeBand;\n" +
            "    float refractPx = refractCurve * 10.5;\n" +
            "    float dispPx = refractCurve * 2.0;\n" +
            "    float2 samplePos = fragCoord - n * refractPx;\n" +
            "    half4 cR = content.eval(samplePos - n * dispPx);\n" +
            "    half4 cG = content.eval(samplePos);\n" +
            "    half4 cB = content.eval(samplePos + n * dispPx);\n" +
            "    float3 base = float3(cR.r, cG.g, cB.b);\n" +
            "    float luma = dot(base, float3(0.2126, 0.7152, 0.0722));\n" +
            "    float sat = darkMode > 0.5 ? 1.24 : 1.16;\n" +
            "    base = clamp(mix(float3(luma), base, sat), 0.0, 1.0);\n" +
            "    float vNorm = clamp((fragCoord.y - rect.y) / max(rect.w - rect.y, 1.0), 0.0, 1.0);\n" +
            "    float sheen = (1.0 - vNorm) * (darkMode > 0.5 ? 0.07 : 0.12);\n" +
            "    base = mix(base, tintColor.rgb, tintColor.a);\n" +
            "    base = clamp(base + float3(sheen), 0.0, 1.0);\n" +
            "    float rimBand = 1.0 - smoothstep(0.0, 3.0, inside);\n" +
            "    float2 lightDir = normalize(float2(-0.55, -0.83));\n" +
            "    float topLight = clamp(dot(n, lightDir), 0.0, 1.0);\n" +
            "    float bottomBounce = clamp(dot(n, -lightDir), 0.0, 1.0) * 0.45;\n" +
            "    float rimSpec = rimBand * (0.28 + 0.72 * topLight + bottomBounce) * edgeIntensity;\n" +
            "    float3 rimColor = darkMode > 0.5 ? float3(0.94, 0.97, 1.0) : float3(1.0, 1.0, 1.0);\n" +
            "    base = clamp(base + rimColor * rimSpec * (darkMode > 0.5 ? 0.34 : 0.62), 0.0, 1.0);\n" +
            "    if (touchAlpha > 0.001) {\n" +
            "        float maxDim = max(halfSize.x, halfSize.y) * 1.45;\n" +
            "        float dist = length(fragCoord - touch) / max(maxDim, 1.0);\n" +
            "        float glow = exp(-dist * dist * 4.2) * touchAlpha;\n" +
            "        float rimTouch = rimBand * exp(-dist * dist * 8.5) * touchAlpha;\n" +
            "        float3 glowCol = darkMode > 0.5 ? float3(0.86, 0.92, 1.0) : float3(1.0, 1.0, 1.0);\n" +
            "        base = clamp(base + glowCol * (glow * 0.22 + rimTouch * 0.36), 0.0, 1.0);\n" +
            "    }\n" +
            "    return half4(half3(base), 1.0);\n" +
            "}\n";

    static float dp(Context c, float value) {
        return value * c.getResources().getDisplayMetrics().density;
    }

    static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | ((alpha & 0xFF) << 24);
    }

    static int blendRgb(int a, int b, float ratio) {
        float inv = 1f - ratio;
        int r = Math.round(Color.red(a) * inv + Color.red(b) * ratio);
        int g = Math.round(Color.green(a) * inv + Color.green(b) * ratio);
        int bl = Math.round(Color.blue(a) * inv + Color.blue(b) * ratio);
        return Color.rgb(r, g, bl);
    }

    static Drawable ambientBackground(UiStyle ui) {
        return new AmbientDrawable(ui);
    }

    /** Applies a rounded soft-light glass surface + ripple + interactive touch light to a view. */
    static SurfaceDrawable attachSurface(View view, UiStyle ui, float radiusPx, int kind, boolean pressScale) {
        SurfaceDrawable surface = new SurfaceDrawable(view.getContext(), ui, radiusPx, kind);
        GradientDrawable mask = new GradientDrawable();
        mask.setColor(Color.WHITE);
        mask.setCornerRadius(radiusPx);
        int rippleColor = kind == KIND_ACCENT_PILL
                ? 0x38FFFFFF
                : (ui.dark ? 0x26FFFFFF : 0x164964DF);
        RippleDrawable ripple = new RippleDrawable(ColorStateList.valueOf(rippleColor), surface, mask);
        view.setBackground(ripple);
        if (!ui.dark && (kind == KIND_CARD || kind == KIND_GROUP)) {
            view.setElevation(dp(view.getContext(), 2.5f));
            if (Build.VERSION.SDK_INT >= 28) {
                view.setOutlineAmbientShadowColor(0x16223052);
                view.setOutlineSpotShadowColor(0x1E223052);
            }
        }
        view.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View v, Outline outline) {
                outline.setRoundRect(0, 0, v.getWidth(), v.getHeight(), Math.min(radiusPx, Math.min(v.getWidth(), v.getHeight()) * 0.5f));
            }
        });
        attachTouchLight(view, surface, null, pressScale ? (kind == KIND_ACCENT_PILL ? 0.976f : 0.988f) : 1f);
        return surface;
    }

    /** Applies a container-only soft-light glass panel (e.g. Settings grouped card, no press scale). */
    static SurfaceDrawable attachGroupSurface(View view, UiStyle ui, float radiusPx) {
        SurfaceDrawable surface = new SurfaceDrawable(view.getContext(), ui, radiusPx, KIND_GROUP);
        view.setBackground(surface);
        view.setClipToOutline(true);
        if (!ui.dark) {
            view.setElevation(dp(view.getContext(), 2.5f));
            if (Build.VERSION.SDK_INT >= 28) {
                view.setOutlineAmbientShadowColor(0x14223052);
                view.setOutlineSpotShadowColor(0x1C223052);
            }
        }
        view.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View v, Outline outline) {
                outline.setRoundRect(0, 0, v.getWidth(), v.getHeight(), Math.min(radiusPx, Math.min(v.getWidth(), v.getHeight()) * 0.5f));
            }
        });
        return surface;
    }

    /** Adds interactive touch-origin soft glow to an individual row inside a grouped glass card. */
    static void attachRowGlow(View row, UiStyle ui) {
        RowGlowDrawable glow = new RowGlowDrawable(ui);
        GradientDrawable mask = new GradientDrawable();
        mask.setColor(Color.WHITE);
        RippleDrawable ripple = new RippleDrawable(
                ColorStateList.valueOf(ui.dark ? 0x1AFFFFFF : 0x124964DF),
                glow,
                mask);
        row.setBackground(ripple);
        attachTouchLight(row, glow, null, 1f);
    }

    static void attachTouchLight(View view, TouchLightTarget target, View extraInvalidate, float pressedScale) {
        TouchLightController controller = new TouchLightController(view, target, extraInvalidate, pressedScale);
        view.setOnTouchListener(controller);
    }

    /** Draws a HyperOS 4 soft-light crystal badge for card icons (coordinate space 0..50). */
    static void drawGlassIconBadge(Canvas c, Paint paint, int accentColor, boolean dark) {
        RectF bounds = new RectF(0.5f, 0.5f, 49.5f, 49.5f);
        float radius = 15.5f;
        int topFill = withAlpha(blendRgb(accentColor, Color.WHITE, dark ? 0.16f : 0.42f), dark ? 86 : 44);
        int bottomFill = withAlpha(accentColor, dark ? 44 : 20);
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new LinearGradient(0f, 0f, 50f, 50f, topFill, bottomFill, Shader.TileMode.CLAMP));
        c.drawRoundRect(bounds, radius, radius, paint);

        paint.setShader(new RadialGradient(15f, 12f, 34f,
                withAlpha(Color.WHITE, dark ? 46 : 120),
                0x00FFFFFF,
                Shader.TileMode.CLAMP));
        c.drawRoundRect(bounds, radius, radius, paint);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.1f);
        paint.setShader(new LinearGradient(0f, 0f, 50f, 50f,
                new int[]{
                        withAlpha(Color.WHITE, dark ? 112 : 220),
                        withAlpha(accentColor, dark ? 96 : 64),
                        withAlpha(Color.WHITE, dark ? 52 : 140)
                },
                new float[]{0f, 0.52f, 1f},
                Shader.TileMode.CLAMP));
        c.drawRoundRect(bounds, radius, radius, paint);
        paint.setShader(null);
    }

    interface TouchLightTarget {
        void setTouchLight(float x, float y, float strength);
    }

    private static final class TouchLightController implements View.OnTouchListener {
        private final View view;
        private final TouchLightTarget target;
        private final View extraInvalidate;
        private final float pressedScale;
        private ValueAnimator animator;
        private float strength;
        private float lastX;
        private float lastY;

        TouchLightController(View view, TouchLightTarget target, View extraInvalidate, float pressedScale) {
            this.view = view;
            this.target = target;
            this.extraInvalidate = extraInvalidate;
            this.pressedScale = pressedScale;
        }

        @Override public boolean onTouch(View v, MotionEvent event) {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                lastX = event.getX();
                lastY = event.getY();
                animateTo(1f, 110);
                if (pressedScale < 0.999f && animatorsEnabled()) {
                    v.animate().scaleX(pressedScale).scaleY(pressedScale).setDuration(110)
                            .setInterpolator(new DecelerateInterpolator()).start();
                }
            } else if (action == MotionEvent.ACTION_MOVE) {
                lastX = event.getX();
                lastY = event.getY();
                target.setTouchLight(lastX, lastY, strength);
                v.invalidate();
                if (extraInvalidate != null) extraInvalidate.invalidate();
            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                animateTo(0f, 280);
                if (pressedScale < 0.999f) {
                    if (animatorsEnabled()) {
                        v.animate().scaleX(1f).scaleY(1f).setDuration(220)
                                .setInterpolator(new DecelerateInterpolator()).start();
                    } else {
                        v.setScaleX(1f);
                        v.setScaleY(1f);
                    }
                }
            }
            return false;
        }

        private boolean animatorsEnabled() {
            return Build.VERSION.SDK_INT < 26 || ValueAnimator.areAnimatorsEnabled();
        }

        private void animateTo(float end, long duration) {
            if (animator != null) animator.cancel();
            if (!animatorsEnabled()) {
                strength = end;
                target.setTouchLight(lastX, lastY, strength);
                view.invalidate();
                if (extraInvalidate != null) extraInvalidate.invalidate();
                return;
            }
            animator = ValueAnimator.ofFloat(strength, end);
            animator.setDuration(duration);
            animator.setInterpolator(new DecelerateInterpolator());
            animator.addUpdateListener(a -> {
                strength = (Float) a.getAnimatedValue();
                target.setTouchLight(lastX, lastY, strength);
                view.invalidate();
                if (extraInvalidate != null) extraInvalidate.invalidate();
            });
            animator.start();
        }
    }

    /** Ambient color-perceiving canvas behind all SoftGlass surfaces. */
    static final class AmbientDrawable extends Drawable {
        private final UiStyle ui;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
        private int lastW, lastH;
        private Shader topOrb, bottomOrb, topVeil;

        AmbientDrawable(UiStyle ui) {
            this.ui = ui;
        }

        private void ensureShaders(int w, int h) {
            if (w <= 0 || h <= 0 || (w == lastW && h == lastH)) return;
            lastW = w;
            lastH = h;
            float r1 = Math.max(w, h) * 0.68f;
            float r2 = Math.max(w, h) * 0.62f;
            int pColor = ui.ambientPrimary;
            int sColor = ui.ambientSecondary;
            topOrb = new RadialGradient(w * 0.14f, h * 0.08f, r1,
                    new int[]{
                            withAlpha(pColor, ui.dark ? 44 : 42),
                            withAlpha(pColor, ui.dark ? 18 : 16),
                            withAlpha(pColor, 0)
                    },
                    new float[]{0f, 0.52f, 1f},
                    Shader.TileMode.CLAMP);
            bottomOrb = new RadialGradient(w * 0.88f, h * 0.88f, r2,
                    new int[]{
                            withAlpha(sColor, ui.dark ? 34 : 34),
                            withAlpha(sColor, ui.dark ? 12 : 12),
                            withAlpha(sColor, 0)
                    },
                    new float[]{0f, 0.55f, 1f},
                    Shader.TileMode.CLAMP);
            topVeil = new LinearGradient(0f, 0f, 0f, h,
                    ui.dark ? 0x14FFFFFF : 0x66FFFFFF,
                    ui.dark ? 0x00000000 : 0x00FFFFFF,
                    Shader.TileMode.CLAMP);
        }

        @Override public void draw(Canvas canvas) {
            Rect b = getBounds();
            int w = b.width(), h = b.height();
            if (w <= 0 || h <= 0) return;
            ensureShaders(w, h);
            canvas.save();
            canvas.translate(b.left, b.top);
            paint.setShader(null);
            paint.setColor(ui.background);
            canvas.drawRect(0, 0, w, h, paint);
            paint.setShader(topOrb);
            canvas.drawRect(0, 0, w, h, paint);
            paint.setShader(bottomOrb);
            canvas.drawRect(0, 0, w, h, paint);
            paint.setShader(topVeil);
            canvas.drawRect(0, 0, w, h, paint);
            paint.setShader(null);
            canvas.restore();
        }

        @Override public void setAlpha(int alpha) {}
        @Override public void setColorFilter(ColorFilter colorFilter) {}
        @Override public int getOpacity() { return PixelFormat.OPAQUE; }
    }

    /** Multi-layer HyperOS 4 soft-light glass surface drawable with 2.5D specular bevel & touch glow. */
    static final class SurfaceDrawable extends Drawable implements TouchLightTarget {
        private final UiStyle ui;
        private final float radiusPx;
        private final int kind;
        private final float density;
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
        private final Paint sheenPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint rimGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private final RectF strokeRect = new RectF();
        private boolean liveAgslBackdrop;
        private boolean liveBlurBackdrop;
        private float touchX, touchY, touchStrength;
        private int cachedW, cachedH;

        SurfaceDrawable(Context c, UiStyle ui, float radiusPx, int kind) {
            this.ui = ui;
            this.radiusPx = radiusPx;
            this.kind = kind;
            this.density = c.getResources().getDisplayMetrics().density;
            borderPaint.setStyle(Paint.Style.STROKE);
            rimGlowPaint.setStyle(Paint.Style.STROKE);
        }

        void setBackdropState(boolean liveBlur, boolean liveAgsl) {
            if (this.liveBlurBackdrop != liveBlur || this.liveAgslBackdrop != liveAgsl) {
                this.liveBlurBackdrop = liveBlur;
                this.liveAgslBackdrop = liveAgsl;
                cachedW = 0;
            }
        }

        float touchX() { return touchX; }
        float touchY() { return touchY; }
        float touchStrength() { return touchStrength; }
        float radiusPx() { return radiusPx; }
        int kind() { return kind; }

        @Override public void setTouchLight(float x, float y, float strength) {
            this.touchX = x;
            this.touchY = y;
            this.touchStrength = strength;
            invalidateSelf();
        }

        private void rebuildGradients(int w, int h) {
            if (w <= 0 || h <= 0) return;
            cachedW = w;
            cachedH = h;
            float stroke = (kind == KIND_ACCENT_PILL ? 1.15f : 1.05f) * density;
            borderPaint.setStrokeWidth(stroke);
            rimGlowPaint.setStrokeWidth(stroke * 1.45f);
            rect.set(0f, 0f, w, h);
            float inset = stroke * 0.5f;
            strokeRect.set(inset, inset, w - inset, h - inset);

            int topFill, bottomFill;
            if (kind == KIND_ACCENT_PILL) {
                int base = ui.accent;
                int topRgb = blendRgb(base, Color.WHITE, ui.dark ? 0.14f : 0.12f);
                int botRgb = blendRgb(base, 0xFF1F3599, 0.18f);
                int alphaTop = liveBlurBackdrop ? 206 : 242;
                int alphaBot = liveBlurBackdrop ? 186 : 235;
                topFill = withAlpha(topRgb, alphaTop);
                bottomFill = withAlpha(botRgb, alphaBot);
            } else if (kind == KIND_NAV_PILL) {
                if (ui.dark) {
                    int tint = blendRgb(0xFF1F2430, ui.ambientPrimary, 0.12f);
                    topFill = withAlpha(tint, liveBlurBackdrop ? 116 : 196);
                    bottomFill = withAlpha(blendRgb(0xFF141822, ui.ambientPrimary, 0.08f), liveBlurBackdrop ? 96 : 176);
                } else {
                    topFill = withAlpha(Color.WHITE, liveBlurBackdrop ? 168 : 228);
                    bottomFill = withAlpha(0xFFF3F6FC, liveBlurBackdrop ? 142 : 206);
                }
            } else if (kind == KIND_POPUP) {
                if (ui.dark) {
                    int tint = blendRgb(0xFF202532, ui.ambientPrimary, 0.10f);
                    topFill = withAlpha(tint, liveBlurBackdrop ? 174 : 238);
                    bottomFill = withAlpha(blendRgb(0xFF161A24, ui.ambientPrimary, 0.06f), liveBlurBackdrop ? 162 : 230);
                } else {
                    topFill = withAlpha(Color.WHITE, liveBlurBackdrop ? 196 : 244);
                    bottomFill = withAlpha(0xFFF5F7FC, liveBlurBackdrop ? 178 : 236);
                }
            } else {
                // KIND_CARD & KIND_GROUP
                if (ui.dark) {
                    int tintTop = blendRgb(0xFF232836, ui.ambientPrimary, 0.11f);
                    int tintBot = blendRgb(0xFF171B25, ui.ambientSecondary, 0.07f);
                    topFill = withAlpha(tintTop, kind == KIND_CARD ? 184 : 178);
                    bottomFill = withAlpha(tintBot, kind == KIND_CARD ? 160 : 156);
                } else {
                    topFill = withAlpha(Color.WHITE, kind == KIND_CARD ? 222 : 216);
                    bottomFill = withAlpha(0xFFF6F8FD, kind == KIND_CARD ? 190 : 186);
                }
            }
            fillPaint.setShader(new LinearGradient(0f, 0f, 0f, h, topFill, bottomFill, Shader.TileMode.CLAMP));

            int sheenTop = kind == KIND_ACCENT_PILL
                    ? 0x38FFFFFF
                    : (ui.dark ? 0x16FFFFFF : 0x55FFFFFF);
            sheenPaint.setShader(new LinearGradient(0f, 0f, 0f, h * 0.55f, sheenTop, 0x00FFFFFF, Shader.TileMode.CLAMP));

            int[] rimColors;
            if (kind == KIND_ACCENT_PILL) {
                rimColors = new int[]{0x96FFFFFF, 0x26FFFFFF, 0x14FFFFFF, 0x4CFFFFFF};
            } else if (ui.dark) {
                rimColors = new int[]{0x58FFFFFF, 0x20FFFFFF, 0x10FFFFFF, 0x2EFFFFFF};
            } else {
                rimColors = new int[]{0xFFFFFFFF, 0xB8FFFFFF, 0x52C8D2E6, 0xD4FFFFFF};
            }
            borderPaint.setShader(new LinearGradient(0f, 0f, w, h, rimColors, new float[]{0f, 0.36f, 0.72f, 1f}, Shader.TileMode.CLAMP));
        }

        @Override public void draw(Canvas canvas) {
            Rect b = getBounds();
            int w = b.width(), h = b.height();
            if (w <= 0 || h <= 0) return;
            if (w != cachedW || h != cachedH) rebuildGradients(w, h);
            float r = Math.min(radiusPx, Math.min(w, h) * 0.5f);

            canvas.save();
            canvas.translate(b.left, b.top);
            if (!liveAgslBackdrop) {
                canvas.drawRoundRect(rect, r, r, fillPaint);
                canvas.drawRoundRect(rect, r, r, sheenPaint);
                if (touchStrength > 0.005f) {
                    float glowRadius = Math.max(w, h) * 0.68f;
                    int coreAlpha = Math.round((kind == KIND_ACCENT_PILL ? 82 : (ui.dark ? 54 : 115)) * touchStrength);
                    int coreColor = kind == KIND_ACCENT_PILL
                            ? withAlpha(Color.WHITE, coreAlpha)
                            : withAlpha(ui.dark ? blendRgb(Color.WHITE, ui.ambientPrimary, 0.32f) : Color.WHITE, coreAlpha);
                    glowPaint.setShader(new RadialGradient(touchX, touchY, Math.max(glowRadius, 1f),
                            new int[]{coreColor, withAlpha(coreColor, coreAlpha / 3), 0x00FFFFFF},
                            new float[]{0f, 0.48f, 1f},
                            Shader.TileMode.CLAMP));
                    canvas.drawRoundRect(rect, r, r, glowPaint);
                }
                canvas.drawRoundRect(strokeRect, r, r, borderPaint);
                if (touchStrength > 0.005f) {
                    float rimRadius = Math.max(w, h) * 0.42f;
                    int rimAlpha = Math.round((ui.dark ? 150 : 220) * touchStrength);
                    rimGlowPaint.setShader(new RadialGradient(touchX, touchY, Math.max(rimRadius, 1f),
                            withAlpha(Color.WHITE, rimAlpha), 0x00FFFFFF, Shader.TileMode.CLAMP));
                    canvas.drawRoundRect(strokeRect, r, r, rimGlowPaint);
                }
            } else {
                // AGSL shader already rendered live refracted backdrop, tint, specular bevel & touch light.
                // Paint only an ultra-crisp vector hairline border so vector text edges & corner curves stay razor sharp.
                borderPaint.setAlpha(ui.dark ? 96 : 165);
                canvas.drawRoundRect(strokeRect, r, r, borderPaint);
                borderPaint.setAlpha(255);
            }
            canvas.restore();
        }

        @Override public void setAlpha(int alpha) {}
        @Override public void setColorFilter(ColorFilter colorFilter) {}
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    /** Soft interactive touch light for rows inside a grouped glass card or popup. */
    private static final class RowGlowDrawable extends Drawable implements TouchLightTarget {
        private final UiStyle ui;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float x, y, strength;

        RowGlowDrawable(UiStyle ui) { this.ui = ui; }

        @Override public void setTouchLight(float x, float y, float strength) {
            this.x = x;
            this.y = y;
            this.strength = strength;
            invalidateSelf();
        }

        @Override public void draw(Canvas canvas) {
            if (strength <= 0.005f) return;
            Rect b = getBounds();
            int w = b.width(), h = b.height();
            if (w <= 0 || h <= 0) return;
            float r = Math.max(w, h) * 0.55f;
            int color = ui.dark ? blendRgb(Color.WHITE, ui.ambientPrimary, 0.28f) : ui.ambientPrimary;
            int alpha = Math.round((ui.dark ? 44 : 32) * strength);
            paint.setShader(new RadialGradient(b.left + x, b.top + y, Math.max(r, 1f),
                    withAlpha(color, alpha), 0x00FFFFFF, Shader.TileMode.CLAMP));
            canvas.drawRect(b, paint);
        }

        @Override public void setAlpha(int alpha) {}
        @Override public void setColorFilter(ColorFilter colorFilter) {}
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    /** Hardware-accelerated RenderEffect + AGSL RuntimeShader helpers isolated by API level. */
    private static final class Api31 {
        static Object blur(float radiusPx) {
            return RenderEffect.createBlurEffect(radiusPx, radiusPx, Shader.TileMode.CLAMP);
        }
        static Object chain(Object outer, Object inner) {
            return RenderEffect.createChainEffect((RenderEffect) outer, (RenderEffect) inner);
        }
        static void setRenderEffect(RenderNode node, Object effect) {
            node.setRenderEffect((RenderEffect) effect);
        }
    }

    private static final class Api33 {
        static Object createGlassShader() {
            try {
                return new RuntimeShader(GLASS_AGSL);
            } catch (Throwable ignored) {
                return null;
            }
        }
        static Object createRefractedEffect(
                Object shaderObj,
                float blurPx,
                float left, float top, float right, float bottom,
                float radiusPx,
                float touchX, float touchY, float touchStrength,
                int tintArgb,
                boolean dark,
                float edgeIntensity) {
            RuntimeShader shader = (RuntimeShader) shaderObj;
            shader.setFloatUniform("rect", left, top, right, bottom);
            shader.setFloatUniform("radius", radiusPx);
            shader.setFloatUniform("touch", touchX, touchY);
            shader.setFloatUniform("touchAlpha", touchStrength);
            shader.setFloatUniform("tintColor",
                    Color.red(tintArgb) / 255f,
                    Color.green(tintArgb) / 255f,
                    Color.blue(tintArgb) / 255f,
                    Color.alpha(tintArgb) / 255f);
            shader.setFloatUniform("darkMode", dark ? 1f : 0f);
            shader.setFloatUniform("edgeIntensity", edgeIntensity);
            Object blur = Api31.blur(blurPx);
            Object refract = RenderEffect.createRuntimeShaderEffect(shader, "content");
            return Api31.chain(refract, blur);
        }
    }

    /**
     * FrameLayout host that renders live blurred + AGSL 2.5D edge-refracted backdrop behind
     * registered floating glass overlays (Tap-to-Pay capsule, floating nav buttons).
     * Automatically degrades cleanly on API 30 or software Canvas draws.
     */
    static final class BackdropHost extends FrameLayout {
        private final UiStyle ui;
        private final AmbientDrawable ambient;
        private final List<OverlayEntry> overlays = new ArrayList<>();
        private final Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path clipPath = new Path();
        private final RectF tempRect = new RectF();
        private RenderNode backdropNode;

        BackdropHost(Context context, UiStyle ui) {
            super(context);
            this.ui = ui;
            this.ambient = new AmbientDrawable(ui);
        }

        void bindScroll(ScrollView scroll) {
            scroll.setOnScrollChangeListener((v, sx, sy, osx, osy) -> {
                if (!overlays.isEmpty()) postInvalidateOnAnimation();
            });
        }

        SurfaceDrawable registerGlassOverlay(View target, float radiusPx, int kind, float blurDp, boolean pressScale) {
            SurfaceDrawable surface = attachSurface(target, ui, radiusPx, kind, pressScale);
            // Re-wire touch light so BackdropHost also invalidates on touch light animation frames.
            attachTouchLight(target, surface, this, pressScale ? (kind == KIND_ACCENT_PILL ? 0.976f : 0.988f) : 1f);
            overlays.add(new OverlayEntry(target, surface, dp(getContext(), blurDp), kind));
            return surface;
        }

        private boolean isOverlay(View child) {
            for (int i = 0; i < overlays.size(); i++) {
                if (overlays.get(i).view == child) return true;
            }
            return false;
        }

        private OverlayEntry findOverlay(View child) {
            for (int i = 0; i < overlays.size(); i++) {
                OverlayEntry entry = overlays.get(i);
                if (entry.view == child) return entry;
            }
            return null;
        }

        @Override protected void dispatchDraw(Canvas canvas) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) {
                super.dispatchDraw(canvas);
                return;
            }
            boolean useLive = ui.glass && Build.VERSION.SDK_INT >= 31 && canvas.isHardwareAccelerated() && !overlays.isEmpty();
            if (!useLive) {
                for (int i = 0; i < overlays.size(); i++) overlays.get(i).surface.setBackdropState(false, false);
                ambient.setBounds(0, 0, w, h);
                ambient.draw(canvas);
                super.dispatchDraw(canvas);
                return;
            }

            if (backdropNode == null) backdropNode = new RenderNode("softglass_backdrop");
            backdropNode.setPosition(0, 0, w, h);
            backdropNode.setClipToBounds(true);

            long drawingTime = getDrawingTime();
            Canvas rc = backdropNode.beginRecording(w, h);
            try {
                ambient.setBounds(0, 0, w, h);
                ambient.draw(rc);
                int count = getChildCount();
                for (int i = 0; i < count; i++) {
                    View child = getChildAt(i);
                    if (child.getVisibility() == VISIBLE && !isOverlay(child)) {
                        drawChild(rc, child, drawingTime);
                    }
                }
            } finally {
                backdropNode.endRecording();
            }

            canvas.drawRenderNode(backdropNode);

            int count = getChildCount();
            for (int i = 0; i < count; i++) {
                View child = getChildAt(i);
                if (child.getVisibility() != VISIBLE) continue;
                OverlayEntry entry = findOverlay(child);
                if (entry != null) {
                    drawLiveGlassBackdrop(canvas, entry);
                    drawChild(canvas, child, drawingTime);
                }
            }
        }

        private void drawLiveGlassBackdrop(Canvas canvas, OverlayEntry entry) {
            View v = entry.view;
            int vw = v.getWidth(), vh = v.getHeight();
            if (vw <= 0 || vh <= 0) return;

            int pad = Math.max(12, Math.round(entry.blurPx * 1.15f));
            int nodeW = vw + pad * 2;
            int nodeH = vh + pad * 2;
            if (entry.blurNode == null) entry.blurNode = new RenderNode("softglass_overlay");
            entry.blurNode.setPosition(0, 0, nodeW, nodeH);
            entry.blurNode.setClipToBounds(true);

            Canvas bc = entry.blurNode.beginRecording(nodeW, nodeH);
            try {
                bc.translate(pad - v.getX(), pad - v.getY());
                bc.drawRenderNode(backdropNode);
            } finally {
                entry.blurNode.endRecording();
            }

            float radius = Math.min(entry.surface.radiusPx(), Math.min(vw, vh) * 0.5f);
            boolean agslActive = false;
            float tx = entry.surface.touchX();
            float ty = entry.surface.touchY();
            float ts = entry.surface.touchStrength();
            boolean effectDirty = entry.lastW != vw || entry.lastH != vh
                    || entry.lastTouchX != tx || entry.lastTouchY != ty || entry.lastTouchStrength != ts;
            if (Build.VERSION.SDK_INT >= 33) {
                if (!entry.shaderTried) {
                    entry.shaderTried = true;
                    entry.shader = Api33.createGlassShader();
                }
                if (entry.shader != null) {
                    agslActive = true;
                    if (effectDirty || entry.cachedEffect == null) {
                        int tint = overlayTintColor(entry.kind, ui);
                        float edge = entry.kind == KIND_ACCENT_PILL ? 1.15f : 1.0f;
                        entry.cachedEffect = Api33.createRefractedEffect(
                                entry.shader,
                                entry.blurPx,
                                pad, pad, pad + vw, pad + vh,
                                radius,
                                pad + tx,
                                pad + ty,
                                ts,
                                tint,
                                ui.dark,
                                edge);
                        entry.lastW = vw;
                        entry.lastH = vh;
                        entry.lastTouchX = tx;
                        entry.lastTouchY = ty;
                        entry.lastTouchStrength = ts;
                        Api31.setRenderEffect(entry.blurNode, entry.cachedEffect);
                    }
                }
            }
            if (!agslActive && (effectDirty || entry.cachedEffect == null)) {
                entry.cachedEffect = Api31.blur(entry.blurPx);
                entry.lastW = vw;
                entry.lastH = vh;
                entry.lastTouchX = tx;
                entry.lastTouchY = ty;
                entry.lastTouchStrength = ts;
                Api31.setRenderEffect(entry.blurNode, entry.cachedEffect);
            }
            entry.surface.setBackdropState(true, agslActive);

            canvas.save();
            float vx = v.getX(), vy = v.getY();
            float sx = v.getScaleX(), sy = v.getScaleY();
            if (sx != 1f || sy != 1f) {
                canvas.scale(sx, sy, vx + v.getPivotX(), vy + v.getPivotY());
            }

            // Soft floating shadow beneath glass pill
            tempRect.set(vx, vy + dp(getContext(), 2.5f), vx + vw, vy + vh + dp(getContext(), 2.5f));
            shadowPaint.setStyle(Paint.Style.FILL);
            shadowPaint.setColor(entry.kind == KIND_ACCENT_PILL
                    ? withAlpha(ui.accent, ui.dark ? 54 : 58)
                    : (ui.dark ? 0x44000000 : 0x1A1E2A44));
            canvas.drawRoundRect(tempRect, radius, radius, shadowPaint);

            tempRect.set(vx, vy, vx + vw, vy + vh);
            clipPath.reset();
            clipPath.addRoundRect(tempRect, radius, radius, Path.Direction.CW);
            canvas.clipPath(clipPath);
            canvas.translate(vx - pad, vy - pad);
            canvas.drawRenderNode(entry.blurNode);
            canvas.restore();
        }

        private static int overlayTintColor(int kind, UiStyle ui) {
            if (kind == KIND_ACCENT_PILL) {
                return withAlpha(ui.accent, ui.dark ? 194 : 206);
            }
            if (kind == KIND_NAV_PILL) {
                if (ui.dark) return withAlpha(blendRgb(0xFF1F2533, ui.ambientPrimary, 0.16f), 118);
                return withAlpha(Color.WHITE, 152);
            }
            if (ui.dark) return withAlpha(blendRgb(0xFF1F2430, ui.ambientPrimary, 0.10f), 174);
            return withAlpha(Color.WHITE, 186);
        }

        @Override protected void onDetachedFromWindow() {
            super.onDetachedFromWindow();
            if (backdropNode != null) {
                backdropNode.discardDisplayList();
                backdropNode = null;
            }
            for (int i = 0; i < overlays.size(); i++) {
                OverlayEntry e = overlays.get(i);
                if (e.blurNode != null) {
                    e.blurNode.discardDisplayList();
                    e.blurNode = null;
                }
            }
        }

        private static final class OverlayEntry {
            final View view;
            final SurfaceDrawable surface;
            final float blurPx;
            final int kind;
            RenderNode blurNode;
            Object shader;
            Object cachedEffect;
            boolean shaderTried;
            int lastW, lastH;
            float lastTouchX, lastTouchY, lastTouchStrength;

            OverlayEntry(View view, SurfaceDrawable surface, float blurPx, int kind) {
                this.view = view;
                this.surface = surface;
                this.blurPx = blurPx;
                this.kind = kind;
            }
        }
    }

    /**
     * Captures the underlying Activity content behind a PopupWindow and renders a live-styled
     * HyperOS 4 soft-light glass backdrop (API 33+ AGSL refraction + blur, API 31+ RenderEffect blur,
     * API 30 fast downsampled stack blur) inside the popup's exact bounds.
     */
    static final class PopupGlassFrame extends FrameLayout {
        private final UiStyle ui;
        private final float radiusPx;
        private final float blurPx;
        private final int padPx;
        private final SurfaceDrawable surface;
        private final Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Path clipPath = new Path();
        private final RectF boundsRect = new RectF();
        private final Rect srcRect = new Rect();
        private final RectF dstRect = new RectF();
        private Bitmap snapshot;
        private RenderNode blurNode;
        private Object shader;
        private Object cachedEffect;
        private boolean shaderTried;
        private int lastNodeW, lastNodeH;

        PopupGlassFrame(Activity activity, UiStyle ui, float radiusPx, int popupX, int popupY, int popupW, int popupH) {
            super(activity);
            this.ui = ui;
            this.radiusPx = radiusPx;
            this.blurPx = dp(activity, 20f);
            this.padPx = Math.max(12, Math.round(blurPx * 1.1f));
            this.surface = new SurfaceDrawable(activity, ui, radiusPx, KIND_POPUP);
            setWillNotDraw(false);
            setClipToOutline(true);
            setOutlineProvider(new ViewOutlineProvider() {
                @Override public void getOutline(View v, Outline outline) {
                    outline.setRoundRect(0, 0, v.getWidth(), v.getHeight(),
                            Math.min(radiusPx, Math.min(v.getWidth(), v.getHeight()) * 0.5f));
                }
            });
            this.snapshot = captureRegion(activity, popupX, popupY, popupW, popupH, padPx);
        }

        private Bitmap captureRegion(Activity activity, int x, int y, int w, int h, int pad) {
            if (w <= 0 || h <= 0) return null;
            try {
                View decor = activity.getWindow().getDecorView();
                if (decor.getWidth() <= 0 || decor.getHeight() <= 0) return null;
                int[] decorLoc = new int[2];
                decor.getLocationOnScreen(decorLoc);
                float scale = Build.VERSION.SDK_INT >= 31 ? 0.5f : 0.22f;
                int captureW = Math.max(4, Math.round((w + pad * 2) * scale));
                int captureH = Math.max(4, Math.round((h + pad * 2) * scale));
                Bitmap bmp = Bitmap.createBitmap(captureW, captureH, Bitmap.Config.ARGB_8888);
                Canvas c = new Canvas(bmp);
                c.drawColor(ui.background);
                c.scale(scale, scale);
                c.translate(-(x - decorLoc[0] - pad), -(y - decorLoc[1] - pad));
                decor.draw(c);
                if (Build.VERSION.SDK_INT < 31) {
                    fastBoxBlur(bmp, 6);
                }
                return bmp;
            } catch (Throwable ignored) {
                return null;
            }
        }

        @Override protected void onDraw(Canvas canvas) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            float r = Math.min(radiusPx, Math.min(w, h) * 0.5f);

            if (snapshot != null && !snapshot.isRecycled()) {
                if (Build.VERSION.SDK_INT >= 31 && canvas.isHardwareAccelerated()) {
                    int nodeW = w + padPx * 2;
                    int nodeH = h + padPx * 2;
                    boolean rebuild = blurNode == null || !blurNode.hasDisplayList() || lastNodeW != nodeW || lastNodeH != nodeH;
                    if (rebuild) {
                        if (blurNode == null) blurNode = new RenderNode("softglass_popup");
                        blurNode.setPosition(0, 0, nodeW, nodeH);
                        blurNode.setClipToBounds(true);
                        Canvas bc = blurNode.beginRecording(nodeW, nodeH);
                        try {
                            srcRect.set(0, 0, snapshot.getWidth(), snapshot.getHeight());
                            dstRect.set(0, 0, nodeW, nodeH);
                            bc.drawBitmap(snapshot, srcRect, dstRect, bitmapPaint);
                        } finally {
                            blurNode.endRecording();
                        }
                        boolean agsl = false;
                        if (Build.VERSION.SDK_INT >= 33) {
                            if (!shaderTried) {
                                shaderTried = true;
                                shader = Api33.createGlassShader();
                            }
                            if (shader != null) {
                                agsl = true;
                                int tint = ui.dark
                                        ? withAlpha(blendRgb(0xFF1F2533, ui.ambientPrimary, 0.14f), 152)
                                        : withAlpha(Color.WHITE, 162);
                                cachedEffect = Api33.createRefractedEffect(
                                        shader, blurPx,
                                        padPx, padPx, padPx + w, padPx + h,
                                        r, 0f, 0f, 0f,
                                        tint, ui.dark, 1.05f);
                                Api31.setRenderEffect(blurNode, cachedEffect);
                            }
                        }
                        if (!agsl) {
                            cachedEffect = Api31.blur(blurPx);
                            Api31.setRenderEffect(blurNode, cachedEffect);
                        }
                        surface.setBackdropState(true, agsl);
                        lastNodeW = nodeW;
                        lastNodeH = nodeH;
                    }

                    canvas.save();
                    boundsRect.set(0, 0, w, h);
                    clipPath.reset();
                    clipPath.addRoundRect(boundsRect, r, r, Path.Direction.CW);
                    canvas.clipPath(clipPath);
                    canvas.translate(-padPx, -padPx);
                    canvas.drawRenderNode(blurNode);
                    canvas.restore();
                } else {
                    // API 30 or software fallback: draw pre-blurred snapshot
                    surface.setBackdropState(true, false);
                    canvas.save();
                    boundsRect.set(0, 0, w, h);
                    clipPath.reset();
                    clipPath.addRoundRect(boundsRect, r, r, Path.Direction.CW);
                    canvas.clipPath(clipPath);
                    srcRect.set(0, 0, snapshot.getWidth(), snapshot.getHeight());
                    dstRect.set(-padPx, -padPx, w + padPx, h + padPx);
                    canvas.drawBitmap(snapshot, srcRect, dstRect, bitmapPaint);
                    canvas.restore();
                }
            } else {
                surface.setBackdropState(false, false);
            }

            surface.setBounds(0, 0, w, h);
            surface.draw(canvas);
        }

        @Override protected void onDetachedFromWindow() {
            super.onDetachedFromWindow();
            if (snapshot != null && !snapshot.isRecycled()) {
                snapshot.recycle();
                snapshot = null;
            }
            if (blurNode != null) {
                blurNode.discardDisplayList();
                blurNode = null;
            }
        }

        /** Lightweight pure-Java 2-pass separable box blur for API 30 popup fallback. */
        private static void fastBoxBlur(Bitmap bitmap, int radius) {
            int w = bitmap.getWidth(), h = bitmap.getHeight();
            if (w < 2 || h < 2 || radius < 1) return;
            int[] src = new int[w * h];
            int[] tmp = new int[w * h];
            bitmap.getPixels(src, 0, w, 0, 0, w, h);
            int div = radius * 2 + 1;
            for (int pass = 0; pass < 2; pass++) {
                // Horizontal
                for (int y = 0; y < h; y++) {
                    int row = y * w;
                    int rSum = 0, gSum = 0, bSum = 0;
                    for (int i = -radius; i <= radius; i++) {
                        int c = src[row + Math.max(0, Math.min(w - 1, i))];
                        rSum += (c >> 16) & 0xFF;
                        gSum += (c >> 8) & 0xFF;
                        bSum += c & 0xFF;
                    }
                    for (int x = 0; x < w; x++) {
                        tmp[row + x] = 0xFF000000 | ((rSum / div) << 16) | ((gSum / div) << 8) | (bSum / div);
                        int add = src[row + Math.min(w - 1, x + radius + 1)];
                        int rem = src[row + Math.max(0, x - radius)];
                        rSum += ((add >> 16) & 0xFF) - ((rem >> 16) & 0xFF);
                        gSum += ((add >> 8) & 0xFF) - ((rem >> 8) & 0xFF);
                        bSum += (add & 0xFF) - (rem & 0xFF);
                    }
                }
                // Vertical
                for (int x = 0; x < w; x++) {
                    int rSum = 0, gSum = 0, bSum = 0;
                    for (int i = -radius; i <= radius; i++) {
                        int c = tmp[Math.max(0, Math.min(h - 1, i)) * w + x];
                        rSum += (c >> 16) & 0xFF;
                        gSum += (c >> 8) & 0xFF;
                        bSum += c & 0xFF;
                    }
                    for (int y = 0; y < h; y++) {
                        src[y * w + x] = 0xFF000000 | ((rSum / div) << 16) | ((gSum / div) << 8) | (bSum / div);
                        int add = tmp[Math.min(h - 1, y + radius + 1) * w + x];
                        int rem = tmp[Math.max(0, y - radius) * w + x];
                        rSum += ((add >> 16) & 0xFF) - ((rem >> 16) & 0xFF);
                        gSum += ((add >> 8) & 0xFF) - ((rem >> 8) & 0xFF);
                        bSum += (add & 0xFF) - (rem & 0xFF);
                    }
                }
            }
            bitmap.setPixels(src, 0, w, 0, 0, w, h);
        }
    }

    private SoftGlass() {}
}
