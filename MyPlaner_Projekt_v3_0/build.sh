set -e
JAR=/usr/lib/android-sdk/platforms/android-23/android.jar
rm -rf obj *.apk classes.dex; mkdir obj
javac --release 8 -cp $JAR -d obj src/de/myplaner/app/*.java
dalvik-exchange --dex --min-sdk-version=24 --output=classes.dex obj
aapt package -f -M AndroidManifest.xml -S res -A assets -I $JAR -F u.apk
aapt add u.apk classes.dex
zipalign -f 4 u.apk a.apk
[ -f myplaner.keystore ] || keytool -genkeypair -keystore myplaner.keystore -storepass myplaner -keypass myplaner -alias k -keyalg RSA -keysize 2048 -validity 10000 -dname CN=MyPlaner
apksigner sign --ks myplaner.keystore --ks-pass pass:myplaner --out MyPlaner.apk a.apk
apksigner verify --verbose MyPlaner.apk | head -5
aapt dump badging MyPlaner.apk | head -5
rm u.apk a.apk
