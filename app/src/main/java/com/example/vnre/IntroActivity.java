package com.example.vnre;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import java.util.ArrayList;
import java.util.List;

public class IntroActivity extends AppCompatActivity {

    // StoryFrame data structure
    private static class StoryFrame {
        int imageResId;
        String text;

        StoryFrame(int imageResId, String text) {
            this.imageResId = imageResId;
            this.text = text;
        }
    }

    private List<StoryFrame> storyFrames;
    private int currentFrameIndex;
    private ImageView ivStoryScene;
    private TextView tvStoryText;
    private Handler typewriterHandler;
    private Runnable typewriterRunnable;
    private Handler autoAdvanceHandler;
    private Runnable autoAdvanceRunnable;
    private boolean isTyping;
    private String currentText;
    private int charIndex;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_intro);

        // Initialize views
        ivStoryScene = findViewById(R.id.ivStoryScene);
        tvStoryText = findViewById(R.id.tvStoryText);

        // Initialize handlers
        typewriterHandler = new Handler();
        autoAdvanceHandler = new Handler();

        // Create story frames
        createStoryFrames();

        // Set up tap to advance on the root layout (anywhere on screen)
        findViewById(R.id.rootLayout).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                handleTap();
            }
        });

        // Enable immersive mode
        hideSystemBars();

        // Start first frame
        currentFrameIndex = 0;
        loadFrame(currentFrameIndex);
    }

    private void createStoryFrames() {
        storyFrames = new ArrayList<>();

        // Frame 1
        storyFrames.add(new StoryFrame(
                android.R.drawable.ic_menu_camera,
                "You just got a new job at a corporate office..."
        ));

        // Frame 2
        storyFrames.add(new StoryFrame(
                android.R.drawable.ic_menu_gallery,
                "The pay is terrible, but you have no other options..."
        ));

        // Frame 3
        storyFrames.add(new StoryFrame(
                android.R.drawable.ic_menu_slideshow,
                "Don't mess up. One mistake and you're out on the street."
        ));

        // Frame 4
        storyFrames.add(new StoryFrame(
                android.R.drawable.ic_menu_manage,
                "Let's see how long you can survive in this rat race..."
        ));
    }

    private void loadFrame(int index) {
        if (index >= storyFrames.size()) {
            // No more frames, go to work phase (Day 1 starts with work)
            finish();
            Intent intent = new Intent(IntroActivity.this, WorkPhaseActivity.class);
            startActivity(intent);
            return;
        }

        StoryFrame frame = storyFrames.get(index);
        ivStoryScene.setImageResource(frame.imageResId);
        
        // Add professional glitch effect on frame change
        GlitchEffect.applyGlitch(ivStoryScene);

        currentText = frame.text;
        charIndex = 0;
        isTyping = true;
        tvStoryText.setText("");

        startTypewriter();
    }

    private void startTypewriter() {
        typewriterRunnable = new Runnable() {
            @Override
            public void run() {
                if (charIndex < currentText.length()) {
                    tvStoryText.setText(currentText.substring(0, charIndex + 1));
                    charIndex++;
                    typewriterHandler.postDelayed(this, 40); // 40ms delay per character
                } else {
                    isTyping = false;
                    // Start auto-advance timer after typing is complete
                    startAutoAdvance();
                }
            }
        };
        typewriterHandler.post(typewriterRunnable);
    }

    private void startAutoAdvance() {
        // Cancel any existing auto-advance
        if (autoAdvanceHandler != null && autoAdvanceRunnable != null) {
            autoAdvanceHandler.removeCallbacks(autoAdvanceRunnable);
        }

        // Auto-advance after 3 seconds
        autoAdvanceRunnable = new Runnable() {
            @Override
            public void run() {
                currentFrameIndex++;
                loadFrame(currentFrameIndex);
            }
        };
        autoAdvanceHandler.postDelayed(autoAdvanceRunnable, 3000); // 3 seconds
    }

    private void handleTap() {
        // Cancel auto-advance timer on tap
        if (autoAdvanceHandler != null && autoAdvanceRunnable != null) {
            autoAdvanceHandler.removeCallbacks(autoAdvanceRunnable);
        }

        if (isTyping) {
            // Instantly show full text
            typewriterHandler.removeCallbacks(typewriterRunnable);
            tvStoryText.setText(currentText);
            isTyping = false;
            // Start auto-advance after instant reveal
            startAutoAdvance();
        } else {
            // Advance to next frame
            currentFrameIndex++;
            loadFrame(currentFrameIndex);
        }
    }

    private void hideSystemBars() {
        View decorView = getWindow().getDecorView();
        int uiOptions = View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY;
        decorView.setSystemUiVisibility(uiOptions);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            hideSystemBars();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Clean up handlers when paused to prevent leaks
        if (typewriterHandler != null) {
            typewriterHandler.removeCallbacksAndMessages(null);
        }
        if (autoAdvanceHandler != null) {
            autoAdvanceHandler.removeCallbacksAndMessages(null);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Final cleanup (redundant but safe)
        if (typewriterHandler != null) {
            typewriterHandler.removeCallbacksAndMessages(null);
        }
        if (autoAdvanceHandler != null) {
            autoAdvanceHandler.removeCallbacksAndMessages(null);
        }
    }
}
