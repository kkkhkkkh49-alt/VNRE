package com.example.vnre;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

/**
 * Custom View to simulate a CRT monitor effect.
 * Features: Scanlines, Vignette, and a subtle flicker.
 */
public class CRTOverlayView extends View {

    private final Paint scanlinePaint = new Paint();
    private final Paint vignettePaint = new Paint();
    private final Paint flickerPaint = new Paint();
    
    private float flickerAlpha = 0.05f;
    private boolean flickerUp = true;
    private RadialGradient vignetteGradient;

    public CRTOverlayView(Context context) {
        super(context);
        init();
    }

    public CRTOverlayView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        setLayerType(View.LAYER_TYPE_HARDWARE, null);
        
        // Scanline setup - horizontal lines
        scanlinePaint.setStyle(Paint.Style.FILL);
        
        // Flicker setup
        flickerPaint.setColor(Color.WHITE);
        flickerPaint.setStyle(Paint.Style.FILL);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        
        int width = getWidth();
        int height = getHeight();
        
        if (width == 0 || height == 0) return;

        // 1. Draw Scanlines
        float lineSpacing = 6f;
        for (float y = 0; y < height; y += lineSpacing) {
            scanlinePaint.setColor(Color.argb(40, 0, 0, 0)); // Subtle dark lines
            canvas.drawRect(0, y, width, y + 2, scanlinePaint);
        }

        // 2. Draw Vignette (Dark corners)
        if (vignetteGradient == null) {
            vignetteGradient = new RadialGradient(
                width / 2f, height / 2f,
                Math.max(width, height) * 0.8f,
                new int[]{Color.TRANSPARENT, Color.BLACK},
                new float[]{0.6f, 1.0f},
                Shader.TileMode.CLAMP
            );
            vignettePaint.setShader(vignetteGradient);
        }
        canvas.drawRect(0, 0, width, height, vignettePaint);

        // 3. Subtle Flicker
        updateFlicker();
        flickerPaint.setAlpha((int) (flickerAlpha * 255));
        canvas.drawRect(0, 0, width, height, flickerPaint);

        invalidate(); // Constant redraw for flicker
    }

    private void updateFlicker() {
        if (flickerUp) {
            flickerAlpha += 0.002f;
            if (flickerAlpha >= 0.08f) flickerUp = false;
        } else {
            flickerAlpha -= 0.002f;
            if (flickerAlpha <= 0.03f) flickerUp = true;
        }
    }
}
