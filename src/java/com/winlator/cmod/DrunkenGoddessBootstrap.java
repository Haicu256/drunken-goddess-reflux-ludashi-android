package com.winlator.cmod;

import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.PowerManager;
import android.os.StatFs;
import android.provider.Settings;
import android.widget.Toast;

import com.winlator.cmod.container.Container;
import com.winlator.cmod.container.ContainerManager;
import com.winlator.cmod.contents.AdrenotoolsManager;
import com.winlator.cmod.contents.ContentsManager;
import com.winlator.cmod.core.Callback;
import com.winlator.cmod.core.GPUInformation;
import com.winlator.cmod.xenvironment.ImageFs;

import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public final class DrunkenGoddessBootstrap {
    private static final String GAME_DIR = "/storage/emulated/0/Games/DrunkenGoddessReflux";
    private static final String GAME_EXE = GAME_DIR + "/PUKEY_GODDESS_SHOT_TRICK/Binaries/Win64/PUKEY_GODDESS_SHOT_TRICK-Win64-Shipping.exe";
    private static final String GAME_PAK = GAME_DIR + "/PUKEY_GODDESS_SHOT_TRICK/Content/Paks/PUKEY_GODDESS_SHOT_TRICK-Windows.pak";
    private static final String GAME_UCAS = GAME_DIR + "/PUKEY_GODDESS_SHOT_TRICK/Content/Paks/PUKEY_GODDESS_SHOT_TRICK-Windows.ucas";
    private static final String GAME_UTOC = GAME_DIR + "/PUKEY_GODDESS_SHOT_TRICK/Content/Paks/PUKEY_GODDESS_SHOT_TRICK-Windows.utoc";
    private static final String GAME_DBGHELP = GAME_DIR + "/Engine/Binaries/ThirdParty/DbgHelp/dbghelp.dll";
    private static final String GAME_STEAM_API = GAME_DIR + "/Engine/Binaries/ThirdParty/Steamworks/Steamv164/Win64/steam_api64.dll";
    private static final String EXTRACT_SENTINEL = GAME_DIR + "/.extract_ok";
    private static final String GAME_ZIP_ASSET = "game_data.zip";
    private static final long EXPECTED_EXTRACT_BYTES = 1155000000L;
    private static final long MIN_FREE_SPACE_BYTES = 1450000000L;

    private static final String OPT_ENV_VARS =
        "WRAPPER_MAX_IMAGE_COUNT=0 MESA_SHADER_CACHE_DISABLE=false MESA_SHADER_CACHE_MAX_SIZE=512MB WINEESYNC=1 TU_DEBUG=noconform,nolrzfc DXVK_CONFIG=dxgi.maxDeviceMemory=1536;dxgi.maxSharedMemory=1024;dxvk.enableMemoryDefrag=True VKD3D_SHADER_MODEL=6_6 WINEDLLOVERRIDES=version=n,b;tabtip.exe=d";

    private static final String OPT_DRIVER_CONFIG =
        "vulkanVersion=1.3;version=turnip27.0.0;blacklistedExtensions=;maxDeviceMemory=1536;presentMode=mailbox;syncFrame=0;disablePresentWait=0;resourceType=auto;bcnEmulation=auto;bcnEmulationType=compute;bcnEmulationCache=0;gpuName=Device";

    private static final String CONTAINER_JSON =
        "{\"name\":\"Drunken Goddess Reflux\",\"screenSize\":\"1280x720\","
        + "\"wineVersion\":\"proton-11.0-7-arm64ec\","
        + "\"emulator\":\"FEXCore\",\"fexcoreVersion\":\"2611\",\"fexcorePreset\":\"INTERMEDIATE\","
        + "\"box64Version\":\"0.4.2\",\"box64Preset\":\"COMPATIBILITY\","
        + "\"envVars\":\"" + OPT_ENV_VARS + "\","
        + "\"graphicsDriver\":\"wrapper\","
        + "\"graphicsDriverConfig\":\"" + OPT_DRIVER_CONFIG + "\","
        + "\"rendererNative\":false,\"rendererPresentMode\":\"fifo\","
        + "\"dxwrapper\":\"dxvk+vkd3d\","
        + "\"dxwrapperConfig\":\"version=2.3.1,framerate=0,async=0,asyncCache=0,vkd3dVersion=None,vkd3dLevel=12_1,ddrawrapper=none,csmt=3,gpuName=NVIDIA GeForce GTX 480,videoMemorySize=1536,strict_shader_math=1,OffscreenRenderingMode=fbo,renderer=gl\","
        + "\"audioDriver\":\"alsa-oboe\","
        + "\"wincomponents\":\"direct3d=1,directsound=0,directmusic=0,directshow=0,directplay=0,xaudio=0,vcrun2010=1\","
        + "\"drives\":\"F:\\/storage\\/emulated\\/0D:\\/storage\\/emulated\\/0\\/Download\","
        + "\"showFPS\":false,\"fullscreenStretched\":false,\"inputType\":4,\"startupSelection\":1,"
        + "\"desktopTheme\":\"DARK,IMAGE,#0277bd\"}";

    private static final String DESKTOP_ENTRY =
        "[Desktop Entry]\n"
        + "Name=Drunken Goddess Reflux\n"
        + "Exec=env WINEPREFIX=\"/home/xuser/.wine\" wine F:/Games/DrunkenGoddessReflux/PUKEY_GODDESS_SHOT_TRICK/Binaries/Win64/PUKEY_GODDESS_SHOT_TRICK-Win64-Shipping.exe\n"
        + "Type=Application\n"
        + "StartupNotify=true\n"
        + "Path=/home/xuser/.wine/dosdevices/f:/Games/DrunkenGoddessReflux/PUKEY_GODDESS_SHOT_TRICK/Binaries/Win64\n\n"
        + "[Extra Data]\n"
        + "execArgs=-dx11\n"
        + "controlsProfile=5\n"
        + "simTouchScreen=0\n";

    private static final String ENGINE_INI_CONTENT =
        "[/Script/Engine.GarbageCollectionSettings]\r\n"
        + "gc.AllowParallelGC=False\r\n"
        + "gc.TimeBetweenPurgingPendingKillObjects=30\r\n";

    private static final String GAME_USER_SETTINGS_CONTENT =
        ";METADATA=(Diff=true, UseCommands=true)\r\n"
        + "[ScalabilityGroups]\r\n"
        + "sg.ResolutionQuality=66.6667023\r\n"
        + "sg.ViewDistanceQuality=0\r\n"
        + "sg.AntiAliasingQuality=0\r\n"
        + "sg.ShadowQuality=0\r\n"
        + "sg.GlobalIlluminationQuality=0\r\n"
        + "sg.ReflectionQuality=0\r\n"
        + "sg.PostProcessQuality=0\r\n"
        + "sg.TextureQuality=0\r\n"
        + "sg.EffectsQuality=3\r\n"
        + "sg.FoliageQuality=0\r\n"
        + "sg.ShadingQuality=0\r\n"
        + "sg.LandscapeQuality=0\r\n"
        + "\r\n"
        + "[/Script/Bacchus.BCS_GameUserSettings]\r\n"
        + "TextSpeedType=EBCS_TextSpeedType_Maximum\r\n"
        + "SoundVolumeMaster=100\r\n"
        + "SoundVolumeBGM=100\r\n"
        + "SoundVolumeSE=100\r\n"
        + "SoundVolumeVoice=100\r\n"
        + "LookSensitivityMouse=2\r\n"
        + "LookSensitivityGamepad=2\r\n"
        + "bInvertLookYMouse=False\r\n"
        + "bInvertLookYGamepad=False\r\n"
        + "MoveKeyPreset=WASD\r\n"
        + "BorderlessRenderResolution=(X=854,Y=480)\r\n"
        + "bBacchusDefaultsApplied=True\r\n"
        + "bMoveKeyPresetInitialized=True\r\n"
        + "bUseVSync=False\r\n"
        + "bUseDynamicResolution=False\r\n"
        + "ResolutionSizeX=1280\r\n"
        + "ResolutionSizeY=720\r\n"
        + "LastUserConfirmedResolutionSizeX=1280\r\n"
        + "LastUserConfirmedResolutionSizeY=720\r\n"
        + "FullscreenMode=1\r\n"
        + "LastConfirmedFullscreenMode=1\r\n"
        + "PreferredFullscreenMode=1\r\n"
        + "DisplayID=\r\n"
        + "DisplayIndex=-1\r\n"
        + "LastUserConfirmedDisplayID=\r\n"
        + "LastUserConfirmedDisplayIndex=-1\r\n"
        + "Version=5\r\n"
        + "AudioQualityLevel=0\r\n"
        + "LastConfirmedAudioQualityLevel=0\r\n"
        + "FrameRateLimit=30.000000\r\n"
        + "DynamicResolutionFrameTarget=0.000000\r\n"
        + "DesiredScreenWidth=1280\r\n"
        + "DesiredScreenHeight=720\r\n"
        + "LastUserConfirmedDesiredScreenWidth=1280\r\n"
        + "LastUserConfirmedDesiredScreenHeight=720\r\n"
        + "bUseHDRDisplayOutput=False\r\n"
        + "bUseHDRDisplayCalibration=False\r\n"
        + "\r\n"
        + "[/Script/Engine.GameUserSettings]\r\n"
        + "bUseDesiredScreenHeight=False\r\n";

    private static volatile boolean settingUp = false;
    private static volatile boolean storageDialogShowing = false;
    private static volatile boolean askedBatteryThisSession = false;

    public static void ensureOnboardingFlag(MainActivity activity) {
        if (activity == null) return;
        Context ctx = activity.getApplicationContext();
        SharedPreferences prefs = ctx.getSharedPreferences(ctx.getPackageName() + "_preferences", Context.MODE_PRIVATE);
        if (!prefs.getBoolean("winz_onboarding_complete", false)) {
            prefs.edit()
                .putBoolean("winz_onboarding_complete", true)
                .putBoolean("touchscreen_toggle", false)
                .putBoolean("enable_wine_debug", false)
                .putBoolean("save_logs_to_file", false)
                .apply();
        }
    }

    public static void maybeAutoLaunch(MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        Intent in = activity.getIntent();
        if (in != null && (in.getBooleanExtra("edit_input_controls", false)
                || in.getBooleanExtra("open_manager", false)
                || in.getIntExtra("selected_menu_item_id", 0) > 0)) {
            return;
        }
        ImageFs imageFs = ImageFs.find(activity.getApplicationContext());
        if (imageFs == null || !imageFs.isValid() || imageFs.getVersion() < 22) {
            return;
        }
        runSetupAndLaunch(activity);
    }

    public static void onRootFSReady(MainActivity activity) {
        if (activity == null) return;
        activity.runOnUiThread(new RootFSReadyTask(activity));
    }

    static boolean hasCoreGameFiles() {
        File exe = new File(GAME_EXE);
        File pak = new File(GAME_PAK);
        File ucas = new File(GAME_UCAS);
        File utoc = new File(GAME_UTOC);
        File dbghelp = new File(GAME_DBGHELP);
        File steamApi = new File(GAME_STEAM_API);
        return exe.exists() && exe.canRead() && exe.length() > 90000000L
            && pak.exists() && pak.length() > 500000000L
            && ucas.exists() && ucas.length() > 350000000L
            && utoc.exists() && utoc.length() > 100000L
            && dbghelp.exists() && dbghelp.length() > 1000000L
            && steamApi.exists() && steamApi.length() > 5000000L;
    }

    static boolean isGameDataPresent() {
        if (!hasCoreGameFiles()) return false;
        File sentinel = new File(EXTRACT_SENTINEL);
        if (sentinel.exists()) return true;
        try {
            writeText(sentinel, "ok\n");
        } catch (Throwable ignored) {}
        return true;
    }

    static boolean hasBundledGameZip(Context ctx) {
        try {
            InputStream in = ctx.getAssets().open(GAME_ZIP_ASSET);
            in.close();
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    static void runSetupAndLaunch(MainActivity activity) {
        if (settingUp || storageDialogShowing || activity.isFinishing()) return;

        // 1. Storage access: MANAGE_EXTERNAL_STORAGE on Android 11+, WRITE_EXTERNAL_STORAGE on Android 9-10
        if (Build.VERSION.SDK_INT >= 30) {
            if (!Environment.isExternalStorageManager()) {
                storageDialogShowing = true;
                new AlertDialog.Builder(activity)
                    .setTitle("Cấp quyền bộ nhớ")
                    .setMessage("Game cần quyền truy cập tệp để tự động giải nén dữ liệu vào /sdcard/Games/DrunkenGoddessReflux (cho phép cài mod dễ dàng).\n\nNhấn 'Cấp quyền ngay', bật công tắc rồi quay lại app.")
                    .setCancelable(false)
                    .setPositiveButton("Cấp quyền ngay", new StoragePermClick(activity))
                    .setNegativeButton("Để sau", new StoragePermCancel())
                    .show();
                return;
            }
        } else if (Build.VERSION.SDK_INT >= 23
                && activity.checkSelfPermission("android.permission.WRITE_EXTERNAL_STORAGE") != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        // 2. One-time optional battery optimization exemption prompt
        Context ctx = activity.getApplicationContext();
        SharedPreferences prefs = ctx.getSharedPreferences(ctx.getPackageName() + "_preferences", Context.MODE_PRIVATE);
        if (Build.VERSION.SDK_INT >= 23 && !askedBatteryThisSession && !prefs.getBoolean("dgr_asked_battery", false)) {
            askedBatteryThisSession = true;
            try {
                PowerManager pm = (PowerManager) ctx.getSystemService(Context.POWER_SERVICE);
                if (pm != null && !pm.isIgnoringBatteryOptimizations(ctx.getPackageName())) {
                    prefs.edit().putBoolean("dgr_asked_battery", true).apply();
                    Intent bat = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                    bat.setData(Uri.parse("package:" + ctx.getPackageName()));
                    activity.startActivity(bat);
                    return;
                } else {
                    prefs.edit().putBoolean("dgr_asked_battery", true).apply();
                }
            } catch (Throwable ignored) {
                prefs.edit().putBoolean("dgr_asked_battery", true).apply();
            }
        }

        // 3. Check game data & free disk space
        boolean needExtract = !isGameDataPresent();
        if (needExtract && !hasBundledGameZip(ctx)) {
            new AlertDialog.Builder(activity)
                .setTitle("Thiếu dữ liệu game PC")
                .setMessage("Không tìm thấy:\n" + GAME_EXE + "\n\nHãy chép thư mục game PC vào /sdcard/Games/DrunkenGoddessReflux rồi mở lại app.")
                .setPositiveButton("OK", null)
                .show();
            return;
        }

        if (needExtract) {
            try {
                StatFs sf = new StatFs(Environment.getExternalStorageDirectory().getPath());
                long avail = sf.getAvailableBytes();
                if (avail < MIN_FREE_SPACE_BYTES) {
                    long availMb = avail / (1024L * 1024L);
                    new AlertDialog.Builder(activity)
                        .setTitle("Không đủ bộ nhớ trống")
                        .setMessage("Cần ít nhất 1.45 GB bộ nhớ trống để giải nén game.\nHiện còn trống: " + availMb + " MB.")
                        .setPositiveButton("OK", null)
                        .show();
                    return;
                }
            } catch (Throwable ignored) {}
        }

        settingUp = true;
        new Thread(new SetupWorker(activity, needExtract)).start();
    }

    static void extractBundledGame(MainActivity activity) throws Exception {
        final ProgressDialog[] dialogHolder = new ProgressDialog[1];
        final CountDownLatch uiLatch = new CountDownLatch(1);
        activity.runOnUiThread(new ShowProgressTask(activity, dialogHolder, uiLatch));
        uiLatch.await(10, TimeUnit.SECONDS);

        File destRoot = new File(GAME_DIR);
        destRoot.mkdirs();
        try { new File(EXTRACT_SENTINEL).delete(); } catch (Throwable ignored) {}
        String destCanonical = destRoot.getCanonicalPath();
        long totalWritten = 0L;
        long lastUiBytes = 0L;
        byte[] buf = new byte[262144];

        try {
            InputStream raw = activity.getApplicationContext().getAssets().open(GAME_ZIP_ASSET);
            ZipInputStream zis = new ZipInputStream(new BufferedInputStream(raw, 262144));
            try {
                ZipEntry entry;
                while ((entry = zis.getNextEntry()) != null) {
                    String name = entry.getName();
                    if (name == null || name.length() == 0) {
                        zis.closeEntry();
                        continue;
                    }
                    File outFile = new File(destRoot, name);
                    String outCanonical = outFile.getCanonicalPath();
                    if (!outCanonical.startsWith(destCanonical + File.separator) && !outCanonical.equals(destCanonical)) {
                        throw new SecurityException("Blocked zip path: " + name);
                    }
                    if (entry.isDirectory()) {
                        outFile.mkdirs();
                    } else {
                        File parent = outFile.getParentFile();
                        if (parent != null) parent.mkdirs();
                        FileOutputStream fos = new FileOutputStream(outFile);
                        try {
                            int n;
                            while ((n = zis.read(buf)) > 0) {
                                fos.write(buf, 0, n);
                                totalWritten += n;
                                if (totalWritten - lastUiBytes >= 4194304L) {
                                    lastUiBytes = totalWritten;
                                    int pct = (int) Math.min(99L, (totalWritten * 100L) / EXPECTED_EXTRACT_BYTES);
                                    int mb = (int) (totalWritten / (1024L * 1024L));
                                    activity.runOnUiThread(new UpdateProgressTask(dialogHolder, pct, mb));
                                }
                            }
                        } finally {
                            fos.close();
                        }
                    }
                    zis.closeEntry();
                }
            } finally {
                zis.close();
            }
            activity.runOnUiThread(new UpdateProgressTask(dialogHolder, 100, (int) (totalWritten / (1024L * 1024L))));
        } finally {
            activity.runOnUiThread(new DismissProgressTask(dialogHolder));
        }

        if (!hasCoreGameFiles()) {
            throw new RuntimeException("Giải nén chưa hoàn tất, vui lòng mở lại app");
        }
        try {
            writeText(new File(EXTRACT_SENTINEL), "ok\n");
        } catch (Throwable ignored) {}
        if (!isGameDataPresent()) {
            throw new RuntimeException("Giải nén chưa hoàn tất, vui lòng mở lại app");
        }
    }

    static void prepareEnvironment(MainActivity activity, boolean needExtract) throws Exception {
        if (needExtract) {
            extractBundledGame(activity);
        }

        Context ctx = activity.getApplicationContext();
        SharedPreferences prefs = ctx.getSharedPreferences(ctx.getPackageName() + "_preferences", Context.MODE_PRIVATE);
        if (!prefs.getBoolean("dgr_ludashi_v1_configured", false)) {
            prefs.edit()
                .putBoolean("winz_onboarding_complete", true)
                .putBoolean("touchscreen_toggle", false)
                .putBoolean("enable_wine_debug", false)
                .putBoolean("save_logs_to_file", false)
                .putBoolean("dgr_ludashi_v1_configured", true)
                .apply();
        }

        // Always ensure our latest Drunken Goddess controls-5.icp profile (v3: comfortable D-Pad + auto-hide in UI) is installed!
        File profile5 = new File(ctx.getFilesDir(), "profiles/controls-5.icp");
        if (!profile5.exists() || prefs.getInt("dgr_ludashi_controls_ver", 0) < 3) {
            try {
                copyAsset(ctx, "inputcontrols/profiles/controls-5.icp", profile5);
                prefs.edit().putInt("dgr_ludashi_controls_ver", 3).apply();
            } catch (Throwable ignored) {}
        }

        // Always ensure latest version_vi2.dll (v3: Tiếng Việt + real-time cursor state bridge) is installed!
        File versionDll = new File(GAME_DIR + "/PUKEY_GODDESS_SHOT_TRICK/Binaries/Win64/version.dll");
        if (!versionDll.exists() || prefs.getInt("dgr_vi_dll_ver", 0) < 3) {
            try {
                copyAsset(ctx, "dgr_version_vi2.dll", versionDll);
                prefs.edit().putInt("dgr_vi_dll_ver", 3).apply();
            } catch (Throwable ignored) {}
        }

        // Ensure UE5 Electra H.264/H.265 decoder uses CPU buffer path (fixes green video & 1300+ DXVK errors on Wine Android)
        patchExeVideoDecoder(new File(GAME_EXE));

        File rootDir = new File(ctx.getFilesDir(), "imagefs");
        File containerDir = new File(rootDir, "home/xuser-1");
        File containerJson = new File(containerDir, ".container");

        if (!containerJson.exists()) {
            ContainerManager cm = new ContainerManager(ctx);
            ContentsManager contents = new ContentsManager(ctx);
            contents.syncContents();
            final CountDownLatch latch = new CountDownLatch(1);
            final Container[] created = new Container[1];
            JSONObject data = new JSONObject(CONTAINER_JSON);
            data.put("graphicsDriverConfig", resolveDriverConfig(ctx));
            activity.runOnUiThread(new CreateContainerTask(cm, contents, data, created, latch));
            latch.await(180, TimeUnit.SECONDS);
            if (created[0] == null && !containerJson.exists()) {
                throw new RuntimeException("Container creation failed");
            }
            prefs.edit().putInt("dgr_ludashi_mem_opt_ver", 3).apply();
        } else if (prefs.getInt("dgr_ludashi_mem_opt_ver", 0) < 3) {
            try {
                JSONObject existing = new JSONObject(readText(containerJson));
                existing.put("envVars", OPT_ENV_VARS);
                existing.put("graphicsDriverConfig", resolveDriverConfig(ctx));
                existing.put("startupSelection", 1);
                JSONObject extra = existing.optJSONObject("extraData");
                if (extra != null) {
                    extra.remove("dxwrapper");
                    extra.remove("startupSelection");
                }
                writeText(containerJson, existing.toString());
                prefs.edit().putInt("dgr_ludashi_mem_opt_ver", 3).apply();
            } catch (Throwable ignored) {}
        }

        File desktopDir = new File(containerDir, ".wine/drive_c/users/xuser/Desktop");
        desktopDir.mkdirs();
        File desktopFile = new File(desktopDir, "DrunkenGoddessReflux.desktop");
        if (!desktopFile.exists() || !prefs.getBoolean("dgr_ludashi_v1_desktop", false)) {
            writeText(desktopFile, DESKTOP_ENTRY);
            prefs.edit().putBoolean("dgr_ludashi_v1_desktop", true).apply();
        }

        // Write read-only UE5 Engine.ini (gc.AllowParallelGC=False + 30s GC purge)
        File ueCfgDir = new File(containerDir, ".wine/drive_c/users/xuser/AppData/Local/PUKEY_GODDESS_SHOT_TRICK/Saved/Config/Windows");
        ueCfgDir.mkdirs();
        File engineIni = new File(ueCfgDir, "Engine.ini");
        if (!engineIni.exists() || prefs.getInt("dgr_ludashi_ini_ver", 0) < 2) {
            if (engineIni.exists()) engineIni.setWritable(true);
            writeText(engineIni, ENGINE_INI_CONTENT);
            engineIni.setReadOnly();
            prefs.edit().putInt("dgr_ludashi_ini_ver", 2).apply();
        }

        // Write default writable GameUserSettings.ini (Low graphics, 30 FPS, 854x480) on fresh install
        File gameUserSettings = new File(ueCfgDir, "GameUserSettings.ini");
        if (!gameUserSettings.exists()) {
            writeText(gameUserSettings, GAME_USER_SETTINGS_CONTENT);
        }
    }

    private static String resolveDriverConfig(Context ctx) {
        String driver = "turnip27.0.0";
        try {
            new AdrenotoolsManager(ctx).extractDriverFromResources("turnip27.0.0");
            if (!GPUInformation.isDriverSupported("turnip27.0.0", ctx)) {
                driver = "System";
            }
        } catch (Throwable ignored) {}
        return OPT_DRIVER_CONFIG.replace(";version=turnip27.0.0;", ";version=" + driver + ";");
    }

    private static void patchExeVideoDecoder(File exe) {
        if (exe == null || !exe.exists() || !exe.canWrite() || exe.length() < 90000000L) return;
        long[] offsets = new long[] { 0x546560eL, 0x546616eL };
        byte[] orig = new byte[] { 0x0f, (byte) 0x84, (byte) 0x9e, 0x06, 0x00, 0x00 };
        byte[] repl = new byte[] { (byte) 0xe9, (byte) 0x9f, 0x06, 0x00, 0x00, (byte) 0x90 };
        try {
            RandomAccessFile raf = new RandomAccessFile(exe, "rw");
            try {
                byte[] buf = new byte[6];
                for (int i = 0; i < offsets.length; i++) {
                    raf.seek(offsets[i]);
                    if (raf.read(buf) == 6
                            && buf[0] == orig[0] && buf[1] == orig[1] && buf[2] == orig[2]
                            && buf[3] == orig[3] && buf[4] == orig[4] && buf[5] == orig[5]) {
                        raf.seek(offsets[i]);
                        raf.write(repl);
                    }
                }
            } finally {
                raf.close();
            }
        } catch (Throwable ignored) {}
    }

    private static String readText(File src) throws Exception {
        FileInputStream in = new FileInputStream(src);
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                baos.write(buf, 0, n);
            }
            return new String(baos.toByteArray(), StandardCharsets.UTF_8);
        } finally {
            in.close();
        }
    }

    private static void copyAsset(Context ctx, String assetName, File dst) throws Exception {
        if (dst.getParentFile() != null) dst.getParentFile().mkdirs();
        InputStream in = ctx.getAssets().open(assetName);
        try {
            OutputStream out = new FileOutputStream(dst);
            try {
                byte[] buf = new byte[16384];
                int n;
                while ((n = in.read(buf)) > 0) {
                    out.write(buf, 0, n);
                }
            } finally {
                out.close();
            }
        } finally {
            in.close();
        }
        dst.setReadable(true, false);
    }

    private static void writeText(File dst, String content) throws Exception {
        if (dst.getParentFile() != null) dst.getParentFile().mkdirs();
        FileOutputStream out = new FileOutputStream(dst);
        try {
            out.write(content.getBytes(StandardCharsets.UTF_8));
        } finally {
            out.close();
        }
    }

    static final class StoragePermClick implements DialogInterface.OnClickListener {
        private final MainActivity activity;
        StoragePermClick(MainActivity a) { this.activity = a; }
        @Override public void onClick(DialogInterface d, int which) {
            storageDialogShowing = false;
            try {
                Intent perm = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
                perm.setData(Uri.parse("package:" + activity.getPackageName()));
                activity.startActivity(perm);
            } catch (Throwable t) {
                try {
                    activity.startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));
                } catch (Throwable ignored) {}
            }
        }
    }

    static final class StoragePermCancel implements DialogInterface.OnClickListener {
        @Override public void onClick(DialogInterface d, int which) {
            storageDialogShowing = false;
        }
    }

    static final class ShowProgressTask implements Runnable {
        private final MainActivity activity;
        private final ProgressDialog[] holder;
        private final CountDownLatch latch;
        ShowProgressTask(MainActivity a, ProgressDialog[] h, CountDownLatch l) {
            this.activity = a; this.holder = h; this.latch = l;
        }
        @Override public void run() {
            try {
                if (!activity.isFinishing()) {
                    ProgressDialog pd = new ProgressDialog(activity);
                    pd.setTitle("Drunken Goddess Reflux");
                    pd.setMessage("Đang giải nén dữ liệu game (chỉ làm 1 lần)...");
                    pd.setProgressStyle(ProgressDialog.STYLE_HORIZONTAL);
                    pd.setMax(100);
                    pd.setProgress(0);
                    pd.setCancelable(false);
                    pd.show();
                    holder[0] = pd;
                }
            } finally {
                latch.countDown();
            }
        }
    }

    static final class UpdateProgressTask implements Runnable {
        private final ProgressDialog[] holder;
        private final int pct;
        private final int mb;
        UpdateProgressTask(ProgressDialog[] h, int p, int m) {
            this.holder = h; this.pct = p; this.mb = m;
        }
        @Override public void run() {
            ProgressDialog pd = holder[0];
            if (pd != null && pd.isShowing()) {
                pd.setProgress(pct);
                pd.setMessage("Đang giải nén dữ liệu game...\n" + mb + " MB / ~1100 MB (" + pct + "%)");
            }
        }
    }

    static final class DismissProgressTask implements Runnable {
        private final ProgressDialog[] holder;
        DismissProgressTask(ProgressDialog[] h) { this.holder = h; }
        @Override public void run() {
            ProgressDialog pd = holder[0];
            if (pd != null) {
                try { pd.dismiss(); } catch (Throwable ignored) {}
                holder[0] = null;
            }
        }
    }

    static final class ContainerCreatedCallback implements Callback {
        private final Container[] holder;
        private final CountDownLatch latch;
        ContainerCreatedCallback(Container[] h, CountDownLatch l) { this.holder = h; this.latch = l; }
        @Override public void call(Object c) {
            if (c instanceof Container) holder[0] = (Container) c;
            latch.countDown();
        }
    }

    static final class CreateContainerTask implements Runnable {
        private final ContainerManager cm;
        private final ContentsManager contents;
        private final JSONObject data;
        private final Container[] holder;
        private final CountDownLatch latch;
        CreateContainerTask(ContainerManager cm, ContentsManager contents, JSONObject d, Container[] h, CountDownLatch l) {
            this.cm = cm; this.contents = contents; this.data = d; this.holder = h; this.latch = l;
        }
        @Override public void run() {
            cm.createContainerAsync(data, contents, new ContainerCreatedCallback(holder, latch));
        }
    }

    static final class RootFSReadyTask implements Runnable {
        private final MainActivity activity;
        RootFSReadyTask(MainActivity a) { this.activity = a; }
        @Override public void run() { runSetupAndLaunch(activity); }
    }

    static final class LaunchTask implements Runnable {
        private final MainActivity activity;
        private final String shortcutPath;
        LaunchTask(MainActivity a, String p) { this.activity = a; this.shortcutPath = p; }
        @Override public void run() {
            if (activity.isFinishing()) return;
            Intent launch = new Intent(activity, XServerDisplayActivity.class);
            launch.putExtra("container_id", 1);
            launch.putExtra("shortcut_path", shortcutPath);
            activity.startActivity(launch);
            activity.finish();
        }
    }

    static final class ErrorTask implements Runnable {
        private final MainActivity activity;
        private final String msg;
        ErrorTask(MainActivity a, String m) { this.activity = a; this.msg = m; }
        @Override public void run() {
            Toast.makeText(activity, "Lỗi khởi tạo: " + msg, Toast.LENGTH_LONG).show();
        }
    }

    static final class SetupWorker implements Runnable {
        private final MainActivity activity;
        private final boolean needExtract;
        SetupWorker(MainActivity a, boolean extract) { this.activity = a; this.needExtract = extract; }
        @Override public void run() {
            try {
                prepareEnvironment(activity, needExtract);
                String shortcutPath = new File(activity.getFilesDir(),
                    "imagefs/home/xuser-1/.wine/drive_c/users/xuser/Desktop/DrunkenGoddessReflux.desktop").getAbsolutePath();
                DgrUpdateChecker.checkAndPrompt(activity, new LaunchTask(activity, shortcutPath));
            } catch (Throwable t) {
                activity.runOnUiThread(new ErrorTask(activity, String.valueOf(t.getMessage())));
            } finally {
                settingUp = false;
            }
        }
    }
}
