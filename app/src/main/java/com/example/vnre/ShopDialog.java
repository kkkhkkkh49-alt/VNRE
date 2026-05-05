package com.example.vnre;

import android.app.Dialog;
import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

/**
 * ShopDialog - Custom dialog for the in-game store
 * 
 * This dialog allows players to purchase consumables and permanent upgrades
 * using their earned money. Follows Object-Oriented Principles:
 * - Encapsulation: All purchase logic is contained within this class
 * - Single Responsibility: Only handles shop UI and purchase transactions
 * - Dependency Injection: Requires Context and GameManager reference
 * 
 * @author VNRE Game Development Team
 * @version 1.0
 */
public class ShopDialog extends Dialog {

    // UI Components
    private TextView tvPlayerMoney;
    private Button btnBuyCoffee;
    private Button btnBuyPC;
    private Button btnCloseShop;

    // Game State
    private GameManager gameManager;

    // Audio System (for purchase sound effects)
    private SoundPool soundPool;
    private int purchaseSoundId;
    private static final int MAX_STREAMS = 5;

    // Item Costs
    private static final int COFFEE_COST = 20;
    private static final int PC_COST = 150;

    /**
     * Constructor for ShopDialog
     * 
     * @param context The context (usually the calling Activity)
     */
    public ShopDialog(Context context) {
        super(context);
        gameManager = GameManager.getInstance();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.dialog_shop);

        // Initialize UI components
        initializeViews();

        // Initialize audio system
        initializeAudio();

        // Set up button listeners
        setupButtonListeners();

        // Update money display
        updateMoneyDisplay();

        // Update button states (disable PC button if already purchased)
        updateButtonStates();
    }

    /**
     * Initialize all UI view references
     */
    private void initializeViews() {
        tvPlayerMoney = findViewById(R.id.tvPlayerMoney);
        btnBuyCoffee = findViewById(R.id.btnBuyCoffee);
        btnBuyPC = findViewById(R.id.btnBuyPC);
        btnCloseShop = findViewById(R.id.btnCloseShop);
    }

    /**
     * Initialize SoundPool for purchase sound effects
     * SoundPool is preferred for short, repetitive sounds
     */
    private void initializeAudio() {
        AudioAttributes audioAttributes = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();

        soundPool = new SoundPool.Builder()
                .setMaxStreams(MAX_STREAMS)
                .setAudioAttributes(audioAttributes)
                .build();

        // TODO: Add raw sound file here
        // purchaseSoundId = soundPool.load(getContext(), R.raw.cash_register, 1);
    }

    /**
     * Set up button listeners for purchases and closing
     */
    private void setupButtonListeners() {
        // Buy Coffee button
        btnBuyCoffee.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                attemptPurchase(COFFEE_COST, new Runnable() {
                    @Override
                    public void run() {
                        // Apply coffee buff
                        gameManager.setCoffeeBuff(true);
                        Toast.makeText(getContext(), "Premium Coffee purchased! +120% Energy tomorrow.", Toast.LENGTH_SHORT).show();
                        updateMoneyDisplay();
                    }
                });
            }
        });

        // Buy Gaming PC button
        btnBuyPC.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                attemptPurchase(PC_COST, new Runnable() {
                    @Override
                    public void run() {
                        // Apply permanent upgrade
                        gameManager.setGamingPC(true);
                        Toast.makeText(getContext(), "Gaming PC purchased! Sanity recovery doubled.", Toast.LENGTH_SHORT).show();
                        updateMoneyDisplay();
                        updateButtonStates(); // Disable button after purchase
                    }
                });
            }
        });

        // Close button
        btnCloseShop.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dismiss();
            }
        });
    }

    /**
     * Attempt to purchase an item
     * Encapsulates the purchase logic with validation and callback pattern
     * 
     * @param cost The cost of the item
     * @param onSuccess The callback to run if purchase succeeds
     */
    private void attemptPurchase(int cost, Runnable onSuccess) {
        // Check if player has enough money
        if (gameManager.getMoney() >= cost) {
            // Deduct cost
            gameManager.setMoney(gameManager.getMoney() - cost);

            // Play purchase sound
            playPurchaseSound();

            // Run success callback
            onSuccess.run();
        } else {
            // Show error message
            Toast.makeText(getContext(), "Not enough money!", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Play purchase sound effect
     * TODO: Add actual sound file to res/raw/
     */
    private void playPurchaseSound() {
        if (soundPool != null && purchaseSoundId != 0) {
            soundPool.play(purchaseSoundId, 1.0f, 1.0f, 0, 0, 1.0f);
        }
    }

    /**
     * Update the money display TextView
     */
    private void updateMoneyDisplay() {
        tvPlayerMoney.setText(String.format("Money: $%d", gameManager.getMoney()));
    }

    /**
     * Update button states based on current upgrades
     * Disables buttons for items that have already been purchased
     */
    private void updateButtonStates() {
        // Disable PC button if already purchased
        if (gameManager.hasGamingPC()) {
            btnBuyPC.setEnabled(false);
            btnBuyPC.setText("Owned");
        }
    }

    @Override
    public void dismiss() {
        // Clean up audio resources before dismissing
        if (soundPool != null) {
            soundPool.release();
            soundPool = null;
        }
        super.dismiss();
    }
}
