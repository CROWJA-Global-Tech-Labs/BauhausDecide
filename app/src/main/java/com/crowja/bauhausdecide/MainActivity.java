package com.crowja.bauhausdecide;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AlphaAnimation;
import android.view.animation.DecelerateInterpolator;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.crowja.bauhausdecide.databinding.ActivityMainBinding;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class MainActivity extends AppCompatActivity {

    private static final int MIN_OPTIONS = 2;
    private static final int MAX_OPTIONS = 12;
    private static final String BANNER_UNIT_ID = "ca-app-pub-3940256099942544/6300978111";

    private ActivityMainBinding binding;
    private final List<String> options = new ArrayList<>();
    private final List<View> optionRows = new ArrayList<>();
    private final int[] dotDrawables = new int[]{
            R.drawable.option_dot_red,
            R.drawable.option_dot_blue,
            R.drawable.option_dot_yellow,
            R.drawable.option_dot_black
    };

    private final Random random = new Random();
    private boolean spinning = false;
    private Typeface futura;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        try {
            futura = Typeface.createFromAsset(getAssets(), "fonts/Oswald-Bold.ttf");
        } catch (Exception e) {
            futura = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD);
        }
        applyFont(binding.titleTop);
        applyFont(binding.titleBottom);
        applyFont(binding.resultText);
        applyFont(binding.spinButton);
        applyFont(binding.addOption);

        AdManager.init(this);
        AdManager.loadInterstitial(this);
        setupBanner();

        options.addAll(OptionsStore.load(this));
        rebuildOptionsUi();
        refreshWheel();

        binding.spinButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { spin(); }
        });
        binding.wheel.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { spin(); }
        });
        binding.addOption.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (options.size() >= MAX_OPTIONS) {
                    Toast.makeText(MainActivity.this, R.string.toast_max_options, Toast.LENGTH_SHORT).show();
                    return;
                }
                options.add("");
                rebuildOptionsUi();
                refreshWheel();
                persist();
            }
        });
    }

    private void applyFont(TextView tv) {
        if (futura != null) tv.setTypeface(futura);
    }

    private void setupBanner() {
        AdView banner = new AdView(this);
        banner.setAdSize(AdSize.BANNER);
        banner.setAdUnitId(BANNER_UNIT_ID);
        binding.adContainer.removeAllViews();
        binding.adContainer.addView(banner);
        banner.loadAd(new AdRequest.Builder().build());
    }

    private void rebuildOptionsUi() {
        binding.optionsList.removeAllViews();
        optionRows.clear();
        LayoutInflater inf = LayoutInflater.from(this);
        for (int i = 0; i < options.size(); i++) {
            final int index = i;
            View row = inf.inflate(R.layout.item_option, binding.optionsList, false);
            ImageView dot = row.findViewById(R.id.optionDot);
            dot.setImageResource(dotDrawables[i % dotDrawables.length]);
            EditText edit = row.findViewById(R.id.optionEdit);
            if (futura != null) edit.setTypeface(futura);
            edit.setText(options.get(i));
            edit.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
                @Override public void afterTextChanged(Editable s) {
                    if (index < options.size()) {
                        options.set(index, s.toString());
                        refreshWheel();
                        persist();
                    }
                }
            });
            ImageButton del = row.findViewById(R.id.optionDelete);
            del.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (options.size() <= MIN_OPTIONS) {
                        Toast.makeText(MainActivity.this, R.string.toast_min_options, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (index < options.size()) options.remove(index);
                    rebuildOptionsUi();
                    refreshWheel();
                    persist();
                }
            });
            binding.optionsList.addView(row);
            optionRows.add(row);
        }
    }

    private void refreshWheel() {
        List<String> view = new ArrayList<>();
        for (String s : options) {
            if (s == null) s = "";
            view.add(s.trim().isEmpty() ? "—" : s);
        }
        binding.wheel.setOptions(view);
    }

    private void persist() {
        OptionsStore.save(this, options);
    }

    private void spin() {
        if (spinning) return;
        if (options.size() < MIN_OPTIONS) {
            Toast.makeText(this, R.string.toast_min_options, Toast.LENGTH_SHORT).show();
            return;
        }

        int n = options.size();
        float sweep = 360f / n;
        int chosen = random.nextInt(n);
        // We want chosen segment under the pointer at top.
        // Starting rotation (current) may be any value R0. Target R such that getSegmentIndexAtTop(R) == chosen.
        // From the view: idx = ((-R) mod 360) / sweep. So pick R = -(chosen * sweep + small jitter within segment) mod 360
        float jitter = (random.nextFloat() * 0.8f + 0.1f) * sweep; // keep away from edges
        float desiredAngle = -(chosen * sweep + jitter);
        // Normalize to (-360,0]
        while (desiredAngle > 0) desiredAngle -= 360f;
        while (desiredAngle <= -360f) desiredAngle += 360f;

        float currentRot = binding.wheel.getRotation();
        int fullSpins = 3 + random.nextInt(3); // 3..5 full rotations
        float targetRot = currentRot + fullSpins * 360f;
        // Adjust final target to hit desiredAngle modulo 360
        float currentMod = ((targetRot % 360f) + 360f) % 360f;
        float desiredMod = ((desiredAngle % 360f) + 360f) % 360f;
        float delta = desiredMod - currentMod;
        if (delta < 0) delta += 360f;
        targetRot += delta;

        spinning = true;
        binding.spinButton.setEnabled(false);
        ObjectAnimator anim = ObjectAnimator.ofFloat(binding.wheel, "rotation", currentRot, targetRot);
        anim.setDuration(2500);
        anim.setInterpolator(new DecelerateInterpolator(1.6f));
        anim.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) {
                spinning = false;
                binding.spinButton.setEnabled(true);
                int idx = binding.wheel.getSegmentIndexAtTop(binding.wheel.getRotation());
                if (idx >= 0 && idx < options.size()) {
                    String result = options.get(idx);
                    if (result == null || result.trim().isEmpty()) result = "—";
                    showResult(result.toUpperCase());
                }
                AdManager.noteDecision();
                AdManager.maybeShowInterstitial(MainActivity.this);
            }
        });
        anim.start();
    }

    private void showResult(String text) {
        binding.resultText.setText(text);
        AlphaAnimation a = new AlphaAnimation(0f, 1f);
        a.setDuration(300);
        binding.resultText.startAnimation(a);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        persist();
    }
}
