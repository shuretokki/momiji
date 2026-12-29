$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $true
$output = "$PSScriptRoot/../android/app/build/outputs/apk"
$standard = "$output/release/app-release-unsigned.apk"
$offline = "$output/offline/app-offline-unsigned.apk"
$analyzer = "$env:ANDROID_HOME/cmdline-tools/latest/bin/apkanalyzer"
if ($IsWindows) { $analyzer += '.bat' }

if (jar tf $standard | Select-String '/libtranslate_jni\.so$') {
    throw 'Standard APK contains offline translation.'
}
if (!(jar tf $offline | Select-String '/libtranslate_jni\.so$')) {
    throw 'Offline APK lacks native translation libraries.'
}
foreach ($name in @(
    'com.google.mlkit.common.internal.CommonComponentRegistrar'
    'com.google.mlkit.nl.translate.NaturalLanguageTranslateRegistrar'
)) {
    $code = & $analyzer dex code --class $name $offline
    if ($code -notcontains '.method public constructor <init>()V') {
        throw "Missing public constructor for $name."
    }
}
