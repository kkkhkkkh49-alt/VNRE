package com.example.vnre;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.PointF;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

/**
 * Custom overlay view that renders a spotlight tutorial effect.
 * Dims the entire screen except for a highlighted target view,
 * displays a typewriter-animated dialogue box positioned intelligently
 * to avoid overlapping the target, and connects them with a pointer arrow.
 */
public class TutorialOverlayView extends FrameLayout {

    private static final long TYPEWRITER_DELAY_MS = 30L;
    private static final float DIM_ALPHA = 0.82f;
    private static final int DIM_COLOR = 0xE6000000;
    private static final int POINTER_SIZE_DP = 12;
    private static final int BUFFER_DP = 20;
    private static final int MIN_DIALOG_WIDTH_DP = 260;
    private static final int DIALOG_CORNER_RADIUS_DP = 12;
    private static final int SPOTLIGHT_CORNER_RADIUS_DP = 8;
    private static final long SPOTLIGHT_PULSE_DURATION = 1200L;

    private final Paint dimPaint;
    private final Paint clearPaint;
    private final Paint pointerPaint;
    private final Path pointerPath;

    private Bitmap spotlightBitmap;
    private Canvas spotlightCanvas;

    private View targetView;
    private final RectF spotlightRect = new RectF();
    private float pulseScale = 1.0f;
    private ValueAnimator pulseAnimator;

    private LinearLayout dialogContainer;
    private TextView tvDialogTitle;
    private TextView tvDialogMessage;
    private Button btnDialogNext;
    private TextView tvSkip;

    private final Handler typewriterHandler = new Handler(Looper.getMainLooper());
    private Runnable typewriterRunnable;
    private String fullMessage = "";
    private int currentCharIndex = 0;

    private OnTutorialActionListener actionListener;
    private TutorialStepData currentStep;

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
        pointerPaint.setColor(0xFF1e3a5f);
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
        bg.setColor(0xE61e3a5f);
        bg.setCornerRadius(dpToPx(DIALOG_CORNER_RADIUS_DP));
        bg.setStroke(dpToPx(1), 0xFF3B82F6);
        dialogContainer.setBackground(bg);

        LayoutParams dialogParams = new LayoutParams(dpToPx(MIN_DIALOG_WIDTH_DP), ViewGroup.LayoutParams.WRAP_CONTENT);
        dialogContainer.setLayoutParams(dialogParams);
        dialogContainer.setAlpha(0f);

        tvDialogTitle = new TextView(context);
        tvDialogTitle.setTextColor(0xFF3B82F6);
        tvDialogTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tvDialogTitle.setTypeface(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.BOLD);
        tvDialogTitle.setLetterSpacing(0.15f);
        tvDialogTitle.setVisibility(GONE);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleParams.bottomMargin = dpToPx(8);
        tvDialogTitle.setLayoutParams(titleParams);
        dialogContainer.addView(tvDialogTitle);

        tvDialogMessage = new TextView(context);
        tvDialogMessage.setTextColor(0xFFFFFFFF);
        tvDialogMessage.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        tvDialogMessage.setTypeface(android.graphics.Typeface.MONOSPACE);
        tvDialogMessage.setLineSpacing(dpToPx(4), 1.0f);
        LinearLayout.LayoutParams msgParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        msgParams.bottomMargin = dpToPx(12);
        tvDialogMessage.setLayoutParams(msgParams);
        dialogContainer.addView(tvDialogMessage);

        btnDialogNext = new Button(context);
        btnDialogNext.setText("CONTINUE");
        btnDialogNext.setTextColor(0xFFFFFFFF);
        btnDialogNext.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        btnDialogNext.setTypeface(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.BOLD);
        btnDialogNext.setBackgroundColor(0xFF3B82F6);
        btnDialogNext.setPadding(dpToPx(16), dpToPx(10), dpToPx(16), dpToPx(10));
        btnDialogNext.setEnabled(false);
        btnDialogNext.setAlpha(0.5f);
        LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        btnParams.gravity = Gravity.END;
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
        tvSkip.setText("SKIP TUTORIAL ->");
        tvSkip.setTextColor(0xFFa0a0a0);
        tvSkip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tvSkip.setTypeface(android.graphics.Typeface.MONOSPACE);
        tvSkip.setPadding(dpToPx(8), dpToPx(8), dpToPx(8), dpToPx(8));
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
        currentStep = step;
        this.targetView = anchorView.findViewById(step.getTargetViewId());

        if (targetView == null) {
            targetView = anchorView.getRootView().findViewById(step.getTargetViewId());
        }

        setVisibility(VISIBLE);
        setAlpha(0f);
        animate().alpha(1f).setDuration(300).setInterpolator(new DecelerateInterpolator()).start();

        tvDialogTitle.setText(step.getTitle());
        tvDialogTitle.setVisibility(step.getTitle().isEmpty() ? GONE : VISIBLE);

        tvSkip.setVisibility(step.isAllowSkip() ? VISIBLE : GONE);

        fullMessage = step.getMessage();
        currentCharIndex = 0;
        tvDialogMessage.setText("");

        if (step.isRequiresAction()) {
            btnDialogNext.setVisibility(GONE);
            tvDialogMessage.append("\n\n[ Perform the highlighted action to continue ]");
        } else {
            btnDialogNext.setVisibility(VISIBLE);
            btnDialogNext.setEnabled(false);
            btnDialogNext.setAlpha(0.5f);
        }

        dialogContainer.setAlpha(1f);

        startPulseAnimation();

        getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
            @Override
            public void onGlobalLayout() {
                getViewTreeObserver().removeOnGlobalLayoutListener(this);
                computePositions();
                startTypewriterAnimation(step.getTypewriterDelayMs());
            }
        });

        requestLayout();
    }

    private void computePositions() {
        if (targetView == null) return;

        int[] targetLoc = new int[2];
        targetView.getLocationInWindow(targetLoc);

        int buffer = dpToPx(BUFFER_DP);
        int pad = dpToPx((int) currentStep.getSpotlightPaddingDp());

        float left = targetLoc[0] - pad;
        float top = targetLoc[1] - pad;
        float right = targetLoc[0] + targetView.getWidth() + pad;
        float bottom = targetLoc[1] + targetView.getHeight() + pad;

        spotlightRect.set(left, top, right, bottom);

        int screenW = getWidth();
        int screenH = getHeight();

        // Force measure dialog so dimensions are accurate before computing position
        int widthSpec = View.MeasureSpec.makeMeasureSpec(Math.max(0, screenW - 2 * buffer), View.MeasureSpec.AT_MOST);
        int heightSpec = View.MeasureSpec.makeMeasureSpec(Math.max(0, screenH - 2 * buffer), View.MeasureSpec.AT_MOST);
        dialogContainer.measure(widthSpec, heightSpec);

        int dialogWidth = dialogContainer.getMeasuredWidth();
        int dialogHeight = dialogContainer.getMeasuredHeight();
        if (dialogWidth == 0) {
            dialogWidth = dpToPx(MIN_DIALOG_WIDTH_DP);
            dialogHeight = dpToPx(120);
        }

        TutorialStepData.TextPosition pos = currentStep.getForcedPosition();
        if (pos == TutorialStepData.TextPosition.AUTO) {
            pos = computeBestPosition(left, top, right, bottom, dialogWidth, dialogHeight, screenW, screenH, buffer);
        }

        float dialogX, dialogY;
        float pointerTargetX, pointerTargetY;
        float pointerDialogX, pointerDialogY;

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

        spotlightCanvas.drawColor(DIM_COLOR);

        float cx = (spotlightRect.left + spotlightRect.right) / 2f;
        float cy = (spotlightRect.top + spotlightRect.bottom) / 2f;
        float halfW = (spotlightRect.width() / 2f) * pulseScale;
        float halfH = (spotlightRect.height() / 2f) * pulseScale;

        float corner = dpToPx(SPOTLIGHT_CORNER_RADIUS_DP);

        if (currentStep != null && currentStep.getShape() == TutorialStepData.SpotlightShape.CIRCLE) {
            float radius = Math.max(halfW, halfH);
            spotlightCanvas.drawCircle(cx, cy, radius, clearPaint);
        } else {
            RectF pulseRect = new RectF(cx - halfW, cy - halfH, cx + halfW, cy + halfH);
            spotlightCanvas.drawRoundRect(pulseRect, corner, corner, clearPaint);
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
        pulseAnimator.start();
    }

    private void startTypewriterAnimation(long delayMs) {
        if (typewriterRunnable != null) {
            typewriterHandler.removeCallbacks(typewriterRunnable);
        }

        final long delay = delayMs > 0 ? delayMs : TYPEWRITER_DELAY_MS;

        typewriterRunnable = new Runnable() {
            @Override
            public void run() {
                if (currentCharIndex < fullMessage.length()) {
                    currentCharIndex++;
                    tvDialogMessage.setText(fullMessage.substring(0, currentCharIndex));
                    typewriterHandler.postDelayed(this, delay);
                } else {
                    btnDialogNext.setEnabled(true);
                    btnDialogNext.animate().alpha(1f).setDuration(200).start();
                }
            }
        };

        typewriterHandler.postDelayed(typewriterRunnable, delay);
    }

    private void stopAnimations() {
        if (pulseAnimator != null) {
            pulseAnimator.cancel();
            pulseAnimator = null;
        }
        if (typewriterRunnable != null) {
            typewriterHandler.removeCallbacks(typewriterRunnable);
            typewriterRunnable = null;
        }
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
                        if (onComplete != null) {
                            onComplete.run();
                        }
                    }
                }).start();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (spotlightBitmap != null && !spotlightBitmap.isRecycled()) {
            canvas.drawBitmap(spotlightBitmap, 0, 0, null);
        }
        if (!pointerPath.isEmpty()) {
            canvas.drawPath(pointerPath, pointerPaint);
        }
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

    private int dpToPx(int dp) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, getResources().getDisplayMetrics());
    }

    public void setOnTutorialActionListener(OnTutorialActionListener listener) {
        this.actionListener = listener;
    }

    public interface OnTutorialActionListener {
        void onNextClicked();
        void onSkipClicked();
    }
}
