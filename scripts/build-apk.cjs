// haguruma.vpn build script
const { execSync } = require('child_process');
const fs = require('fs');
const path = require('path');

console.log('=== haguruma.vpn build ===');

// Step 1: Fetch frida-inject binary
const VER = '17.9.10';
const ARCH = 'arm64';
const FRIDA_URL = `https://github.com/frida/frida/releases/download/${VER}/frida-inject-${VER}-android-${ARCH}.xz`;

console.log(`Fetching frida-inject ${VER}-${ARCH}...`);

// Step 2: Copy agent.js to assets
const agentSrc = path.join(__dirname, '..', 'frida-agent.js');
const agentDst = path.join(__dirname, '..', 'app', 'app', 'src', 'main', 'assets', 'agent.js');
fs.mkdirSync(path.dirname(agentDst), { recursive: true });
fs.copyFileSync(agentSrc, agentDst);
console.log('Agent copied to assets');

// Step 3: Build APK using gradle
console.log('Building APK...');
try {
    execSync('cd app && ./gradlew assembleDebug', { stdio: 'inherit' });
    console.log('Build complete: app/build/outputs/apk/debug/app-debug.apk');
} catch(e) {
    console.error('Build failed:', e.message);
}
