# Kids OS Manual Demo & Verification Checklist

Use this checklist alongside `./scripts/test_os.sh` when demonstrating Kids OS on the emulator (or Cuttlefish).

---

## 1. Boot & OS Branding
- [ ] Run `./scripts/run_os.sh`.
- [ ] Observe the **Kids OS** boot animation (4-color `K I D S` tiles + animated dots).
- [ ] Confirm `adb shell getprop sys.boot_completed` returns `1`.
- [ ] Confirm `adb shell getprop ro.product.model` returns `Kids OS`.
- [ ] Confirm `adb shell getprop ro.build.display.id` returns `KidsOS 1.0`.

## 2. Sole Home App & System Privileges
- [ ] Device boots directly into **Kids UI Launcher** with no "Select Home App" chooser.
- [ ] Confirm `Launcher3` is absent (`adb shell pm list packages | grep -i launcher3` returns empty).
- [ ] Confirm `Settings` is not displayed in the child home grid and cannot be opened via notification shade.
- [ ] Confirm `adb shell pm uninstall com.kidsos.launcher` fails (system priv-app protection).
- [ ] Press Hardware Home / Back buttons: child remains locked inside Kids OS.

## 3. Curated Offline Learning Tiles
- [ ] Open **Videos**: open a lesson (e.g., *Exploring the Solar System*), review takeaways, and complete the quick quiz.
- [ ] Open **Games**: play *Math Rocket Sprint*, *Animal Memory Flip*, or *Number Pattern Detective*.
- [ ] Open **Library**: read through multi-page stories (*The Curious Little Owl*).
- [ ] Open **My Tasks**: verify pre-seeded school assignments appear with deadlines and status badges.

## 4. Approved Apps & Parent Panel (PIN-Protected)
- [ ] On the home screen, confirm default approved apps (**Camera**, **Calculator**) appear alongside the 4 learning tiles.
- [ ] Tap **Parent**: on first run, create a 4–12 digit Parent PIN (e.g., `2468`) and confirm it.
- [ ] Toggle **Videos** off -> return Home -> confirm **Videos** tile is hidden; toggle back on -> tile returns.
- [ ] Toggle an installed app in **Approved Apps** -> verify it appears/disappears on Home.
- [ ] Tap **Unlock Settings** -> confirm Android Settings opens for 5-minute maintenance window, then re-locks.

## 5. Screen-Time Limit Lock
- [ ] In **Parent**, set **Daily Screen-Time Limit** to `1` minute and return Home.
- [ ] Keep screen active for 60 seconds (or wait for `KioskMonitorService` foreground counter).
- [ ] Confirm **"Time's Up!"** full-screen lock appears and Back/Home cannot dismiss it.
- [ ] Tap **Parent PIN Unlock**, enter Parent PIN -> verify `+15 minutes` bonus is granted and Home unlocks.

## 6. Teacher Module & Overdue Assignment Auto-Lock
- [ ] Tap **Teacher** on Home and set a separate Teacher PIN (e.g., `1357`).
- [ ] Tap **+ Task**, create an assignment with deadline **Already Overdue (-5 min, demo/test)**, and tap **Publish**.
- [ ] Return Home:
  - [ ] Red **Overdue Assignment Lock Active** banner appears.
  - [ ] Lockable approved apps (**Camera**, **Calculator**) show lock badges; tapping them displays the overdue lock prompt.
  - [ ] All 4 learning tiles (**Videos**, **Games**, **Library**, **My Tasks**) remain usable.
- [ ] Open **My Tasks**, tap **Mark Submitted** on the overdue task -> return Home -> confirm lockable apps **stay locked** until teacher accepts.
- [ ] Open **Teacher**, enter Teacher PIN:
  - [ ] Tap **Request Correction** on the submission -> enter feedback -> confirm student sees `CORRECTION NEEDED` and apps stay locked.
  - [ ] Student re-submits -> Teacher taps **Accept**.
- [ ] Return Home: confirm overdue banner disappears and **Camera** / **Calculator** open normally again.
