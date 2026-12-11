package jp.example.youtubeshield;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import java.io.ByteArrayInputStream;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

public class MainActivity extends Activity {
    private WebView webView;
    private TextView status;
    private TextView blockedHostsView;
    private TextView allowedHostsView;
    private int blockedCount = 0;
    private int allowedCount = 0;
    private final Set<String> blockedHosts = new LinkedHashSet<>();
    private final Set<String> allowedHosts = new LinkedHashSet<>();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private static final int MAX_RECORDED_HOSTS = 80;

    private static final String[] BLOCKED_HOSTS = {
        "doubleclick.net", "googlesyndication.com", "googleadservices.com",
        "googletagservices.com", "adservice.google.com", "pagead2.googlesyndication.com"
    };

    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.WHITE);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(18, 14, 18, 12);
        header.setBackgroundColor(Color.rgb(18, 61, 52));

        TextView title = new TextView(this);
        title.setText("YouTube Shield");
        title.setTextColor(Color.WHITE);
        title.setTextSize(20);
        title.setTypeface(null, Typeface.BOLD);

        status = new TextView(this);
        status.setText("広告フィルター：有効（既知ドメインのみ）");
        status.setTextColor(Color.rgb(210, 240, 228));
        status.setTextSize(12);
        status.setPadding(0, 5, 0, 0);
        header.addView(title);
        header.addView(status);
        root.addView(header);

        LinearLayout controls = new LinearLayout(this);
        controls.setPadding(6, 4, 6, 4);
        controls.setGravity(Gravity.CENTER_VERTICAL);

        Button back = new Button(this);
        back.setText("戻る");
        back.setTextSize(12);
        back.setOnClickListener(v -> {
            if (webView != null && webView.canGoBack()) webView.goBack();
        });

        Button home = new Button(this);
        home.setText("YouTubeを開く");
        home.setTextSize(12);
        home.setOnClickListener(v -> {
            if (webView != null) webView.loadUrl("https://www.youtube.com/");
        });

        Button reset = new Button(this);
        reset.setText("記録リセット");
        reset.setTextSize(12);
        reset.setOnClickListener(v -> resetLogs());

        controls.addView(back, new LinearLayout.LayoutParams(0, -2, 1));
        controls.addView(home, new LinearLayout.LayoutParams(0, -2, 1.7f));
        controls.addView(reset, new LinearLayout.LayoutParams(0, -2, 1.3f));
        root.addView(controls);

        TextView blockedTitle = makeLogTitle("遮断した通信先（ドメイン）");
        root.addView(blockedTitle);
        blockedHostsView = makeLogText();
        blockedHostsView.setText("まだ遮断した通信はありません。");
        ScrollView blockedScroll = new ScrollView(this);
        blockedScroll.addView(blockedHostsView);
        root.addView(blockedScroll, new LinearLayout.LayoutParams(-1, dp(64)));

        TextView allowedTitle = makeLogTitle("遮断せずに通過した通信先（ドメイン）");
        root.addView(allowedTitle);
        allowedHostsView = makeLogText();
        allowedHostsView.setText("通信を確認中です。");
        ScrollView allowedScroll = new ScrollView(this);
        allowedScroll.addView(allowedHostsView);
        root.addView(allowedScroll, new LinearLayout.LayoutParams(-1, dp(76)));

        webView = new WebView(this);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(true);
        settings.setLoadsImagesAutomatically(true);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);

        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true);
        webView.setWebChromeClient(new WebChromeClient());

        webView.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                String host = request.getUrl().getHost();
                if (host != null) {
                    String normalizedHost = host.toLowerCase(Locale.ROOT);
                    if (isBlocked(normalizedHost)) {
                        recordBlockedHost(normalizedHost);
                        return new WebResourceResponse(
                            "text/plain", "UTF-8", 204, "Blocked",
                            new HashMap<String, String>(),
                            new ByteArrayInputStream(new byte[0])
                        );
                    } else {
                        recordAllowedHost(normalizedHost);
                    }
                }
                return super.shouldInterceptRequest(view, request);
            }

            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String scheme = request.getUrl().getScheme();
                return !("https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme));
            }

            @Override public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                updateLogDisplay();
            }
        });

        root.addView(webView, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
        webView.loadUrl("https://www.youtube.com/");
    }

    private TextView makeLogTitle(String value) {
        TextView title = new TextView(this);
        title.setText(value);
        title.setTextColor(Color.rgb(35, 55, 50));
        title.setTextSize(13);
        title.setTypeface(null, Typeface.BOLD);
        title.setPadding(12, 4, 12, 2);
        return title;
    }

    private TextView makeLogText() {
        TextView text = new TextView(this);
        text.setTextColor(Color.DKGRAY);
        text.setTextSize(11);
        text.setPadding(12, 2, 12, 5);
        text.setLineSpacing(dp(2), 1.0f);
        return text;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private boolean isBlocked(String host) {
        for (String blocked : BLOCKED_HOSTS) {
            if (host.equals(blocked) || host.endsWith("." + blocked)) return true;
        }
        return false;
    }

    private void recordBlockedHost(String host) {
        synchronized (this) {
            blockedCount++;
            if (blockedHosts.size() < MAX_RECORDED_HOSTS) blockedHosts.add(host);
        }
        mainHandler.post(this::updateLogDisplay);
    }

    private void recordAllowedHost(String host) {
        synchronized (this) {
            allowedCount++;
            if (allowedHosts.size() < MAX_RECORDED_HOSTS) allowedHosts.add(host);
        }
        mainHandler.post(this::updateLogDisplay);
    }

    private void resetLogs() {
        synchronized (this) {
            blockedCount = 0;
            allowedCount = 0;
            blockedHosts.clear();
            allowedHosts.clear();
        }
        updateLogDisplay();
        Toast.makeText(this, "通信記録をリセットしました", Toast.LENGTH_SHORT).show();
    }

    private String formatHosts(Set<String> hosts, String emptyMessage) {
        StringBuilder log = new StringBuilder();
        for (String host : hosts) {
            if (log.length() > 0) log.append("\n");
            log.append("・").append(host);
        }
        if (log.length() == 0) log.append(emptyMessage);
        if (hosts.size() >= MAX_RECORDED_HOSTS) {
            log.append("\n（表示上限 ").append(MAX_RECORDED_HOSTS).append(" 件）");
        }
        return log.toString();
    }

    private void updateLogDisplay() {
        if (isFinishing() || status == null || blockedHostsView == null || allowedHostsView == null) return;
        synchronized (this) {
            status.setText("広告フィルター：有効  |  遮断：" + blockedCount + "  通過：" + allowedCount);
            blockedHostsView.setText(formatHosts(blockedHosts, "まだ遮断した通信はありません。"));
            allowedHostsView.setText(formatHosts(allowedHosts, "通過した通信はまだありません。"));
        }
    }

    @Override public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }

    @Override protected void onDestroy() {
        if (webView != null) {
            webView.stopLoading();
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }
}
