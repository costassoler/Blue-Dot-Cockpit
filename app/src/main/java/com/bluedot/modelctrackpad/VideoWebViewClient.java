package com.bluedot.modelctrackpad;

import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;

/**
 * Shows a blank page instead of the white "Webpage not available" error page when the
 * video stream can't be loaded, so the WebView's dark background stays visible behind
 * the controls.
 */
public class VideoWebViewClient extends WebViewClient {
    @Override
    public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
        if (request.isForMainFrame()) {
            view.loadUrl("about:blank");
        }
    }
}
