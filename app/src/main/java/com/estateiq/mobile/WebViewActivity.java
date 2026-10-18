package com.estateiq.mobile;

import android.annotation.SuppressLint;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.View;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.estateiq.mobile.databinding.ActivityWebviewBinding;

public class WebViewActivity extends AppCompatActivity {

    public static final String EXTRA_URL = "extra_url";
    public static final String EXTRA_TITLE = "extra_title";

    private ActivityWebviewBinding binding;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        overridePendingTransition(R.anim.fade_in, R.anim.fade_in);
        binding = ActivityWebviewBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        String url = getIntent().getStringExtra(EXTRA_URL);
        String title = getIntent().getStringExtra(EXTRA_TITLE);

        if (title != null && !title.isEmpty()) {
            binding.toolbarWebView.setTitle(title);
        }

        binding.toolbarWebView.setNavigationOnClickListener(v -> onBackPressed());

        WebSettings settings = binding.webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setBuiltInZoomControls(true);
        settings.setDisplayZoomControls(false);

        binding.webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                if (binding.progressBarWeb != null) {
                    if (newProgress < 100) {
                        binding.progressBarWeb.setVisibility(View.VISIBLE);
                        binding.progressBarWeb.setProgress(newProgress);
                    } else {
                        binding.progressBarWeb.setVisibility(View.GONE);
                    }
                }
            }
        });

        binding.webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                super.onPageStarted(view, url, favicon);
                if (binding.loadingSpinner != null) {
                    binding.loadingSpinner.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                if (binding.loadingSpinner != null) {
                    binding.loadingSpinner.setVisibility(View.GONE);
                }
                if (binding.toolbarWebView != null && (title == null || title.isEmpty())) {
                    String pageTitle = view.getTitle();
                    if (pageTitle != null && !pageTitle.isEmpty()) {
                        binding.toolbarWebView.setTitle(pageTitle);
                    }
                }
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                super.onReceivedError(view, request, error);
                if (binding.loadingSpinner != null) {
                    binding.loadingSpinner.setVisibility(View.GONE);
                }
            }
        });

        if (url != null && !url.isEmpty()) {
            binding.webView.loadUrl(url);
        } else {
            Toast.makeText(this, "No URL specified", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    @Override
    public void onBackPressed() {
        if (binding != null && binding.webView != null && binding.webView.canGoBack()) {
            binding.webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        if (binding != null && binding.webView != null) {
            binding.webView.destroy();
        }
        super.onDestroy();
    }
}
