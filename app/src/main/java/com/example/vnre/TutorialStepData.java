package com.example.vnre;

import androidx.annotation.NonNull;

import java.util.Arrays;

/**
 * Immutable data class configuring a single tutorial step.
 * Used by TutorialOverlayView to determine spotlight target,
 * text content, and positioning behavior.
 */
public final class TutorialStepData {

    public enum SpotlightShape {
        CIRCLE, RECTANGLE, ROUNDED_RECT
    }

    public enum TextPosition {
        AUTO,       // Smart positioning based on screen space
        TOP,        // Force above target
        BOTTOM,     // Force below target
        LEFT,       // Force to left of target
        RIGHT,      // Force to right of target
        CENTER,     // Center of screen (no target)
        BOTTOM_LEFT // Bottom-left corner (no target)
    }

    private final int targetViewId;
    private final String title;
    private final String message;
    private final SpotlightShape shape;
    private final TextPosition forcedPosition;
    private final float spotlightPaddingDp;
    private final long typewriterDelayMs;
    private final boolean allowSkip;
    private final TutorialAction requiredAction;
    private final boolean requiresAction;
    private final boolean dimMode;
    /** When non-null and non-empty, spotlight cut-outs + touch passthrough use the union of these views (screen coords). */
    private final int[] spotlightUnionViewIds;

    private TutorialStepData(Builder builder) {
        this.targetViewId = builder.targetViewId;
        this.title = builder.title;
        this.message = builder.message;
        this.shape = builder.shape;
        this.forcedPosition = builder.forcedPosition;
        this.spotlightPaddingDp = builder.spotlightPaddingDp;
        this.typewriterDelayMs = builder.typewriterDelayMs;
        this.allowSkip = builder.allowSkip;
        this.requiredAction = builder.requiredAction;
        this.requiresAction = builder.requiredAction != TutorialAction.NONE;
        this.dimMode = builder.dimMode;
        this.spotlightUnionViewIds = builder.spotlightUnionViewIds != null
                ? Arrays.copyOf(builder.spotlightUnionViewIds, builder.spotlightUnionViewIds.length)
                : null;
    }

    public int getTargetViewId() {
        return targetViewId;
    }

    public String getTitle() {
        return title;
    }

    public String getMessage() {
        return message;
    }

    public SpotlightShape getShape() {
        return shape;
    }

    public TextPosition getForcedPosition() {
        return forcedPosition;
    }

    public float getSpotlightPaddingDp() {
        return spotlightPaddingDp;
    }

    public long getTypewriterDelayMs() {
        return typewriterDelayMs;
    }

    public boolean isAllowSkip() {
        return allowSkip;
    }

    public TutorialAction getRequiredAction() {
        return requiredAction;
    }

    public boolean isRequiresAction() {
        return requiresAction;
    }

    public boolean isDimMode() {
        return dimMode;
    }

    /**
     * Extra views combined into one guided region (multiple spotlight holes).
     * Null or empty means use only {@link #getTargetViewId()}.
     */
    public int[] getSpotlightUnionViewIds() {
        return spotlightUnionViewIds == null ? null : Arrays.copyOf(spotlightUnionViewIds, spotlightUnionViewIds.length);
    }

    public boolean hasSpotlightUnion() {
        return spotlightUnionViewIds != null && spotlightUnionViewIds.length > 0;
    }

    public static Builder builder(int targetViewId, @NonNull String message) {
        return new Builder(targetViewId, message);
    }

    public static Builder builderNoTarget(@NonNull String message) {
        return new Builder(0, message);
    }

    public static final class Builder {
        private final int targetViewId;
        private String title = "";
        private final String message;
        private SpotlightShape shape = SpotlightShape.ROUNDED_RECT;
        private TextPosition forcedPosition = TextPosition.AUTO;
        private float spotlightPaddingDp = 12f;
        private long typewriterDelayMs = 30L;
        private boolean allowSkip = true;
        private TutorialAction requiredAction = TutorialAction.NONE;
        private boolean dimMode = true;
        private int[] spotlightUnionViewIds;

        private Builder(int targetViewId, String message) {
            this.targetViewId = targetViewId;
            this.message = message;
        }

        public Builder title(String title) {
            this.title = title != null ? title : "";
            return this;
        }

        public Builder shape(SpotlightShape shape) {
            this.shape = shape != null ? shape : SpotlightShape.ROUNDED_RECT;
            return this;
        }

        public Builder position(TextPosition position) {
            this.forcedPosition = position != null ? position : TextPosition.AUTO;
            return this;
        }

        public Builder paddingDp(float dp) {
            this.spotlightPaddingDp = Math.max(0, dp);
            return this;
        }

        public Builder typewriterDelayMs(long delay) {
            this.typewriterDelayMs = Math.max(10L, delay);
            return this;
        }

        public Builder allowSkip(boolean allow) {
            this.allowSkip = allow;
            return this;
        }

        public Builder requiredAction(TutorialAction action) {
            this.requiredAction = action != null ? action : TutorialAction.NONE;
            return this;
        }

        public Builder dimMode(boolean dim) {
            this.dimMode = dim;
            return this;
        }

        /**
         * Combine multiple views into spotlight holes so players can interact with all of them
         * while the rest of the screen stays dimmed (e.g. word bank + reply area during drag steps).
         */
        public Builder spotlightUnion(int... viewIds) {
            if (viewIds == null || viewIds.length == 0) {
                this.spotlightUnionViewIds = null;
            } else {
                this.spotlightUnionViewIds = Arrays.copyOf(viewIds, viewIds.length);
            }
            return this;
        }

        public TutorialStepData build() {
            return new TutorialStepData(this);
        }
    }
}
