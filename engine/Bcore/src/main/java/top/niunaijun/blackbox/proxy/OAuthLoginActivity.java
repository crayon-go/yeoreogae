package top.niunaijun.blackbox.proxy;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.webkit.ProfileStore;
import androidx.webkit.WebViewCompat;
import androidx.webkit.WebViewFeature;

import java.util.Locale;

import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.utils.Slog;

/**
 * [여러개 수정] 공간 앱의 웹 로그인(OAuth) 창 (호스트 메인 프로세스).
 *
 * 카카오 SDK 같은 로그인은 Chrome 맞춤 탭으로 로그인 페이지를 열고, 끝나면
 * {@code kakao<앱키>://oauth?code=...} 같은 앱 전용 주소로 돌려보낸다. 그런데 그 주소를 받을 앱은
 * 공간 안에만 있어서 Chrome 이 아무 데도 보내지 못하고 '계속하기' 에서 멈췄다 (밖에 원본 앱이 있으면
 * 엉뚱하게 원본 앱으로 갔다).
 *
 * 그래서 돌아올 주소(redirect_uri)를 공간 안의 앱이 받는 로그인이면 맞춤 탭 대신 이 창에서 열고,
 * 앱 전용 주소로 이동하는 순간 그 주소를 공간 안으로 보낸 뒤 닫는다. 로그인 쿠키는 공간마다 따로 둔다
 * (WebView 프로필, 안 되는 기기는 열 때마다 비움).
 *
 * Google 로그인은 WebView 를 막으므로 대상이 아니다.
 */
public class OAuthLoginActivity extends Activity {
    private static final String TAG = "OAuthLogin";
    private static final String EXTRA_USER_ID = "yrg_oauth_user";
    private static final String EXTRA_REDIRECT_SCHEME = "yrg_oauth_scheme";

    private WebView mWebView;
    private int mUserId;
    private String mRedirectScheme;
    private boolean mDelivered;

    /**
     * 공간 앱이 여는 VIEW 인텐트가 '공간 안으로 돌아오는 웹 로그인' 이면 이 창으로 바꾼다 (공간 프로세스에서 호출).
     * @return 바꿨으면 true (인텐트가 이 창을 가리키게 고쳐짐)
     */
    public static boolean maybeRedirect(Intent intent, int userId) {
        try {
            if (intent == null || !Intent.ACTION_VIEW.equals(intent.getAction())) return false;
            Uri uri = intent.getData();
            if (uri == null || !isWeb(uri.getScheme()) || uri.isOpaque()) return false;
            String host = uri.getHost();
            if (host == null || host.endsWith("google.com")) return false;
            String redirect = uri.getQueryParameter("redirect_uri");
            if (redirect == null) return false;
            Uri r = Uri.parse(redirect);
            String scheme = r.getScheme();
            if (scheme == null || isWeb(scheme)) return false;
            if (resolveInSpace(r, userId) == null) return false;
            intent.setComponent(new ComponentName(BlackBoxCore.getHostPkg(), OAuthLoginActivity.class.getName()));
            intent.setPackage(null);
            intent.putExtra(EXTRA_USER_ID, userId);
            intent.putExtra(EXTRA_REDIRECT_SCHEME, scheme.toLowerCase(Locale.ROOT));
            Slog.d(TAG, "web login in space " + userId + ": " + host + " -> " + scheme);
            return true;
        } catch (Throwable t) {
            Slog.w(TAG, "check failed: " + t);
            return false;
        }
    }

    private static boolean isWeb(String scheme) {
        return "http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme);
    }

    private static ResolveInfo resolveInSpace(Uri uri, int userId) {
        Intent i = new Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE);
        return resolveInSpace(i, userId);
    }

    private static ResolveInfo resolveInSpace(Intent i, int userId) {
        ResolveInfo ri = BlackBoxCore.getBPackageManager().resolveActivity(i, 0, null, userId);
        return ri != null && ri.activityInfo != null ? ri : null;
    }

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Intent in = getIntent();
        Uri url = in.getData();
        mUserId = in.getIntExtra(EXTRA_USER_ID, -1);
        mRedirectScheme = in.getStringExtra(EXTRA_REDIRECT_SCHEME);
        if (url == null || mUserId < 0 || mRedirectScheme == null) {
            finish();
            return;
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.WHITE);
        root.setFitsSystemWindows(true);

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        ImageButton close = new ImageButton(this);
        close.setImageResource(android.R.drawable.ic_menu_close_clear_cancel);
        close.setBackgroundColor(Color.TRANSPARENT);
        close.setContentDescription(getString(android.R.string.cancel));
        close.setOnClickListener(v -> finish());
        bar.addView(close, new LinearLayout.LayoutParams(dp(48), dp(48)));
        TextView title = new TextView(this);
        title.setTextColor(0xFF222222);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        title.setSingleLine(true);
        title.setText(url.getHost());
        bar.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(bar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)));

        ProgressBar progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);
        root.addView(progress, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(3)));

        mWebView = new WebView(this);
        boolean ownProfile = useSpaceProfile(mWebView, mUserId);
        CookieManager cookies = ownProfile
                ? ProfileStore.getInstance().getProfile(profileName(mUserId)).getCookieManager()
                : CookieManager.getInstance();
        if (!ownProfile) {
            // 프로필을 못 쓰면 다른 공간의 로그인이 남지 않게 매번 비운다
            cookies.removeAllCookies(null);
        }
        cookies.setAcceptThirdPartyCookies(mWebView, true);
        WebSettings s = mWebView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setSupportMultipleWindows(false);
        s.setJavaScriptCanOpenWindowsAutomatically(false);
        mWebView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int p) {
                progress.setProgress(p);
                progress.setVisibility(p >= 100 ? View.INVISIBLE : View.VISIBLE);
            }
        });
        mWebView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return handle(request.getUrl());
            }

            @Override
            @SuppressWarnings("deprecation")
            public boolean shouldOverrideUrlLoading(WebView view, String u) {
                return handle(Uri.parse(u));
            }

            @Override
            public void onPageStarted(WebView view, String u, android.graphics.Bitmap icon) {
                // 지금 보고 있는 사이트 주소를 늘 보여 준다 (가짜 로그인 페이지를 알아볼 수 있게)
                String h = Uri.parse(u).getHost();
                if (h != null) title.setText(h);
            }
        });
        root.addView(mWebView, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
        if (Build.VERSION.SDK_INT >= 33) {
            // targetSdk 36 은 뒤로 가기가 onBackPressed 로 오지 않는다
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::goBackOrClose);
        }
        mWebView.loadUrl(url.toString());
    }

    private static String profileName(int userId) {
        return "yrg_space_" + userId;
    }

    /** 공간마다 다른 WebView 프로필(쿠키·저장소)을 쓴다. 지원 안 하면 false */
    private static boolean useSpaceProfile(WebView w, int userId) {
        try {
            if (!WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)) return false;
            ProfileStore.getInstance().getOrCreateProfile(profileName(userId));
            WebViewCompat.setProfile(w, profileName(userId));
            return true;
        } catch (Throwable t) {
            Slog.w(TAG, "profile failed: " + t);
            return false;
        }
    }

    /** @return true 면 WebView 가 이 주소를 직접 열지 않는다 */
    private boolean handle(Uri uri) {
        String scheme = uri.getScheme();
        if (scheme == null || isWeb(scheme) || "about".equals(scheme) || "data".equals(scheme)
                || "blob".equals(scheme) || "javascript".equals(scheme)) {
            return false;
        }
        Intent target;
        try {
            if ("intent".equalsIgnoreCase(scheme)) {
                target = Intent.parseUri(uri.toString(), Intent.URI_INTENT_SCHEME);
                target.setComponent(null);
                target.setSelector(null);
            } else {
                target = new Intent(Intent.ACTION_VIEW, uri);
            }
            target.addCategory(Intent.CATEGORY_BROWSABLE);
        } catch (Throwable t) {
            return true;
        }
        if (resolveInSpace(target, mUserId) != null) {
            target.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            BlackBoxCore.getBActivityManager().startActivity(target, mUserId);
            if (scheme.equalsIgnoreCase(mRedirectScheme)) {
                // 로그인 결과를 공간 앱에 넘겼으니 창을 닫는다
                mDelivered = true;
                Slog.d(TAG, "delivered login result to space " + mUserId);
                // 공간 앱이 결과(onNewIntent)를 먼저 받은 뒤에 다시 앞으로 나오게 조금 늦게 닫는다.
                // 먼저 닫히면 카카오 SDK 는 '브라우저에서 그냥 돌아옴' 으로 보고 취소 처리한다
                mWebView.setVisibility(View.INVISIBLE);
                mWebView.postDelayed(this::finish, 600);
            }
            return true;
        }
        // 공간에 받을 앱이 없으면: intent:// 의 대체 웹 주소가 있으면 그것을 연다. 공간 밖 앱으로는 보내지 않는다
        String fallback = target.getStringExtra("browser_fallback_url");
        if (fallback != null && isWeb(Uri.parse(fallback).getScheme())) {
            mWebView.loadUrl(fallback);
        }
        return true;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private void goBackOrClose() {
        if (mWebView != null && mWebView.canGoBack()) mWebView.goBack();
        else finish();
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        goBackOrClose();
    }

    @Override
    protected void onDestroy() {
        if (mWebView != null) {
            if (!mDelivered) Slog.d(TAG, "closed without result (space " + mUserId + ")");
            mWebView.stopLoading();
            mWebView.destroy();
            mWebView = null;
        }
        super.onDestroy();
    }
}
