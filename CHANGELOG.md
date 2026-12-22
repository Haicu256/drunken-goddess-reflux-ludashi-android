# Changelog

## v5.0.3 (`versionCode=67`) — 2026-12-22

### Sửa lỗi & Cứng hóa (Stability & Edge-Case Fixes)
- **Kiểm tra toàn vẹn giải nén đến tận cuối `game_data.zip` (`DrunkenGoddessBootstrap.java`)**:
  - Bổ sung `hasCoreGameFiles()` xác minh đủ 6 tệp cốt lõi bao gồm cả các DLL nằm cuối gói (`PUKEY_GODDESS_SHOT_TRICK-Win64-Shipping.exe`, `.pak`, `.ucas`, `.utoc`, `Engine/Binaries/ThirdParty/DbgHelp/dbghelp.dll`, `Engine/Binaries/ThirdParty/Steamworks/Steamv164/Win64/steam_api64.dll`) và chỉ ghi tệp dấu `.extract_ok` sau khi giải nén trọn vẹn.
  - Nếu lần cài đầu bị tắt đột ngột ở 5% cuối, lần mở tiếp theo sẽ tự phát hiện và giải nén lại hoàn chỉnh thay vì crash thiếu DLL.
  - Cài đè nâng cấp từ `v5.0.2` tự nhận đủ dữ liệu hiện có, không giải nén lại và giữ nguyên toàn bộ save/mod.
- **Chống lỗi đua quyền bộ nhớ trên Android 9–10 (`API 28–29`) (`DrunkenGoddessBootstrap.java`)**:
  - Kiểm tra `checkSelfPermission(WRITE_EXTERNAL_STORAGE)` trước khi giải nén trên `API < 30`, tránh lỗi `EACCES` ở lần khởi chạy đầu khi người dùng chưa kịp bấm "Cho phép".
- **Chống tụt nút chuột trái khi chạm đa điểm (`TouchpadView.smali`)**:
  - Bọc lệnh `injectPointerButtonRelease(BUTTON_LEFT)` trong `dgrFlushPendingClick()` bằng điều kiện `fingerPointerButtonLeft != null`, đảm bảo thao tác chạm/hủy trên cảm ứng không làm nhả nút chuột trái đang giữ từ nguồn khác.

### Xác minh phát hành (Verification)
- **APK**: `DrunkenGoddessReflux-Ludashi-AllInOne.apk` (`1,726,856,831 bytes`)
- **SHA-256**: `83f6e25c577f83a40c9cace8266ba79214cdd7dc023e0dd4d9159f91fc05b248`
- **Chữ ký**: `apksigner verify --min-sdk-version 21` → `v1=true`, `v2=true`, `v3=true` (`Number of signers: 1`), `zipalign -c -p 4` đạt.
- **Kiểm chứng thực tế**: `dexdump -c` đạt, cài đè từ `v5.0.2` lên `v5.0.3` bằng `adb install --no-incremental -r` + ART verifier (`Success`) + chạy sống trên vivo iQOO Z9 CN (`V2361A`), giữ nguyên toàn bộ save game.

---

## v5.0.2 (`versionCode=66`) — 2026-12-17

### Tính năng mới (New Features)
- **Thông báo màn hình đen lúc khởi động (Kiểu 3 — `DgrLoadingOverlay.java`)**:
  - Tự động hiển thị ngay khi Winlator ẩn màn loading container và chuyển sang màn hình đen nạp UE5/shader (`XServerDisplayActivity.lambda$setupUI$15()` → `DgrLoadingOverlay.start(inputControlsView)`).
  - Giao diện hộp bo góc bán trong suốt ở chính giữa màn hình, đồng bộ viền với nút `ẨN`, gồm vòng xoay mượt + dòng chữ **"Chờ xíu, load khúc này hơi lâu..."** + dòng phụ đếm giây **"Đang nạp dữ liệu & shader (Xs) — không phải bị đơ đâu nhé"**.
  - Không chặn cảm ứng (`touch-through`), tự động mờ dần và biến mất (`450ms`) ngay khi game vào màn hình chính (`WinHandler` nhận gói `0x7e` `free=1` từ `version.dll`) hoặc tối đa 45 giây, **0% CPU sau khi ẩn**.
- **Tự động kiểm tra bản cập nhật mới từ GitHub Releases (`DgrUpdateChecker.java`)**:
  - Chạy nền qua `https://api.github.com/repos/Haicu256/drunken-goddess-reflux-ludashi-android/releases/latest` (timeout `3 giây`), không cần thêm quyền mới, bỏ qua hoàn toàn im lặng nếu mất mạng hoặc đã là bản mới nhất.
  - Khi có tag mới hơn `versionName` đang cài: hiện hộp thoại tiếng Việt kèm tóm tắt thay đổi và 3 nút **Tải cập nhật** (mở thẳng link APK cài đè giữ save), **Để sau**, và **Bỏ qua bản này**.
- **Cấu hình mặc định nhẹ, mát khi cài mới (`GameUserSettings.ini`)**:
  - Tự tạo sẵn `GameUserSettings.ini` (khi chưa tồn tại, vẫn ghi được) với **Đồ họa Thấp** (`sg.*=0`, giữ `sg.EffectsQuality=3` để hiệu ứng vòng ma pháp không mất), **giới hạn 30 FPS** (`FrameRateLimit=30.000000`), **độ phân giải render 854×480** (`BorderlessRenderResolution=(X=854,Y=480)`, `sg.ResolutionQuality=66.6667023`, `bBacchusDefaultsApplied=True`).
  - Người dùng máy mạnh vẫn vào Cài đặt trong game nâng lên Cao / 60 FPS / 1280×720 bình thường.

### Xác minh phát hành (Verification)
- **APK**: `DrunkenGoddessReflux-Ludashi-AllInOne.apk` (`1,726,921,999 bytes`)
- **SHA-256**: `b4b488d6502b73318bb58d7b74efb602722cadd9c818af2c9697717933ddc6d5`
- **Chữ ký**: `apksigner verify --min-sdk-version 21` → `v1=true`, `v2=true`, `v3=true` (`Number of signers: 1`).
- **Kiểm thử**: 11/11 unit test so sánh phiên bản + test API GitHub thực tế + cài đè & chụp ảnh kiểm chứng trực tiếp trên vivo iQOO Z9 CN (`V2361A`).

---

## v5.0.1 (`versionCode=65`) — 2026-12-17

### Sửa lỗi (Fixes)
- **Fix crash mở lạnh `MainActivity` (~50% xác suất)**: Bọc `SteamLibrary.getArtworkVersion()` trong `try/catch (IllegalStateException)` trả về `0` khi đọc Compose Snapshot chưa sẵn sàng.
- **Fix video xanh lè & 1.300+ lỗi DXVK/phút (`OpenSharedResourceGeneric` / `SHARED_KEYEDMUTEX`)**:
  - Vá 2×6 byte trong `PUKEY_GODDESS_SHOT_TRICK-Win64-Shipping.exe` tại `0x546560e` (H.264) và `0x546616e` (H.265): `0f 84 9e 06 00 00` → `e9 9f 06 00 00 90` (nhảy thẳng vào nhánh `bIsSoftwareDecoder = true` tại `0x5465cb2` / `0x5466812`, giữ nguyên `IMFAttributes::Release()`).
  - Tích hợp `patchExeVideoDecoder()` vào `DrunkenGoddessBootstrap.java` để tự vá luôn cho người dùng nâng cấp cài đè từ bản cũ.
- **Fix lỗi "APK thiếu chứng chỉ nhà phát triển" trên nhiều máy OEM**: Ký APK đầy đủ 3 lược đồ **v1 + v2 + v3** (`apksigner verify --min-sdk-version 21`: `v1=true, v2=true, v3=true`).
- **Fix lỗi báo `Shutdown` trên máy GPU không tương thích Turnip 27.0.0**: Thêm `resolveDriverConfig()` gọi `AdrenotoolsManager.extractDriverFromResources("turnip27.0.0")` và `GPUInformation.isDriverSupported("turnip27.0.0", ctx)` → tự động chuyển về `System` nếu máy không hỗ trợ.
- **Fix nhận diện Game Space**: Đổi Package ID sang `com.drunkengoddess.reflux` và gắn `android:appCategory="game"`, `android:isGame="true"`.
- **Fix cảm ứng & xoay camera**: Đồng bộ trạng thái con trỏ tự do / khóa chuột giữa game (`version.dll`) và `TouchpadView`; sửa lỗi nhấn thả nhanh bị hiểu nhầm giữ lâu và lỗi nhảy lệch camera khi nhấp.

### Nâng cấp & Tính năng mới (Features & Improvements)
- **Nâng cấp DXVK `2.3.1` → `2.7.1`**: Tích hợp `doitsujin/dxvk` v2.7.1 (`d3d11.dll = 4,452,366 B`, `dxgi.dll = 2,953,230 B`), bật `dxvk.enableMemoryDefrag=True`, đồng bộ `dxgi.maxDeviceMemory=1536` và `dxgi.maxSharedMemory=1024`.
- **Luôn hiện D-Pad + Thêm nút `ẨN` / `HIỆN` phím ảo**:
  - Bỏ auto-hide D-Pad trong `ControlElement.smali` & `WinHandler.smali`; giữ hitbox hình chữ thập (`width * 22 / 100`) ở vị trí cầm tay thoải mái (`x=0.13, y=0.72, scale=1.15`).
  - Thêm `DgrControlsToggle` vẽ nút `ẨN` / `HIỆN` ở góc trên bên trái (`InputControlsView.smali`), tự nhả mọi phím đang giữ khi chuyển sang `ẨN`.
- **Tích hợp Việt hóa không ghi đè ngôn ngữ gốc (`version.dll` v3 `.vi2`)**:
  - Thêm lựa chọn `"Tiếng Việt"` (`vi`) riêng biệt trong cài đặt ngôn ngữ, mặc định chọn Tiếng Việt khi cài mới, giữ nguyên toàn bộ ngôn ngữ gốc.
- **Tối ưu RAM & hiệu năng giữ trải nghiệm gốc 100%**:
  - Chặn `tabtip.exe` qua `WINEDLLOVERRIDES=version=n,b;tabtip.exe=d` (giảm ~52 MB RAM).
  - Thêm `gc.TimeBetweenPurgingPendingKillObjects=30` cùng `gc.AllowParallelGC=False` vào `Engine.ini` (read-only).
  - Dọn bỏ các biến môi trường Zink không dùng.
- **Cài đè nâng cấp an toàn**: Bump `versionCode=65`, `versionName=5.0.1`, tự động migration container (`dgr_ludashi_mem_opt_ver=3`), `controls-5.icp` (`dgr_ludashi_controls_ver=3`), `version.dll` (`dgr_vi_dll_ver=3`), `Engine.ini` (`dgr_ludashi_ini_ver=2`) mà không đụng vào thư mục save.

### Kiểm chứng phát hành (Verification)
- **APK**: `DrunkenGoddessReflux-Ludashi-AllInOne.apk` (`1,726,909,711 bytes`)
- **SHA-256**: `8a40d44c11838d854d2cbfadcf411cca23482df6229ab98425a2c54b9655a0d7`
- **Thử nghiệm thực tế**: 24 phút chơi liên tục trên vivo iQOO Z9 CN (Snapdragon 7 Gen 3 / Adreno 720) — 0 crash, 0 lỗi DXVK/MFPlat (>639 lượt giải mã video), RAM `1217–1390 MB` không leak, `12 /dmabuf` cố định, pin `37.4°C → 38.3°C`.
