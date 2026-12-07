package jp.example.youtubeshield;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import java.io.ByteArrayInputStream;
import java.util.HashMap;
import java.util.Locale;

public class MainActivity extends Activity {
    private WebView webView;
    private TextView status;
    private int blockedCount = 0;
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
        title.setText("YouTube Shield"); title.setTextColor(Color.WHITE);
        title.setTextSize(20); title.setTypeface(null, Typeface.BOLD);
        status = new TextView(this);
        status.setText("広告フィルター：有効（既知ドメインのみ）");
        status.setTextColor(Color.rgb(210, 240, 228)); status.setTextSize(12);
        status.setPadding(0, 5, 0, 0);
        header.addView(title); header.addView(status); root.addView(header);

        LinearLayout controls = new LinearLayout(this);
        controls.setPadding(8, 6, 8, 6); controls.setGravity(Gravity.CENTER_VERTICAL);
        Button back = new Button(this); back.setText("戻る");
        back.setOnClickListener(v -> { if (webView != null && webView.canGoBack()) webView.goBack(); });
        Button home = new Button(this); home.setText("YouTubeを開く");
        home.setOnClickListener(v -> { if (webView != null) webView.loadUrl("https://www.youtube.com/"); });
        controls.addView(back, new LinearLayout.LayoutParams(0, -2, 1));
        controls.addView(home, new LinearLayout.LayoutParams(0, -2, 2)); root.addView(controls);

        webView = new WebView(this);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true); settings.setDomStorageEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(true);
        settings.setLoadsImagesAutomatically(true);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true);
        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                String host = request.getUrl().getHost();
                if (host != null && isBlocked(host.toLowerCase(Locale.ROOT))) {
                    synchronized (MainActivity.this) { blockedCount++; }
                    return new WebResourceResponse("text/plain", "UTF-8", 204, "Blocked", new HashMap<String, String>(), new ByteArrayInputStream(new byte[0]));
                }
                return super.shouldInterceptRequest(view, request);
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String scheme = request.getUrl().getScheme();
                return !("https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme));
            }
            @Override public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                status.setText("広告フィルター：有効  |  遮断リクエスト数：" + blockedCount);
            }
        });
        root.addView(webView, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root); webView.loadUrl("https://www.youtube.com/");
    }
    private boolean isBlocked(String host) {
        for (String blocked : BLOCKED_HOSTS) if (host.equals(blocked) || host.endsWith("." + blocked)) return true;
        return false;
    }
    @Override public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack(); else super.onBackPressed();
    }
    @Override protected void onDestroy() {
        if (webView != null) { webView.stopLoading(); webView.destroy(); webView = null; }
        super.onDestroy();
    }
}
