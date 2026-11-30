#!/bin/sh
# Host-JVM regression against the real libxposed API 102; no Gradle or device.
set -eu
cd "$(dirname "$0")/.."
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
jdk=${JDK:-${JAVA_HOME:-/opt/dbp/jdk}}
android=${ANDROID_JAR:-/opt/dbp/sdk/platforms/android-34/android.jar}
api=${XPOSED_API_JAR:-$(find "${GRADLE_USER_HOME:-$HOME/.gradle}/caches" -name 'api-102.0.0-api.jar' -print -quit 2>/dev/null || true)}
if [ ! -f "$api" ]; then
    echo 'Set XPOSED_API_JAR to the libxposed API 102 classes JAR.' >&2
    exit 1
fi
pkg=io/github/jessire/xiaocanpurify
source=app/src/main/java/$pkg
fixtures=tests/fixtures
mkdir -p "$work/android/content/pm" "$work/$pkg"
cat > "$work/android/content/Context.java" <<'STUB'
package android.content;
import android.content.pm.PackageManager;
public abstract class Context {
    public static final int MODE_PRIVATE = 0;
    public abstract String getPackageName();
    public abstract PackageManager getPackageManager();
    public abstract SharedPreferences getSharedPreferences(String name, int mode);
}
STUB
cat > "$work/android/content/SharedPreferences.java" <<'STUB'
package android.content;
public interface SharedPreferences {
    boolean getBoolean(String key, boolean fallback);
    Editor edit();
    interface Editor {
        Editor putBoolean(String key, boolean value);
        boolean commit();
    }
}
STUB
cat > "$work/android/content/pm/PackageManager.java" <<'STUB'
package android.content.pm;
public abstract class PackageManager {
    public static class NameNotFoundException extends Exception {}
    public abstract PackageInfo getPackageInfo(String name, int flags) throws NameNotFoundException;
}
STUB
cat > "$work/android/content/pm/PackageInfo.java" <<'STUB'
package android.content.pm;
public class PackageInfo {
    public String versionName;
    public int versionCode;
}
STUB
cat > "$work/$pkg/MainHook.java" <<'STUB'
package io.github.jessire.xiaocanpurify;
final class MainHook {
    static final String TARGET_PACKAGE = "test.host";
    static void log(String message) {}
}
STUB
"$jdk/bin/javac" --release 17 -encoding UTF-8 -cp "$android:$api" -d "$work/classes" \
    "$work"/android/content/*.java "$work"/android/content/pm/*.java "$work/$pkg/MainHook.java" \
    "$source/LayoutSettings.java" "$source/HostVersions.java" "$source/FoodDetectiveAutoJump.java" \
    "$source/FoodDetectiveJumpRule.java" "$source/FoodDetectiveWebExit.java" \
    "$fixtures/android/os/Bundle.java" "$fixtures/com/therouter/router/Navigator.java" \
    "$fixtures/com/therouter/router/interceptor/NavigationCallback.java" \
    tests-hot-settings/HotSettingsTest.java
"$jdk/bin/java" -cp "$work/classes:$android:$api" io.github.jessire.xiaocanpurify.HotSettingsTest
