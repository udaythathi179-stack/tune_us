package com.luckyapp.mobile;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import com.getcapacitor.BridgeActivity;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

public class MainActivity extends BridgeActivity {
    private static MainActivity instance;

    public static MainActivity getInstance() {
        return instance;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        registerPlugin(BackgroundAudioPlugin.class);
        super.onCreate(savedInstanceState);
        instance = this;

        setupWebViewForBackgroundAudio();
    }

    @Override
    protected void onResume() {
        super.onResume();
        instance = this;
    }

    private void setupWebViewForBackgroundAudio() {
        if (getBridge() != null && getBridge().getWebView() != null) {
            WebView webView = getBridge().getWebView();
            WebSettings settings = webView.getSettings();
            settings.setMediaPlaybackRequiresUserGesture(false);
            settings.setDomStorageEnabled(true);
            settings.setDatabaseEnabled(true);

            webView.addJavascriptInterface(new NativeAudioBridge(), "NativeAudioBridge");
        }
    }

    public static void dispatchMediaAction(String action) {
        if (instance != null && instance.getBridge() != null && instance.getBridge().getWebView() != null) {
            instance.runOnUiThread(() -> {
                String js = "if (window.handleRemoteMediaAction) { window.handleRemoteMediaAction('" + action + "'); }";
                instance.getBridge().getWebView().evaluateJavascript(js, null);
            });
        }
    }

    public class NativeAudioBridge {
        @JavascriptInterface
        public void startForegroundService(String title, String artist, boolean isPlaying) {
            startServiceInternal(title, artist, isPlaying);
        }

        @JavascriptInterface
        public void stopForegroundService() {
            stopServiceInternal();
        }
    }

    public static void startServiceInternal(String title, String artist, boolean isPlaying) {
        if (instance == null) return;
        try {
            Intent intent = new Intent(instance, BackgroundAudioService.class);
            intent.setAction(BackgroundAudioService.ACTION_UPDATE);
            intent.putExtra("title", title);
            intent.putExtra("artist", artist);
            intent.putExtra("isPlaying", isPlaying);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                instance.startForegroundService(intent);
            } else {
                instance.startService(intent);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void stopServiceInternal() {
        if (instance == null) return;
        try {
            Intent intent = new Intent(instance, BackgroundAudioService.class);
            intent.setAction(BackgroundAudioService.ACTION_STOP);
            instance.startService(intent);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @CapacitorPlugin(name = "BackgroundAudio")
    public static class BackgroundAudioPlugin extends Plugin {
        @PluginMethod
        public void start(PluginCall call) {
            String title = call.getString("title", "Lucky App");
            String artist = call.getString("artist", "Playing");
            Boolean isPlaying = call.getBoolean("isPlaying", true);
            startServiceInternal(title, artist, isPlaying != null ? isPlaying : true);
            call.resolve();
        }

        @PluginMethod
        public void stop(PluginCall call) {
            stopServiceInternal();
            call.resolve();
        }
    }
}
