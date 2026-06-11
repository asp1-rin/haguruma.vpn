package com.pixel.vpn

import android.webkit.JavascriptInterface

/**
 * Native bridge for WebView JS <-> Android VPN operations.
 */
class VpnBridge(private val activity: MainActivity) {

    @JavascriptInterface
    fun startInjection() {
        activity.startInjection()
    }

    @JavascriptInterface
    fun fetchCredentials() {
        activity.fetchCredentials()
    }

    @JavascriptInterface
    fun startVpn(user: String, pass: String) {
        activity.startVpn(user, pass)
    }
}
