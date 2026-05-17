package com.example.vnre;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.graphics.text.LineBreaker;
import android.os.Build;
import android.text.Layout;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;

/**
 * Custom overlay view that renders a spotlight tutorial effect.
 * Dims the entire screen except for a highlighted target view,
 * displays a dialogue box positioned to avoid overlapping the target,
 * and connects them with a pointer arrow when applicable.
 */
public class TutorialOverlayView extends FrameLayout {

    private static final float DIM_ALPHA = 0.85f;
    private static final int DIM_COLOR = 0xE6000000;
    private static final int POINTER_SIZE_DP = 12;
    private static final int BUFFER_DP = 24;
    private static final int MIN_DIALOG_WIDTH_DP = 280;
    private static final int DIALOG_CORNER_RADIUS_DP = 16;
    private static final int SPOTLIGHT_CORNER_RADIUS_DP = 8;
    private static final long SPOTLIGHT_PULSE_DURATION = 1200L;

    private final Paint dimPaint;
    private final Paint clearPaint;
    private final Paint pointerPaint;
    private final Path pointerPath;

    private Bitmap spotlightBitmap;
    private Canvas spotlightCanvas;

    private View targetView;
    /** Activity content root passed into {@link #showStep}; used to resolve spotlight targets. */
    private View tutorialAnchorView;
    private final RectF spotlightRect = new RectF();
    /** Screen-coordinate holes punched through the dim layer (may be multiple for union spotlights). */
    private final ArrayList<RectF> spotlightHoleRects = new ArrayList<>();
    private float pulseScale = 1.0f;
    private ValueAnimator pulseAnimator;

    private LinearLayout dialogContainer;
    private BoundedScrollView messageScroll;
    private TextView tvDialogTitle;
    private TextView tvDialogMessage;
    private TextView tvStepIndicator;
    private Button btnDialogNext;
    private TextView tvSkip;

    private OnTutorialActionListener actionListener;
    private TutorialStepData currentStep;
    private int currentStepNumber = 1;
    private int totalSteps = 1;

    public TutorialOverlayView(@NonNull Context context) {
        this(context, null);
    }

    public TutorialOverlayView(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public TutorialOverlayView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        setWillNotDraw(false);
        setLayerType(LAYER_TYPE_SOFTWARE, null);

        dimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        dimPaint.setColor(DIM_COLOR);
        dimPaint.setAlpha((int) (255 * DIM_ALPHA));

        clearPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        clearPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
        clearPaint.setAntiAlias(true);

        pointerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        pointerPaint.setColor(0xCC404060); // Match pointer color to container background with same transparency
        pointerPaint.setStyle(Paint.Style.FILL);
        pointerPaint.setAntiAlias(true);

        pointerPath = new Path();

        buildDialogUI(context);
        setVisibility(GONE);
    }

    private void buildDialogUI(Context context) {
        dialogContainer = new LinearLayout(context);
        dialogContainer.setOrientation(LinearLayout.VERTICAL);
        int padPx = dpToPx(16);
        dialogContainer.setPadding(padPx, padPx, padPx, padPx);

        GradientDrawable bg = new GradientDrawable();
        // Match document button's dark grayish-blue color with 80% transparency
        bg.setColor(0xCC404060);
        bg.setCornerRadius(dpToPx(DIALOG_CORNER_RADIUS_DP));
        dialogContainer.setBackground(bg);
        // Remove minimum width to let container adapt perfectly to text content
        dialogContainer.setMinimumWidth(0);

        LayoutParams dialogParams = new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dialogContainer.setLayoutParams(dialogParams);
        dialogContainer.setAlpha(0f);

        tvStepIndicator = new TextView(context);
        tvStepIndicator.setTextColor(0xFF60A5FA);
        tvStepIndicator.setTextSize(TypedValue.COMPLEX_UNIT_SP, 8);
        tvStepIndicator.setTypeface(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.BOLD);
        tvStepIndicator.setLetterSpacing(0.1f);
        tvStepIndicator.setAllCaps(true);
        tvStepIndicator.setVisibility(GONE);
        LinearLayout.LayoutParams stepParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        stepParams.bottomMargin = dpToPx(4);
        tvStepIndicator.setLayoutParams(stepParams);
        dialogContainer.addView(tvStepIndicator);

        tvDialogTitle = new TextView(context);
        tvDialogTitle.setTextColor(0xFFFBBF24);
        tvDialogTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
        tvDialogTitle.setTypeface(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.BOLD);
        tvDialogTitle.setLetterSpacing(0.05f);
        tvDialogTitle.setAllCaps(true);
        tvDialogTitle.setVisibility(GONE);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleParams.bottomMargin = dpToPx(6);
        tvDialogTitle.setLayoutParams(titleParams);
        dialogContainer.addView(tvDialogTitle);

        messageScroll = new BoundedScrollView(context);
        messageScroll.setVerticalScrollBarEnabled(true);
        messageScroll.setScrollbarFadingEnabled(false);
        messageScroll.setClipToPadding(false);
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        // Only add bottom margin if continue button is visible, otherwise remove to eliminate space
        scrollParams.bottomMargin = 0;
        messageScroll.setLayoutParams(scrollParams);

        tvDialogMessage = new TextView(context);
        tvDialogMessage.setTextColor(0xFFF8FAFC);
        tvDialogMessage.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tvDialogMessage.setTypeface(android.graphics.Typeface.create(android.graphics.Typeface.SANS_SERIF, android.graphics.Typeface.NORMAL));
        tvDialogMessage.setLineSpacing(dpToPx(2), 1.15f);
        tvDialogMessage.setSingleLine(false);
        tvDialogMessage.setMaxLines(Integer.MAX_VALUE);
        tvDialogMessage.setHorizontallyScrolling(false);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tvDialogMessage.setBreakStrategy(LineBreaker.BREAK_STRATEGY_BALANCED);
            tvDialogMessage.setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NORMAL);
        }
        ScrollView.LayoutParams msgParams = new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tvDialogMessage.setLayoutParams(msgParams);
        messageScroll.addView(tvDialogMessage);
        dialogContainer.addView(messageScroll);

        btnDialogNext = new Button(context);
        btnDialogNext.setText("CONTINUE →");
        btnDialogNext.setTextColor(0xFFFFFFFF);
        btnDialogNext.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9);
        btnDialogNext.setTypeface(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.BOLD);
        btnDialogNext.setBackgroundColor(0xCC404060); // Same color as background to match
        btnDialogNext.setPadding(dpToPx(12), dpToPx(7), dpToPx(12), dpToPx(7));
        btnDialogNext.setAllCaps(true);
        btnDialogNext.setLetterSpacing(0.08f);
        LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        btnParams.gravity = Gravity.END;
        btnParams.topMargin = dpToPx(8); // Only add top margin when button is present
        btnDialogNext.setLayoutParams(btnParams);
        btnDialogNext.setOnClickListener(v -> {
            stopAnimations();
            if (actionListener != null) {
                actionListener.onNextClicked();
            }
        });
        dialogContainer.addView(btnDialogNext);

        addView(dialogContainer);

        tvSkip = new TextView(context);
        tvSkip.setText("✕ SKIP");
        tvSkip.setTextColor(0xFF64748B);
        tvSkip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tvSkip.setTypeface(android.graphics.Typeface.MONOSPACE);
        tvSkip.setPadding(dpToPx(8), dpToPx(8), dpToPx(8), dpToPx(8));
        tvSkip.setAllCaps(true);
        tvSkip.setLetterSpacing(0.1f);
        LayoutParams skipParams = new LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        skipParams.gravity = Gravity.TOP | Gravity.END;
        skipParams.setMargins(0, dpToPx(16), dpToPx(16), 0);
        tvSkip.setLayoutParams(skipParams);
        tvSkip.setOnClickListener(v -> {
            stopAnimations();
            if (actionListener != null) {
                actionListener.onSkipClicked();
            }
        });
        addView(tvSkip);
    }

    /**
     * Initialize and display a tutorial step.
     */
    public void showStep(@NonNull TutorialStepData step, @NonNull View anchorView) {
        showStep(step, anchorView, currentStepNumber, totalSteps);
    }

    /**
     * Initialize and display a tutorial step with step numbers.
     */
    public void showStep(@NonNull TutorialStepData step, @NonNull View anchorView, int stepNum, int total) {
        currentStep = step;
        tutorialAnchorView = anchorView;
        this.targetView = anchorView.findViewById(step.getTargetViewId());
        this.currentStepNumber = stepNum;
        this.totalSteps = total;

        if (targetView == null && step.getTargetViewId() != 0) {
            targetView = anchorView.getRootView().findViewById(step.getTargetViewId());
        }

        setVisibility(VISIBLE);
        setAlpha(0f);
        setClickable(step.isDimMode());
        cancelPulseAnimationOnly();
        dialogContainer.setClickable(true);
        // Use hardware layer for smoother animations with less CPU
        setLayerType(View.LAYER_TYPE_HARDWARE, null);
        animate().alpha(1f).setDuration(300).setInterpolator(new DecelerateInterpolator()).start();

        // Ensure overlay/dialog is on top of other UI (especially during drag operations)
        try {
            bringToFront();
            setElevation(dpToPx(32));
            dialogContainer.setElevation(dpToPx(36));
            invalidate();
        } catch (Throwable ignored) {
            // defensive: some devices may not support elevation adjustments at this layer
        }

        // Step indicator is always hidden
        tvStepIndicator.setVisibility(GONE);

        tvDialogTitle.setText(step.getTitle());
        tvDialogTitle.setVisibility(step.getTitle().isEmpty() ? GONE : VISIBLE);

        tvSkip.setVisibility(step.isAllowSkip() ? VISIBLE : GONE);

        StringBuilder msg = new StringBuilder(step.getMessage());
        if (step.isRequiresAction()) {
            msg.append("\n\n").append("");
        }
        tvDialogMessage.setText(msg.toString());

        if (step.isRequiresAction()) {
            btnDialogNext.setVisibility(GONE);
        } else {
            btnDialogNext.setVisibility(VISIBLE);
            btnDialogNext.setEnabled(true);
            btnDialogNext.setAlpha(1f);
        }

        dialogContainer.setAlpha(1f);

        getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
            @Override
            public void onGlobalLayout() {
                getViewTreeObserver().removeOnGlobalLayoutListener(this);
                computePositions();
                messageScroll.post(() -> messageScroll.scrollTo(0, 0));
            }
        });

        requestLayout();
    }

    private void cancelPulseAnimationOnly() {
        if (pulseAnimator != null) {
            pulseAnimator.cancel();
            pulseAnimator = null;
        }
        pulseScale = 1f;
    }

    private View resolveStepView(View anchorView, int viewId) {
        if (anchorView == null || viewId == 0) return null;
        View v = anchorView.findViewById(viewId);
        if (v == null) {
            v = anchorView.getRootView().findViewById(viewId);
        }
        return v;
    }

    private RectF spotlightHoleForView(View v, int padPx) {
        int[] loc = new int[2];
        v.getLocationOnScreen(loc);
        float left = loc[0] - padPx;
        float top = loc[1] - padPx;
        float right = loc[0] + v.getWidth() + padPx;
        float bottom = loc[1] + v.getHeight() + padPx;
        return new RectF(left, top, right, bottom);
    }

    private void convertSpotlightHolesFromScreenToLocal() {
        if (spotlightHoleRects.isEmpty()) return;
        int[] ov = new int[2];
        getLocationOnScreen(ov);
        for (int i = 0; i < spotlightHoleRects.size(); i++) {
            spotlightHoleRects.get(i).offset(-ov[0], -ov[1]);
        }
        spotlightRect.offset(-ov[0], -ov[1]);
    }

    private boolean touchInsideSpotlightHoles(float localX, float localY) {
        for (int i = 0; i < spotlightHoleRects.size(); i++) {
            if (spotlightHoleRects.get(i).contains(localX, localY)) {
                return true;
            }
        }
        return false;
    }

    private static float clampFloat(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }

    /** Keeps long tutorial copy readable: caps scroll region height so the panel stays on-screen. */
    private void applyMessageScrollMaxHeight(int screenH, int buffer) {
        if (messageScroll == null || screenH <= 0) {
            return;
        }
        int chrome = dpToPx(48);
        if (tvDialogTitle.getVisibility() == VISIBLE) {
            chrome += dpToPx(48);
        }
        // Remove extra padding when there's no continue button to eliminate blank space
        if (btnDialogNext.getVisibility() == VISIBLE) {
            chrome += dpToPx(60);
        } else {
            chrome += dpToPx(0);
        }
        chrome += dpToPx(0);
        int maxScroll = screenH - 2 * buffer - chrome;
        maxScroll = Math.max(dpToPx(104), Math.min(maxScroll, (int) (screenH * 0.52f)));
        messageScroll.setMaxHeightPx(maxScroll);
    }

    private void computePositions() {
        int screenW = getWidth();
        int screenH = getHeight();
        int buffer = dpToPx(BUFFER_DP);
        applyMessageScrollMaxHeight(screenH, buffer);
        cancelPulseAnimationOnly();
        spotlightHoleRects.clear();

        TutorialStepData.TextPosition pos = currentStep.getForcedPosition();

        // Full-screen hint positions (no spotlight geometry)
        if (pos == TutorialStepData.TextPosition.CENTER || pos == TutorialStepData.TextPosition.BOTTOM_LEFT) {
            int widthSpec = View.MeasureSpec.makeMeasureSpec(Math.max(0, screenW - 2 * buffer), View.MeasureSpec.AT_MOST);
            int heightSpec = View.MeasureSpec.makeMeasureSpec(Math.max(0, screenH - 2 * buffer), View.MeasureSpec.AT_MOST);
            dialogContainer.measure(widthSpec, heightSpec);

            int dialogWidth = dialogContainer.getMeasuredWidth();
            int dialogHeight = dialogContainer.getMeasuredHeight();
            if (dialogWidth == 0) {
                dialogWidth = dpToPx(MIN_DIALOG_WIDTH_DP);
                dialogHeight = dpToPx(120);
            }

            float dialogX;
            float dialogY;
            if (pos == TutorialStepData.TextPosition.CENTER) {
                dialogX = (screenW - dialogWidth) / 2f;
                dialogY = (screenH - dialogHeight) / 2f;
            } else {
                dialogX = buffer;
                dialogY = screenH - dialogHeight - buffer;
            }
            dialogX = clampFloat(dialogX, buffer, Math.max(buffer, screenW - dialogWidth - buffer));
            dialogY = clampFloat(dialogY, buffer, Math.max(buffer, screenH - dialogHeight - buffer));
            dialogContainer.setX(dialogX);
            dialogContainer.setY(dialogY);
            initSpotlightBitmap();
            return;
        }

        View anchorView = tutorialAnchorView != null ? tutorialAnchorView : getRootView();
        int pad = dpToPx((int) currentStep.getSpotlightPaddingDp());

        if (currentStep.hasSpotlightUnion()) {
            int[] ids = currentStep.getSpotlightUnionViewIds();
            spotlightRect.setEmpty();
            if (ids != null) {
                for (int id : ids) {
                    View v = resolveStepView(anchorView, id);
                    if (v == null) continue;
                    RectF hole = spotlightHoleForView(v, pad);
                    spotlightHoleRects.add(hole);
                    spotlightRect.union(hole);
                }
            }
        } else if (targetView != null) {
            RectF hole = spotlightHoleForView(targetView, pad);
            spotlightHoleRects.add(hole);
            spotlightRect.set(hole);
        }

        convertSpotlightHolesFromScreenToLocal();

        if (spotlightHoleRects.isEmpty()) {
            if (pos == TutorialStepData.TextPosition.TOP) {
                int widthSpec = View.MeasureSpec.makeMeasureSpec(Math.max(0, screenW - 2 * buffer), View.MeasureSpec.AT_MOST);
                int heightSpec = View.MeasureSpec.makeMeasureSpec(Math.max(0, screenH - 2 * buffer), View.MeasureSpec.AT_MOST);
                dialogContainer.measure(widthSpec, heightSpec);
                int dialogWidth = dialogContainer.getMeasuredWidth();
                int dialogHeight = dialogContainer.getMeasuredHeight();
                if (dialogWidth == 0) {
                    dialogWidth = dpToPx(MIN_DIALOG_WIDTH_DP);
                    dialogHeight = dpToPx(120);
                }
                float dialogX = (screenW - dialogWidth) / 2f;
                float dialogY = buffer;
                dialogX = clampFloat(dialogX, buffer, Math.max(buffer, screenW - dialogWidth - buffer));
                dialogY = clampFloat(dialogY, buffer, Math.max(buffer, screenH - dialogHeight - buffer));
                dialogContainer.setX(dialogX);
                dialogContainer.setY(dialogY);
            }
            initSpotlightBitmap();
            return;
        }

        float left = spotlightRect.left;
        float top = spotlightRect.top;
        float right = spotlightRect.right;
        float bottom = spotlightRect.bottom;

        int widthSpec = View.MeasureSpec.makeMeasureSpec(Math.max(0, screenW - 2 * buffer), View.MeasureSpec.AT_MOST);
        int heightSpec = View.MeasureSpec.makeMeasureSpec(Math.max(0, screenH - 2 * buffer), View.MeasureSpec.AT_MOST);
        dialogContainer.measure(widthSpec, heightSpec);

        int dialogWidth = dialogContainer.getMeasuredWidth();
        int dialogHeight = dialogContainer.getMeasuredHeight();
        if (dialogWidth == 0) {
            dialogWidth = dpToPx(MIN_DIALOG_WIDTH_DP);
            dialogHeight = dpToPx(120);
        }

        if (pos == TutorialStepData.TextPosition.AUTO) {
            pos = computeBestPosition(left, top, right, bottom, dialogWidth, dialogHeight, screenW, screenH, buffer);
        }

        float dialogX;
        float dialogY;
        float pointerTargetX;
        float pointerTargetY;
        float pointerDialogX;
        float pointerDialogY;

        switch (pos) {
            case TOP:
                dialogX = Math.max(buffer, Math.min(screenW - dialogWidth - buffer,
                        (left + right) / 2f - dialogWidth / 2f));
                dialogY = Math.max(buffer, Math.min(screenH - dialogHeight - buffer,
                        top - dialogHeight - dpToPx(POINTER_SIZE_DP) - buffer));
                pointerTargetX = (left + right) / 2f;
                pointerTargetY = top;
                pointerDialogX = dialogX + dialogWidth / 2f;
                pointerDialogY = dialogY + dialogHeight;
                break;
            case BOTTOM:
                dialogX = Math.max(buffer, Math.min(screenW - dialogWidth - buffer,
                        (left + right) / 2f - dialogWidth / 2f));
                dialogY = Math.max(buffer, Math.min(screenH - dialogHeight - buffer,
                        bottom + dpToPx(POINTER_SIZE_DP) + buffer));
                pointerTargetX = (left + right) / 2f;
                pointerTargetY = bottom;
                pointerDialogX = dialogX + dialogWidth / 2f;
                pointerDialogY = dialogY;
                break;
            case LEFT:
                dialogX = Math.max(buffer, Math.min(screenW - dialogWidth - buffer,
                        left - dialogWidth - dpToPx(POINTER_SIZE_DP) - buffer));
                dialogY = Math.max(buffer, Math.min(screenH - dialogHeight - buffer,
                        (top + bottom) / 2f - dialogHeight / 2f));
                pointerTargetX = left;
                pointerTargetY = (top + bottom) / 2f;
                pointerDialogX = dialogX + dialogWidth;
                pointerDialogY = dialogY + dialogHeight / 2f;
                break;
            case RIGHT:
            default:
                dialogX = Math.max(buffer, Math.min(screenW - dialogWidth - buffer,
                        right + dpToPx(POINTER_SIZE_DP) + buffer));
                dialogY = Math.max(buffer, Math.min(screenH - dialogHeight - buffer,
                        (top + bottom) / 2f - dialogHeight / 2f));
                pointerTargetX = right;
                pointerTargetY = (top + bottom) / 2f;
                pointerDialogX = dialogX;
                pointerDialogY = dialogY + dialogHeight / 2f;
                break;
        }

        dialogContainer.setX(dialogX);
        dialogContainer.setY(dialogY);

        buildPointerPath(pointerDialogX, pointerDialogY, pointerTargetX, pointerTargetY);

        initSpotlightBitmap();

        SettingsManager settings = SettingsManager.getInstance(getContext());
        if (currentStep.isDimMode() && settings.isSpotlightEnabled() && spotlightHoleRects.size() == 1) {
            startPulseAnimation();
        }
    }

    private TutorialStepData.TextPosition computeBestPosition(
            float targetLeft, float targetTop, float targetRight, float targetBottom,
            int dialogW, int dialogH, int screenW, int screenH, int buffer) {

        float centerX = (targetLeft + targetRight) / 2f;
        float centerY = (targetTop + targetBottom) / 2f;

        float spaceTop = targetTop - buffer;
        float spaceBottom = screenH - targetBottom - buffer;
        float spaceLeft = targetLeft - buffer;
        float spaceRight = screenW - targetRight - buffer;

        float scoreTop = (spaceTop > dialogH) ? spaceTop : 0;
        float scoreBottom = (spaceBottom > dialogH) ? spaceBottom : 0;
        float scoreLeft = (spaceLeft > dialogW) ? spaceLeft : 0;
        float scoreRight = (spaceRight > dialogW) ? spaceRight : 0;

        float centerBias = 0.8f;
        if (centerY < screenH / 2f) {
            scoreBottom *= centerBias;
        } else {
            scoreTop *= centerBias;
        }
        if (centerX < screenW / 2f) {
            scoreRight *= centerBias;
        } else {
            scoreLeft *= centerBias;
        }

        TutorialStepData.TextPosition best = TutorialStepData.TextPosition.BOTTOM;
        float bestScore = scoreBottom;

        if (scoreTop > bestScore) {
            bestScore = scoreTop;
            best = TutorialStepData.TextPosition.TOP;
        }
        if (scoreLeft > bestScore) {
            bestScore = scoreLeft;
            best = TutorialStepData.TextPosition.LEFT;
        }
        if (scoreRight > bestScore) {
            best = TutorialStepData.TextPosition.RIGHT;
        }

        return best;
    }

    private void buildPointerPath(float fromX, float fromY, float toX, float toY) {
        pointerPath.reset();
        float dx = toX - fromX;
        float dy = toY - fromY;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 1f) len = 1f;

        float nx = -dy / len;
        float ny = dx / len;
        int arrowHalf = dpToPx(POINTER_SIZE_DP);

        pointerPath.moveTo(fromX + nx * arrowHalf, fromY + ny * arrowHalf);
        pointerPath.lineTo(toX, toY);
        pointerPath.lineTo(fromX - nx * arrowHalf, fromY - ny * arrowHalf);
        pointerPath.close();
    }

    private void initSpotlightBitmap() {
        if (getWidth() <= 0 || getHeight() <= 0) return;

        if (spotlightBitmap != null &&
                (spotlightBitmap.getWidth() != getWidth() || spotlightBitmap.getHeight() != getHeight())) {
            spotlightBitmap.recycle();
            spotlightBitmap = null;
        }

        if (spotlightBitmap == null) {
            spotlightBitmap = Bitmap.createBitmap(getWidth(), getHeight(), Bitmap.Config.ARGB_8888);
            spotlightCanvas = new Canvas(spotlightBitmap);
        } else {
            spotlightCanvas.drawColor(0, PorterDuff.Mode.CLEAR);
        }

        if (currentStep == null || !currentStep.isDimMode()) {
            return;
        }

        spotlightCanvas.drawColor(DIM_COLOR);
        float corner = dpToPx(SPOTLIGHT_CORNER_RADIUS_DP);
        boolean circle = currentStep != null && currentStep.getShape() == TutorialStepData.SpotlightShape.CIRCLE;
        boolean applyPulse = spotlightHoleRects.size() == 1;

        if (spotlightHoleRects.isEmpty()) {
            return;
        }

        for (RectF base : spotlightHoleRects) {
            float cx = base.centerX();
            float cy = base.centerY();
            float scale = applyPulse ? pulseScale : 1f;
            float halfW = (base.width() / 2f) * scale;
            float halfH = (base.height() / 2f) * scale;

            if (circle) {
                float radius = Math.max(halfW, halfH);
                spotlightCanvas.drawCircle(cx, cy, radius, clearPaint);
            } else {
                RectF pulseRect = new RectF(cx - halfW, cy - halfH, cx + halfW, cy + halfH);
                spotlightCanvas.drawRoundRect(pulseRect, corner, corner, clearPaint);
            }
        }
    }

    private void startPulseAnimation() {
        if (pulseAnimator != null) pulseAnimator.cancel();

        pulseAnimator = ValueAnimator.ofFloat(1.0f, 1.08f, 1.0f);
        pulseAnimator.setDuration(SPOTLIGHT_PULSE_DURATION);
        pulseAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
        pulseAnimator.setRepeatCount(ValueAnimator.INFINITE);
        pulseAnimator.addUpdateListener(anim -> {
            pulseScale = (float) anim.getAnimatedValue();
            initSpotlightBitmap();
            invalidate();
        });
        // Reduce animation frequency to reduce CPU/GPU usage
        pulseAnimator.setStartDelay(500);
        pulseAnimator.start();
    }

    private void stopAnimations() {
        cancelPulseAnimationOnly();
    }

    /**
     * Dismiss this overlay with a fade-out animation.
     */
    public void dismiss(@Nullable Runnable onComplete) {
        stopAnimations();
        animate().alpha(0f).setDuration(250).setInterpolator(new DecelerateInterpolator())
                .setListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        setVisibility(GONE);
                        setLayerType(View.LAYER_TYPE_NONE, null); // Clear hardware layer to prevent memory leaks
                        if (onComplete != null) {
                            onComplete.run();
                        }
                    }
                }).start();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        // Only draw spotlight dim if dimMode is enabled (no pointer triangle)
        if (currentStep != null && currentStep.isDimMode()) {
            if (spotlightBitmap != null && !spotlightBitmap.isRecycled()) {
                canvas.drawBitmap(spotlightBitmap, 0, 0, null);
            }
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (currentStep != null && currentStep.isDimMode()) {
            float lx = event.getX();
            float ly = event.getY();
            if (!spotlightHoleRects.isEmpty() && touchInsideSpotlightHoles(lx, ly)) {
                return false;
            }
            if (spotlightHoleRects.isEmpty() && targetView != null) {
                int[] location = new int[2];
                targetView.getLocationOnScreen(location);
                int[] ov = new int[2];
                getLocationOnScreen(ov);
                int relativeLeft = location[0] - ov[0];
                int relativeTop = location[1] - ov[1];
                int relativeRight = relativeLeft + targetView.getWidth();
                int relativeBottom = relativeTop + targetView.getHeight();
                if (lx >= relativeLeft && lx <= relativeRight && ly >= relativeTop && ly <= relativeBottom) {
                    return false;
                }
            }
        }
        boolean handled = super.onTouchEvent(event);
        if (!handled && event.getAction() == MotionEvent.ACTION_UP) {
            // No child handled the touch — treat as a click for accessibility/lint
            performClick();
            return true;
        }
        return handled;
    }

    @Override
    public boolean performClick() {
        // Delegate to super for accessibility events
        super.performClick();
        return true;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w > 0 && h > 0) {
            initSpotlightBitmap();
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        stopAnimations();
        if (spotlightBitmap != null) {
            spotlightBitmap.recycle();
            spotlightBitmap = null;
        }
    }

    /** Scroll area with a maximum height so long tutorial text stays inside safe bounds. */
    private final class BoundedScrollView extends ScrollView {

        private int maxHeightPx = dpToPx(200);

        BoundedScrollView(Context context) {
            super(context);
        }

        void setMaxHeightPx(int maxPx) {
            maxHeightPx = Math.max(dpToPx(88), maxPx);
            requestLayout();
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            super.onMeasure(widthMeasureSpec,
                    View.MeasureSpec.makeMeasureSpec(maxHeightPx, View.MeasureSpec.AT_MOST));
        }
    }

    private int dpToPx(int dp) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, getResources().getDisplayMetrics());
    }

    public void setOnTutorialActionListener(OnTutorialActionListener listener) {
        this.actionListener = listener;
    }

    public void setStepNumbers(int current, int total) {
        this.currentStepNumber = current;
        this.totalSteps = total;
    }

    public interface OnTutorialActionListener {
        void onNextClicked();
        void onSkipClicked();
    }
}