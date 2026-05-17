package com.example.vnre;

import android.app.Activity;
import android.app.AlertDialog;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Orchestrates a sequence of tutorial steps using TutorialOverlayView.
 * Manages step progression, overlay lifecycle, and callbacks.
 */
public class TutorialOverlayManager {

    public interface OnTutorialCompleteListener {
        void onTutorialComplete();
    }

    public interface OnTutorialStepListener {
        void onStepShown(int stepIndex, @NonNull TutorialStepData step);
        void onStepAdvanced(int stepIndex);
    }

    private final Activity activity;
    private final List<TutorialStepData> steps = new ArrayList<>();
    private TutorialOverlayView overlayView;
    private int currentStepIndex = 0;
    private boolean isShowing = false;

    @Nullable
    private OnTutorialCompleteListener completeListener;
    @Nullable
    private OnTutorialStepListener stepListener;

    public TutorialOverlayManager(@NonNull Activity activity) {
        this.activity = activity;
    }

    public TutorialOverlayManager addStep(@NonNull TutorialStepData step) {
        steps.add(step);
        return this;
    }

    public TutorialOverlayManager setOnTutorialCompleteListener(@Nullable OnTutorialCompleteListener listener) {
        this.completeListener = listener;
        return this;
    }

    public TutorialOverlayManager setOnTutorialStepListener(@Nullable OnTutorialStepListener listener) {
        this.stepListener = listener;
        return this;
    }

    /**
     * Notify the manager that the player performed an in-game action.
     * If the current spotlight step requires this action, it advances automatically.
     */
    public void onActionPerformed(@NonNull TutorialAction action) {
        if (!isShowing || currentStepIndex >= steps.size()) return;
        TutorialStepData current = steps.get(currentStepIndex);
        if (current.isRequiresAction() && current.getRequiredAction() == action) {
            advanceStep();
        }
    }

    /**
     * Programmatically advance to the next step (e.g. from external validation).
     */
    public void advance() {
        if (isShowing) {
            advanceStep();
        }
    }

    @Nullable
    public TutorialStepData getCurrentStep() {
        if (!isShowing || currentStepIndex >= steps.size()) return null;
        return steps.get(currentStepIndex);
    }

    @Nullable
    public TutorialOverlayView getOverlayView() {
        return overlayView;
    }

    /**
     * Begin showing the tutorial sequence from the first step.
     */
    public void start() {
        if (steps.isEmpty()) {
            notifyComplete();
            return;
        }
        currentStepIndex = 0;
        isShowing = true;
        showCurrentStep();
    }

    /**
     * Resume from a specific step index.
     */
    public void startFrom(int stepIndex) {
        if (stepIndex < 0 || stepIndex >= steps.size()) {
            notifyComplete();
            return;
        }
        currentStepIndex = stepIndex;
        isShowing = true;
        showCurrentStep();
    }

    private void showCurrentStep() {
        if (!isShowing || currentStepIndex >= steps.size()) {
            notifyComplete();
            return;
        }

        TutorialStepData step = steps.get(currentStepIndex);

        if (overlayView == null) {
            overlayView = new TutorialOverlayView(activity);
            overlayView.setOnTutorialActionListener(new TutorialOverlayView.OnTutorialActionListener() {
                @Override
                public void onNextClicked() {
                    advanceStep();
                }

                @Override
                public void onSkipClicked() {
                    showSkipConfirmationDialog();
                }
            });
        }

        if (overlayView.getParent() == null) {
            ViewGroup root = activity.findViewById(android.R.id.content);
            if (root instanceof FrameLayout) {
                root.addView(overlayView, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT));
            } else if (root != null) {
                FrameLayout wrapper = new FrameLayout(activity);
                wrapper.setLayoutParams(new ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                root.addView(wrapper);
                wrapper.addView(overlayView, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            }
        }

        View anchor = activity.findViewById(android.R.id.content);
        overlayView.setStepNumbers(currentStepIndex + 1, steps.size());
        overlayView.showStep(step, anchor, currentStepIndex + 1, steps.size());

        if (stepListener != null) {
            stepListener.onStepShown(currentStepIndex, step);
        }
    }

    private void advanceStep() {
        if (!isShowing) return;

        if (stepListener != null) {
            stepListener.onStepAdvanced(currentStepIndex);
        }

        currentStepIndex++;
        if (currentStepIndex >= steps.size()) {
            dismiss(false);
        } else {
            showCurrentStep();
        }
    }

    /**
     * Dismiss the tutorial. If skipped, the complete listener is still invoked.
     */
    public void dismiss(boolean skipped) {
        isShowing = false;
        if (overlayView != null) {
            overlayView.dismiss(() -> {
                if (overlayView != null && overlayView.getParent() != null) {
                    ((ViewGroup) overlayView.getParent()).removeView(overlayView);
                }
                if (!skipped) {
                    notifyComplete();
                }
            });
        } else {
            if (!skipped) {
                notifyComplete();
            }
        }
    }

    private void showSkipConfirmationDialog() {
        // Create checkbox for "Never show tutorial again"
        CheckBox checkBox = new CheckBox(activity);
        checkBox.setText("Never show tutorial again");
        checkBox.setTextColor(0xFFFFFFFF);

        LinearLayout layout = new LinearLayout(activity);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 20, 50, 0);
        layout.addView(checkBox);

        new AlertDialog.Builder(activity)
            .setTitle("Skip Tutorial?")
            .setMessage("Are you sure you want to skip the tutorial?")
            .setView(layout)
            .setCancelable(false)
            .setPositiveButton("Yes", (dialog, which) -> {
                if (checkBox.isChecked()) {
                    SettingsManager.getInstance(activity).setNeverShowTutorialAgain(true);
                }
                if (activity instanceof WorkPhaseActivity) {
                    ((WorkPhaseActivity) activity).skipTutorialCompletely();
                } else if (activity instanceof EmailCompositionActivity) {
                    ((EmailCompositionActivity) activity).skipEmailCompositionTutorial();
                } else {
                    dismiss(true);
                    Toast.makeText(activity, "Tutorial Skipped", Toast.LENGTH_SHORT).show();
                }
            })
            .setNegativeButton("No", (dialog, which) -> {
                // Do nothing, close dialog
            })
            .show();
    }

    private void notifyComplete() {
        isShowing = false;
        if (completeListener != null) {
            completeListener.onTutorialComplete();
        }
    }

    public boolean isShowing() {
        return isShowing;
    }

    public int getCurrentStepIndex() {
        return currentStepIndex;
    }

    public int getTotalSteps() {
        return steps.size();
    }

    /**
     * Retrieve all steps (for serialization if needed)
     */
    public List<TutorialStepData> getSteps() {
        return new ArrayList<>(steps);
    }

    /**
     * Clean up resources. Call from Activity.onDestroy().
     */
    public void destroy() {
        isShowing = false;
        if (overlayView != null && overlayView.getParent() != null) {
            ((ViewGroup) overlayView.getParent()).removeView(overlayView);
        }
        overlayView = null;
    }
}