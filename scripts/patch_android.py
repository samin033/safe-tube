import os, re, shutil, glob
run = os.environ.get("RUN_NUMBER", "1")
base = "android/app/src/main"
# 1. permissions
mf = base + "/AndroidManifest.xml"
t = open(mf).read()
if "android.permission.INTERNET" not in t:
    t = t.replace("</manifest>", '<uses-permission android:name="android.permission.INTERNET" /></manifest>')
open(mf, "w").write(t)
# 2. versionCode from run number
gf = "android/app/build.gradle"
t = open(gf).read()
t = re.sub(r"versionCode \d+", "versionCode " + run, t)
t = re.sub(r'versionName "[^"]*"', 'versionName "10"', t)
open(gf, "w").write(t)
# 3. icons (remove adaptive xml so the PNGs are used)
res = base + "/res"
shutil.rmtree(res + "/mipmap-anydpi-v26", ignore_errors=True)
for d in glob.glob("icons/mipmap-*"):
    dst = res + "/" + os.path.basename(d)
    os.makedirs(dst, exist_ok=True)
    for f in os.listdir(d):
        shutil.copy(d + "/" + f, dst + "/" + f)
# 4. native code
shutil.copy("scripts/MainActivity.java", base + "/java/com/shesher/safetube/MainActivity.java")
print("patched, versionCode", run)
