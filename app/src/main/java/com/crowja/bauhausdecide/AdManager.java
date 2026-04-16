package com.crowja.bauhausdecide;

import android.app.Activity;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.FullScreenContentCallback;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.initialization.InitializationStatus;
import com.google.android.gms.ads.initialization.OnInitializationCompleteListener;
import com.google.android.gms.ads.interstitial.InterstitialAd;
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback;

public class AdManager {

    private static final String TAG = "AdManager";
    public static final String INTERSTITIAL_UNIT_ID = "ca-app-pub-3940256099942544/1033173712";

    private static final long MIN_INTERVAL_MS = 60_000L;
    private static final int SESSION_GATE_DECISIONS = 3;

    private static InterstitialAd interstitialAd;
    private static long lastShownAt = 0L;
    private static int decisionsThisSession = 0;
    private static boolean initialized = false;

    public static void init(Context ctx) {
        if (initialized) return;
        initialized = true;
        MobileAds.initialize(ctx, new OnInitializationCompleteListener() {
            @Override
            public void onInitializationComplete(InitializationStatus initializationStatus) {
                Log.d(TAG, "MobileAds initialized");
            }
        });
    }

    public static void loadInterstitial(final Context ctx) {
        if (interstitialAd != null) return;
        InterstitialAd.load(ctx, INTERSTITIAL_UNIT_ID, new AdRequest.Builder().build(),
                new InterstitialAdLoadCallback() {
                    @Override
                    public void onAdLoaded(InterstitialAd ad) {
                        interstitialAd = ad;
                        ad.setFullScreenContentCallback(new FullScreenContentCallback() {
                            @Override
                            public void onAdDismissedFullScreenContent() {
                                interstitialAd = null;
                                lastShownAt = System.currentTimeMillis();
                                loadInterstitial(ctx);
                            }

                            @Override
                            public void onAdFailedToShowFullScreenContent(AdError error) {
                                interstitialAd = null;
                            }
                        });
                    }

                    @Override
                    public void onAdFailedToLoad(LoadAdError loadAdError) {
                        interstitialAd = null;
                        Log.w(TAG, "interstitial load failed: " + loadAdError.getMessage());
                    }
                });
    }

    public static void noteDecision() {
        decisionsThisSession++;
    }

    public static boolean canShowInterstitial() {
        if (decisionsThisSession < SESSION_GATE_DECISIONS) return false;
        long now = System.currentTimeMillis();
        if (lastShownAt != 0L && (now - lastShownAt) < MIN_INTERVAL_MS) return false;
        return interstitialAd != null;
    }

    public static void maybeShowInterstitial(final Activity activity) {
        if (!canShowInterstitial()) return;
        new Handler(Looper.getMainLooper()).post(new Runnable() {
            @Override
            public void run() {
                if (interstitialAd != null) {
                    interstitialAd.show(activity);
                }
            }
        });
    }
}
