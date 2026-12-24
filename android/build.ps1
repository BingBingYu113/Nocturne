$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
if(!$env:NOCTURNE_SDK){$env:NOCTURNE_SDK=(Resolve-Path ../sdk).Path}
$jdk=(Resolve-Path $env:NOCTURNE_SDK/jdk*/bin).Path
$bt=(Resolve-Path $env:NOCTURNE_SDK/android-15).Path
$api=(Resolve-Path $env:NOCTURNE_SDK/android-35/android.jar).Path
New-Item -ItemType Directory -Force ../outputs | Out-Null
$dest=(Resolve-Path ../outputs).Path+"\Nocturne-2.0.0.apk"
function Check-Result { if($LASTEXITCODE -ne 0){throw "Build failed: $LASTEXITCODE"} }
New-Item -ItemType Directory -Force ../build200/classes | Out-Null
$endpoint=$env:NOCTURNE_COMMUNITY_URL
if($endpoint -and $endpoint -cnotmatch '^https://[a-zA-Z0-9.-]+(/[a-zA-Z0-9/_-]*)?$'){throw 'NOCTURNE_COMMUNITY_URL must be an HTTPS URL'}
@"
package studio.keys.nocturne;
final class BuildConfig {
    static final String COMMUNITY_URL = "$endpoint";
}
"@ | Set-Content ../build200/BuildConfig.java -Encoding ascii
if(!$env:BOOK_READY){
 & "$jdk/javac.exe" --release 8 -encoding utf-8 -d ../book-test src/Music.java src/Book.java Pack.java
 Check-Result
 & "$jdk/java.exe" -cp ../book-test studio.keys.nocturne.Pack ../book-assets
 Check-Result
}
# Always replace the two learned filters, including when reusing an older song pack.
foreach($name in 'lead.dat','phrase.onnx','POP909-LICENSE.txt'){
 Copy-Item -LiteralPath "models/$name" -Destination "../book-assets/$name" -Force
}
& "$bt/aapt2.exe" compile --dir res -o ../build200/resources.zip
Check-Result
& "$bt/aapt2.exe" link -0 zip -0 keepraw -A ../book-assets -I $api --manifest AndroidManifest.xml -o ../build200/base.apk ../build200/resources.zip
Check-Result
& "$jdk/javac.exe" -encoding UTF-8 --release 8 -classpath "$api;../ort/classes.jar" -d ../build200/classes ../build200/BuildConfig.java src/Convert.java src/Lists.java src/Stem.java src/Models.java src/Phrase.java src/Arrangement.java src/Score.java src/Melody.java src/GameChannel.java src/Home.java src/Player.java src/Search.java src/Finder.java src/Preview.java src/Music.java src/Library.java src/Book.java
Check-Result
Set-Location ../build200
& "$jdk/jar.exe" cf app.jar -C classes .
Check-Result
& "$jdk/java.exe" -cp "$bt/lib/d8.jar" com.android.tools.r8.D8 --lib $api --min-api 26 --output . app.jar ../ort/classes.jar
Check-Result
& "$bt/aapt.exe" add base.apk classes.dex
Check-Result
New-Item -ItemType Directory -Force lib | Out-Null
Copy-Item -Recurse -Force ../ort/jni/* lib/
$libs=Get-ChildItem lib -Recurse -Filter *.so | ForEach-Object { [IO.Path]::GetRelativePath($PWD.Path,$_.FullName).Replace("\","/") }
& "$bt/aapt.exe" add base.apk $libs
Check-Result
& "$bt/zipalign.exe" -f 4 base.apk aligned.apk
Check-Result
if(!$env:NOCTURNE_KEYS){$env:NOCTURNE_KEYS=$PWD.Path}
if(!(Test-Path $env:NOCTURNE_KEYS/key.p12)){
 [guid]::NewGuid().ToString('N') | Set-Content -Encoding ascii $env:NOCTURNE_KEYS/pass.txt
 & "$jdk/keytool.exe" -genkeypair -alias release -keyalg RSA -keysize 3072 -validity 10000 -dname "CN=Nocturne Local" -keystore $env:NOCTURNE_KEYS/key.p12 -storepass:file $env:NOCTURNE_KEYS/pass.txt
 Check-Result
}
& "$jdk/java.exe" -jar "$bt/lib/apksigner.jar" sign --ks $env:NOCTURNE_KEYS/key.p12 --ks-pass "file:$env:NOCTURNE_KEYS/pass.txt" --v4-signing-enabled false --out $dest aligned.apk
Check-Result
& "$jdk/java.exe" -jar "$bt/lib/apksigner.jar" verify --verbose $dest
Check-Result
& "$bt/aapt.exe" dump badging $dest | Select-Object -First 8



Set-Location $PSScriptRoot
& "$jdk/java.exe" -cp ../book-test studio.keys.nocturne.Pack ../book-assets $dest
Check-Result
