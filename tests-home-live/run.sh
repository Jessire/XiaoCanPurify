#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
jdk=${JDK:-/opt/dbp/jdk}
android=${ANDROID_JAR:-/opt/dbp/sdk/platforms/android-34/android.jar}
api=${XPOSED_API_JAR:-/workspace/xcp13.Flt8Ro/lib/api.jar}
pkg=io/github/jessire/xiaocanpurify
src=app/src/main/java/$pkg
find tests-home-live/src -name '*.java' > "$work/src"
printf '%s\n' "$src/HomePagePurifier.java" "$src/HomeBrandCoupons.java" "$src"/HomeLive*.java tests/fixtures/android/os/Looper.java >> "$work/src"
printf '%s\n' "$src/HomeDiscountStores.java" >> "$work/src"
"$jdk/bin/javac" --release 17 -encoding UTF-8 -cp "$android:$api" -d "$work/classes" @"$work/src"
"$jdk/bin/java" -cp "$work/classes:$android:$api" io.github.jessire.xiaocanpurify.HomeLiveTest
