# Drunken Goddess Reflux — Android All-in-One (Winlator Ludashi v5.0.2)

Bản đóng gói **All-in-One APK** dành cho Android chạy **Drunken Goddess Reflux** (`PUKEY_GODDESS_SHOT_TRICK-Win64-Shipping.exe`) trên nền **Winlator Ludashi (Bionic / FEXCore 2611 / Proton 11.0-7 ARM64EC / DXVK 2.7.1 / Turnip 27.0.0)**, tích hợp sẵn **Việt hóa chọn ngôn ngữ riêng**, **bộ phím ảo + nút ẨN/HIỆN**, tự động cấp quyền và giải nén mod-friendly vào bộ nhớ ngoài.

> **Tải APK mới nhất:** [Releases v5.0.2](https://github.com/Haicu256/drunken-goddess-reflux-ludashi-android/releases/tag/v5.0.2)
> - Package ID: `com.drunkengoddess.reflux` (`versionCode=66`, `versionName=5.0.2`)
> - File: `DrunkenGoddessReflux-Ludashi-AllInOne.apk` (`1,726,921,999 bytes` / `1.61 GiB`)
> - SHA-256: `b4b488d6502b73318bb58d7b74efb602722cadd9c818af2c9697717933ddc6d5`
> - Chữ ký APK: **v1 + v2 + v3** (tương thích rộng các hãng OEM Android 9–15)

---

## 1. Tính năng nổi bật

- **Cài 1 file duy nhất, mở là chơi (All-in-One Mod-Friendly)**:
  - Lần đầu mở app sẽ tự xin quyền truy cập bộ nhớ (`MANAGE_EXTERNAL_STORAGE`) và tự giải nén dữ liệu game ra `/sdcard/Games/DrunkenGoddessReflux/` (cần tối thiểu `1.45 GB` trống).
  - Người chơi có thể dễ dàng cài thêm mod trực tiếp vào `/sdcard/Games/DrunkenGoddessReflux/`.
  - Tự động tạo container, shortcut, cấu hình DXVK/Turnip/FEXCore và vào thẳng game.
- **Việt hóa không ghi đè ngôn ngữ gốc (`.vi2` patch trong `version.dll`)**:
  - Thêm mục **"Tiếng Việt"** (`vi`) riêng trong phần chọn ngôn ngữ của game mà **không thay thế** tiếng Anh/Nhật/Trung gốc.
  - Mặc định khi vào game lần đầu sẽ tự chọn **Tiếng Việt**; người chơi có thể chuyển qua lại ngôn ngữ khác bất cứ lúc nào.
- **Tương thích mọi máy Snapdragon được Ludashi hỗ trợ**:
  - Mặc định tự trích xuất và kiểm tra `GPUInformation.isDriverSupported("turnip27.0.0", ctx)`; nếu thiết bị/GPU không hỗ trợ Turnip 27.0.0 sẽ **tự động hạ về driver Vulkan hệ thống (`System`)** thay vì treo/báo `Shutdown`.
  - Nhận diện tự động Android Game Space (`android:appCategory="game"`, `android:isGame="true"`).
- **Thông báo màn hình đen khi khởi động, Tự báo cập nhật GitHub & Cấu hình nhẹ mặc định (`v5.0.2`)**:
  - Tự hiển thị hộp thông báo kèm vòng xoay & bộ đếm giây (`"Chờ xíu, load khúc này hơi lâu..."`) trong lúc màn hình đen nạp UE5/shader để người mới không tưởng bị đơ; tự mờ ẩn khi game hiện hình (`0%` CPU sau khi ẩn).
  - Tự kiểm tra GitHub Release mới khi mở app (chạy nền, mất mạng tự bỏ qua im lặng) và hiện hộp thoại tải APK cài đè giữ nguyên save.
  - Mặc định khi cài mới đặt sẵn **Đồ họa Thấp + 30 FPS + Độ phân giải 854×480** (`GameUserSettings.ini` có thể chỉnh lại trong Cài đặt game bất cứ lúc nào) giúp máy tầm trung vào là mượt, mát ngay.
- **Điều khiển tối ưu cho màn hình cảm ứng**:
  - **D-Pad luôn hiển thị** ở góc dưới bên trái (`x=0.13, y=0.72, scale=1.15`) với **hitbox hình chữ thập** (`arm = 22%` chiều rộng) để không che/dính thao tác bấm các lá bài ở góc.
  - **Nút `ẨN` / `HIỆN`** ở góc trên bên trái màn hình (nằm gọn trong viền đen, không đè nút `[≡ ESC]`) cho phép ẩn/hiện toàn bộ phím ảo chỉ bằng 1 chạm.
  - **Cụm phím phải**: `OK` (`Space`), `BACK` (`Tab`), `Q`, `E`, `MENU` (`Esc`).
  - **Cơ chế chuột thông minh theo trạng thái con trỏ thời gian thực**:
    - Khi con trỏ tự do (menu, chọn bài, giao diện): chạm tới đâu con trỏ nhảy tới đó + nhấn/nhả nhạy, không bị hiểu nhầm thành giữ lâu hay kéo lệch camera.
    - Khi ở góc nhìn 3D (khóa chuột): vuốt xoay camera mượt như bản Winlator gốc.

---

## 2. Toàn bộ các chỉnh sửa kỹ thuật đã áp dụng

### A. Sửa lỗi hệ thống & tương thích tầng thấp
1. **Sửa lỗi văng 50% khi mở lạnh (`MainActivity` Compose Snapshot crash)**:
   - Bọc `SteamLibrary.getArtworkVersion()` (`SteamLibrary.smali`) trong `try/catch (IllegalStateException)` trả về `0` khi `MutableIntState.getIntValue()` đọc snapshot chưa sẵn sàng ở lần khởi chạy lạnh.
2. **Vá bộ giải mã video UE5 Electra (sửa video xanh lè & loại bỏ 1.300+ lỗi DXVK/phút)**:
   - Nguyên nhân gốc: Wine `mfplat` báo `MF_SA_D3D11_AWARE`, nhưng DXVK không hỗ trợ `D3D11Device::OpenSharedResourceGeneric` với `SHARED_KEYEDMUTEX`, gây lỗi hàng loạt và video nền bị xanh.
   - Bản vá nhị phân 2×6 byte trong `PUKEY_GODDESS_SHOT_TRICK-Win64-Shipping.exe` (tự động áp dụng cả khi nâng cấp qua `DrunkenGoddessBootstrap.patchExeVideoDecoder()`):
     - H.264 offset `0x546560e` (VA `0x14546600e`): `0f 84 9e 06 00 00` (`je 0x5465cb2`) → `e9 9f 06 00 00 90` (`jmp 0x5465cb2; nop`)
     - H.265 offset `0x546616e`: `0f 84 9e 06 00 00` (`je 0x5466812`) → `e9 9f 06 00 00 90` (`jmp 0x5466812; nop`)
   - Đích nhảy (`0x5465cb2` / `0x5466812`) thiết lập `mov byte ptr [rdi+0x14], 1` (`bIsSoftwareDecoder = true`), giải phóng sạch `IMFAttributes::Release()`, chuyển luồng xuất khung sang `SetupOutputTextureSampleFromBuffer()` (CPU buffer upload) — **0 lỗi DXVK, video hiển thị đủ màu**.
3. **Nâng cấp DXVK `2.3.1` → `2.7.1`**:
   - Đóng gói lại `assets/dxwrapper/dxvk-2.3.1.tzst` bằng bản chính thức **doitsujin/dxvk v2.7.1** (`x64 → system32/`, `x32 → syswow64/`, `d3d11.dll = 4,452,366 bytes`, `dxgi.dll = 2,953,230 bytes`).
   - Bật chống phân mảnh VRAM: `DXVK_CONFIG=dxgi.maxDeviceMemory=1536;dxgi.maxSharedMemory=1024;dxvk.enableMemoryDefrag=True` đồng bộ với `maxDeviceMemory=1536` của Turnip.
4. **Sửa lỗi "APK thiếu chứng chỉ nhà phát triển" trên nhiều máy OEM**:
   - Đổi Package ID sang `com.drunkengoddess.reflux` (tách khỏi `com.ludashi.benchmark`), tăng `versionCode=65`, `versionName=5.0.1`.
   - Ký đầy đủ cả 3 chuẩn **`--v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true`** (xác minh bằng `apksigner verify --verbose --min-sdk-version 21`).
5. **Tự động fallback driver GPU (`Shutdown` fix trên máy không hỗ trợ Turnip 27.0.0)**:
   - Trong `DrunkenGoddessBootstrap.resolveDriverConfig()`, tự gọi `AdrenotoolsManager.extractDriverFromResources("turnip27.0.0")` và kiểm tra `GPUInformation.isDriverSupported("turnip27.0.0", ctx)`. Nếu không hỗ trợ thì chuyển sang `version=System`.

### B. Tối ưu RAM, CPU & trải nghiệm gốc 100%
- **Tắt tiến trình bàn phím ảo dư thừa `tabtip.exe` (tiết kiệm ~52 MB RAM)**:
  - Thêm `tabtip.exe=d` vào `WINEDLLOVERRIDES=version=n,b;tabtip.exe=d`.
  - Giữ `startupSelection=1` (nhẹ hơn `startupSelection=2` vì tránh chạy `plugplay.exe`).
- **Tối ưu Garbage Collection UE5 (`Engine.ini` đặt chỉ đọc)**:
  - `gc.AllowParallelGC=False` (tránh crash/race GC dưới lớp dịch FEXCore).
  - `gc.TimeBetweenPurgingPendingKillObjects=30` (dọn đối tượng rác mỗi 30 giây thay vì 60 giây mặc định, giữ trải nghiệm hình ảnh gốc 100%).
- **Loại bỏ biến môi trường Zink chết** không có tác dụng trên DXVK/Turnip, giữ `WINEESYNC=1`, `TU_DEBUG=noconform,nolrzfc`, `MESA_SHADER_CACHE_DISABLE=false`, `MESA_SHADER_CACHE_MAX_SIZE=512MB`.
- **Tắt log debug mặc định** (`enable_wine_debug=false`, `save_logs_to_file=false`) để tránh tốn CPU và dung lượng bộ nhớ.

### C. Việt hóa & Điều khiển
- **`src/vi_patch/build_vi2_dll.py` → `dgr_version_vi2.dll` (`version.dll`)**:
  - Chèn section `.vi2` (RVA `0xC4000`) vào `version.dll` để thêm ngôn ngữ `"Tiếng Việt"` (`vi`) không phá ngôn ngữ gốc + cầu nối trạng thái con trỏ thời gian thực cho `WinHandler`/`TouchpadView`.
- **`src/java/com/winlator/cmod/DgrControlsToggle.java` + `InputControlsView.smali`**:
  - Vẽ và xử lý chạm nút `ẨN` / `HIỆN` góc trên bên trái; khi chuyển sang `ẨN` tự nhả toàn bộ phím đang giữ để không kẹt phím.
- **`ControlElement.smali` + `WinHandler.smali` + `config/controls-5.icp`**:
  - Bỏ cơ chế tự ẩn D-Pad để người dùng luôn thấy phím di chuyển; thu gọn hitbox D-Pad theo hình chữ thập (`width * 22 / 100`).
- **`TouchpadView.smali`**:
  - Phân tách chế độ con trỏ tự do (nhảy trực tiếp tới vị trí chạm + xử lý tap click không dính giữ lâu) và chế độ xoay camera 3D tương đối.

---

## 3. Kết quả kiểm chứng thực tế trên máy thật

Thiết bị đo: **vivo iQOO Z9 CN (`V2361A`, Snapdragon 7 Gen 3 / Adreno 720, Android 15)** — chạy liên tục **24 phút** (giám sát sâu 21 mẫu liên tiếp trong 9 phút 10 giây, đo bằng `/proc/<pid>/smaps_rollup`, `fd`, `maps`, `kgsl-3d0`, `dmesg`, `logcat -b crash`, Wine/DXVK/MFPlat stderr):

| Hạng mục | Kết quả đo thực tế |
|---|---|
| Crash / OOM / LMKD / GPU Fault (`dmesg` + `logcat -b crash`) | **0 lỗi** |
| Lỗi DXVK / MFPlat / GStreamer (giải mã >639 lượt video) | **0 lỗi** |
| RAM game (`PSS + Swap`) suốt 24 phút | `1217 – 1390 MB` (kết thúc `1340 MB`, **0 MB rò rỉ**) |
| Tổng RAM toàn app (10 tiến trình) | `1538 – 1775 MB` (`MemAvailable` còn `1582 – 1846 MB`) |
| DMA-BUF & File Descriptors | `12 /dmabuf` cố định, `645 – 666 / 32768` FD (**0 leak**) |
| GPU Adreno 720 & Nhiệt độ pin | `55.8% – 75.8%` @ `515–975 MHz`, pin `37.4°C → 38.3°C` |
| Xác minh chữ ký APK (`apksigner`) | `v1=true`, `v2=true`, `v3=true` |

---

## 4. Hướng dẫn cài đặt, nâng cấp & sao lưu Save

### Cài mới
1. Tải `DrunkenGoddessReflux-Ludashi-AllInOne.apk` từ trang [Releases](https://github.com/Haicu256/drunken-goddess-reflux-ludashi-android/releases).
2. Cài APK như bình thường (Android 9+ / khuyến nghị máy **Snapdragon**, trống tối thiểu `3.5 GB` khi cài + giải nén).
3. Mở app → bấm **Cấp quyền ngay** (All Files Access) → quay lại app chờ giải nén (~1.1 GB, chỉ làm 1 lần) → game tự chạy.

### Nâng cấp từ bản cũ (`com.drunkengoddess.reflux`)
- Có thể **cài đè trực tiếp** (`versionCode=65`). App sẽ tự giữ nguyên save cũ, tự cập nhật container/DXVK 2.7.1, tự vá bộ giải mã video trên file `.exe` hiện có và tự cập nhật `controls-5.icp` + `version.dll`.
- *Lưu ý:* Nếu trước đó bạn dùng bản có Package ID khác (như `com.ludashi.benchmark`), hãy sao lưu file save trước khi chuyển sang bản này.

### Đường dẫn Save & Mod
- **Thư mục game (cài mod):** `/sdcard/Games/DrunkenGoddessReflux/`
- **Đường dẫn Save thực tế bên trong Wine prefix:**
  ```text
  /data/data/com.drunkengoddess.reflux/files/imagefs/home/xuser-1/.wine/drive_c/users/xuser/AppData/LocalLow/AllianceArts/PUKEY_GODDESS_SHOT_TRICK/
  ├── GameData.sav
  └── SystemData.sav
  ```

---

## 5. Cấu trúc mã nguồn trong repo

- `src/java/com/winlator/cmod/DrunkenGoddessBootstrap.java` — Tự động xin quyền, giải nén `game_data.zip`, cấu hình container, kiểm tra/fallback driver GPU, vá nhị phân Electra, viết `Engine.ini` & cập nhật `controls-5.icp` / `version.dll`.
- `src/java/com/winlator/cmod/DgrControlsToggle.java` — Nút `ẨN` / `HIỆN` toàn bộ phím ảo góc trên bên trái.
- `src/java/com/winlator/cmod/DgrLoadingOverlay.java` — Thông báo màn hình đen lúc khởi động Kiểu 3 (vòng xoay, đếm giây, tự ẩn khi game lên hình).
- `src/java/com/winlator/cmod/DgrUpdateChecker.java` — Bộ kiểm tra bản phát hành mới từ GitHub Releases (`Haicu256/drunken-goddess-reflux-ludashi-android`).
- `src/stubs/` — Các lớp stub Java phục vụ biên dịch độc lập các class bootstrap/toggle sang DEX/Smali.
- `src/vi_patch/build_vi2_dll.py` — Script biên dịch & vá section `.vi2` vào `version.dll` (Tiếng Việt không ghi đè ngôn ngữ gốc + cầu nối trạng thái chuột).
- `config/controls-5.icp` — Cấu hình bố cục phím ảo mặc định (D-Pad, OK, BACK, Q, E, MENU).
- `docs/SMALI_PATCHES.md` — Tài liệu chi tiết từng điểm vá Smali & Manifest trên Winlator Ludashi.
