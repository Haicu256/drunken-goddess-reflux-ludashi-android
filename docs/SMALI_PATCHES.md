# Chi tiết các điểm vá Smali & Manifest trên Winlator Ludashi

Tài liệu này liệt kê toàn bộ các file đã chỉnh sửa trực tiếp trên cây `apktool` của Winlator Ludashi để tạo bản `com.drunkengoddess.reflux` `v5.0.1` (`versionCode=65`).

## 1. `AndroidManifest.xml` & `apktool.yml`
- Đổi `package="com.drunkengoddess.reflux"`, `android:label="Drunken Goddess Reflux"`.
- Thêm quyền `MANAGE_EXTERNAL_STORAGE` (giải nén và đọc game mod-friendly tại `/sdcard/Games/DrunkenGoddessReflux`) và `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`.
- Gắn `android:appCategory="game"` và `android:isGame="true"` để Android / Game Space nhận diện tự động.
- Đặt `versionCode: 66`, `versionName: 5.0.2` trong `apktool.yml` (xóa thư mục `build/` trước khi `apktool b -f` để tránh cache manifest cũ).

## 2. `com/winlator/cmod/steam/SteamLibrary.smali`
- Phương thức `getArtworkVersion()I`: bọc lệnh đọc `artworkRevision.getIntValue()` trong `try/catch (Ljava/lang/IllegalStateException;)` và trả về `0` khi Compose Snapshot chưa khởi tạo xong ở lần mở lạnh.

## 3. `com/winlator/cmod/MainActivity.smali`
- Gọi `DrunkenGoddessBootstrap.ensureOnboardingFlag(this)` để bỏ qua màn hình onboarding mặc định của Winlator.
- Gọi `DrunkenGoddessBootstrap.maybeAutoLaunch(this)` và `DrunkenGoddessBootstrap.onRootFSReady(this)` để tự xin quyền, giải nén `assets/game_data.zip`, tạo/cập nhật container, vá `.exe`, và tự khởi chạy thẳng game.

## 4. `com/winlator/cmod/widget/InputControlsView.smali` + `DgrControlsToggle.java` + `DgrLoadingOverlay.java`
- `onDetachedFromWindow()`: gọi `DgrControlsToggle.reset()` và `DgrLoadingOverlay.reset()`.
- `onDraw(Canvas)`: khi `DgrControlsToggle.isHidden()` là `true`, bỏ qua vẽ tất cả các phần tử điều khiển nhưng vẫn luôn gọi `DgrControlsToggle.drawButton(canvas, width, height)` để vẽ nút `ẨN` / `HIỆN` ở góc trên bên trái; sau đó gọi `DgrLoadingOverlay.draw(canvas, width, height, this)` để vẽ thông báo màn hình đen Kiểu 3 trong lúc game đang nạp.
- `onTouchEvent(MotionEvent)`: gọi `DgrLoadingOverlay.onUserTouchDown()` ở `ACTION_DOWN` (không nuốt chạm), sau đó chuyển sự kiện qua `DgrControlsToggle.handleTouch()`; nếu trả về `2` (vừa ẩn), nhả toàn bộ phím đang nhấn và `invalidate()`; nếu đang ẩn thì không chặn thao tác chạm vào màn hình game bên dưới.

## 4b. `com/winlator/cmod/XServerDisplayActivity.smali` & `DgrUpdateChecker.java`
- `XServerDisplayActivity.lambda$setupUI$15()` (và fallback `XServerDisplayActivity$3.onUpdateWindowContent`): ngay sau `preloaderDialog.closeOnUiThread()`, gọi `DgrLoadingOverlay.start(inputControlsView)` để bật thông báo Kiểu 3 đúng khoảnh khắc màn hình đen xuất hiện.
- `WinHandler.smali`: khi nhận gói `0x7e` trạng thái con trỏ từ `version.dll`, gọi `DgrLoadingOverlay.onCursorState(cursorFree)` để tự mờ ẩn thông báo khi game vào màn hình chính.
- `DrunkenGoddessBootstrap$SetupWorker.run()`: gọi `DgrUpdateChecker.checkAndPrompt(activity, launchTask)` kiểm tra GitHub Releases (`releases/latest`) trước khi khởi chạy `XServerDisplayActivity`.

## 5. `com/winlator/cmod/inputcontrols/ControlElement.smali` & `WinHandler.smali`
- Bỏ cơ chế tự ẩn D-Pad để D-Pad luôn hiển thị ổn định trên mọi máy.
- Thu gọn vùng chạm (hitbox) của D-Pad thành hình chữ thập: `arm = rect.width() * 22 / 100` (`0x16 / 0x64`) — loại bỏ 4 góc thừa giúp bấm lá bài ở góc dưới bên trái không bị dính nhầm D-Pad.
- Giữ cầu nối trạng thái con trỏ tự do / khóa chuột trong `WinHandler` để `TouchpadView` biết chính xác khi nào đang ở UI (con trỏ tự do) hay 3D (xoay camera).

## 6. `com/winlator/cmod/widget/TouchpadView.smali` & `TouchpadView$DelayedTapClick.smali`
- `dgrIsCursorFree()`: kiểm tra trạng thái con trỏ từ game.
- Khi con trỏ tự do: chạm vào màn hình sẽ di chuyển con trỏ tới đúng vị trí ngón tay và gửi sự kiện nhấn/nhả chuẩn (`dgrPendingTap` / `dgrPendingRelease`), tránh lỗi hiểu nhầm thành nhấn giữ.
- Khi con trỏ bị khóa (3D): giữ chuyển động tương đối (relative move) để xoay camera không bị giật về vị trí cũ.

## 7. Assets & Binary Patches
- `assets/dxwrapper/dxvk-2.3.1.tzst`: thay bằng **DXVK v2.7.1** chính thức (`x64 → system32/`, `x32 → syswow64/`).
- `assets/inputcontrols/profiles/controls-5.icp`: bố cục phím mặc định cho *Drunken Goddess Reflux*.
- `assets/dgr_version_vi2.dll`: bản `version.dll` đã vá section `.vi2` (Tiếng Việt + cầu nối con trỏ).
- `PUKEY_GODDESS_SHOT_TRICK-Win64-Shipping.exe`: vá 2×6 byte (`0x546560e` và `0x546616e`) từ `0f 84 9e 06 00 00` sang `e9 9f 06 00 00 90` để ép UE5 Electra dùng nhánh software buffer output (`bIsSoftwareDecoder = true`).
