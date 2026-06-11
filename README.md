# haguruma.vpn

PPTP VPN client APK — extracts credentials from MilkChoco memory via Frida, then connects to internal network via PPTP.

## Architecture
1. Frida agent extracts PPTP credentials from game memory
2. Android VpnService establishes PPTP tunnel to 222.112.0.210:1723
3. WebView panel for internal service access (Jenkins:7777)

## Build
```bash
npm run build
```

