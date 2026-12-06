# Device Benchmark Profiles (Physical Ground Truth)

Empirical display diagnostics extracted via direct ADB hardware queries (`wm size`, `wm density`, `dumpsys display`, `dumpsys window`) from physical benchmark test devices.

---

## Profile 1: Samsung Galaxy S20 FE 5G (Phone 1)
* **Model**: `SM-G781B` (Samsung Electronics)
* **Android OS**: Android 13 (API Level 33, One UI 5.1)
* **Physical Resolution**: `1080 × 2400` pixels
* **Aspect Ratio**: **`20 : 9`** (`2.22 : 1` ultrawide)
* **Display Density**: `480 dpi` (Scale Factor: **3.0×**)
* **Landscape Physical Dimensions**:
  * Physical Width: $2400 / 3.0 = \mathbf{800.0\,dp}$
  * Physical Height: $1080 / 3.0 = \mathbf{360.0\,dp}$
* **Camera Cutout (Hole Punch)**:
  * Top portrait inset: `88px` = **`29.3 dp`**
  * Sits on physical Left edge in landscape (`ROTATION_90`)
* **Navigation Bar**:
  * Mode: 3-Button Navigation (`settings get secure navigation_mode = 0`)
  * Height / Thickness: `144px` = **`48.0 dp`**
  * Sits on physical Right edge in landscape (`ROTATION_90`)
* **Window Insets (`MainActivityBow`)**:
  * `mBounds = Rect(0, 0 - 1080, 2400)`
  * `mAppBounds = Rect(0, 88 - 1080, 2256)`
  * `mContentInsets = [0, 88][0, 144]`

---

## Profile 2: Asus ZenFone Max Pro M1 (Phone 2)
* **Model**: `ASUS_X00TD` (AsusTek Computer Inc.)
* **Android OS**: Android 9.0 Pie (API Level 28)
* **Physical Resolution**: `1080 × 2160` pixels
* **Aspect Ratio**: **`18 : 9`** (`2.00 : 1` standard wide)
* **Display Density**: `480 dpi` (Scale Factor: **3.0×**)
* **Landscape Physical Dimensions**:
  * Physical Width: $2160 / 3.0 = \mathbf{720.0\,dp}$ (80dp narrower than Phone 1)
  * Physical Height: $1080 / 3.0 = \mathbf{360.0\,dp}$ (Identical to Phone 1)
* **Camera Cutout**:
  * **None** (Classic physical symmetric bezels; zero notch/hole punch)
* **Navigation Bar**:
  * Mode: 3-Button Navigation (standard Android 9 software keys)
  * Height / Thickness: `132px` = **`44.0 dp`**
  * Sits on physical Right edge in landscape
* **Status Bar Inset**:
  * Top portrait inset: `81px` = **`27.0 dp`**
* **Window Insets (`MainActivityBow`)**:
  * `mBounds = Rect(0, 0 - 1080, 2160)`
  * `mAppBounds = Rect(0, 0 - 1080, 2028)`
  * `mContentInsets = [0, 81][0, 132]`

---

## Profile 3: OPPO Reno 10x Zoom (Phone 3)
* **Model**: `CPH1919` (Guangdong OPPO Mobile Telecommunications Corp., Ltd.)
* **Android OS**: Android 12 (API Level 31, ColorOS 12.1)
* **Physical Resolution**: `1080 × 2340` pixels
* **Aspect Ratio**: **`19.5 : 9`** (`2.167 : 1` modern tall)
* **Display Density**: `480 dpi` (Scale Factor: **3.0×**)
* **Landscape Physical Dimensions**:
  * Physical Width: $2340 / 3.0 = \mathbf{780.0\,dp}$ (between Phone 1's 800dp and Phone 2's 720dp)
  * Physical Height: $1080 / 3.0 = \mathbf{360.0\,dp}$ (Identical to Phone 1 & Phone 2!)
* **Camera Cutout**:
  * **None** (Motorized pivot-rising "shark-fin" pop-up camera; true edge-to-edge uninterrupted panoramic display)
* **Navigation Bar**:
  * Mode: 3-Button Navigation (`settings get secure navigation_mode = 0`)
  * Height / Thickness: `132px` = **`44.0 dp`**
  * Sits on physical Right edge in landscape (`ROTATION_90`)
* **Status Bar Inset**:
  * Top portrait inset: `96px` = **`32.0 dp`**
* **Window Insets (`MainActivityBow`)**:
  * `mBounds = Rect(0, 0 - 1080, 2340)`
  * `mAppBounds = Rect(0, 0 - 1080, 2208)`
  * `mContentInsets = [0, 96][0, 132]`

---

## Profile 4: Google Pixel 3 XL (Phone 4 - Deep Bathtub Cutout)
* **Model**: `crosshatch` (Google LLC)
* **Android OS**: Android 12 (API Level 31)
* **Physical Resolution**: `1440 × 2960` pixels
* **Aspect Ratio**: **`18.5 : 9`** (`2.055 : 1` elongated standard)
* **Display Density**: `560 dpi` (Scale Factor: **3.5×**)
* **Landscape Physical Dimensions**:
  * Physical Width: $2960 / 3.5 = \mathbf{845.7\,dp}$
  * Physical Height: $1440 / 3.5 = \mathbf{411.4\,dp}$ (notice: taller than 360dp!)
* **Camera Cutout (Deep Bathtub Notch)**:
  * Widest and deepest notch in Android commercial history: `168px` = **`48.0 dp` deep**, width `196dp`.
  * Sits on physical Left edge in landscape (`ROTATION_90`), creating a massive 48dp obstruction into the left margin.
* **Navigation Bar**:
  * Gesture Nav: `24dp` bottom / side inset.
  * 3-Button Nav: `168px` = **`48.0 dp`** right inset in landscape.
* **Window Insets (`MainActivityBow`)**:
  * `mBounds = Rect(0, 0 - 1440, 2960)`
  * `mAppBounds = Rect(0, 168 - 1440, 2792)`
  * `displayCutout.safeInsets = [168, 0, 0, 0]` (portrait top) -> `[0, 168, 0, 0]` (landscape left).

---

## Profile 5: Samsung Galaxy Tab S9 Ultra (Tablet 1 - Flagship 16:10 Landscape Notch)
* **Model**: `SM-X910` (Samsung Electronics)
* **Android OS**: Android 14 (API Level 34, One UI 6.1)
* **Physical Resolution**: `2960 × 1848` pixels (Native Landscape orientation by default)
* **Aspect Ratio**: **`16 : 10`** (`1.60 : 1` wide tablet standard)
* **Display Density**: `240 dpi` (Scale Factor: **1.5×**, `hdpi`)
* **Landscape Physical Dimensions**:
  * Physical Width: $2960 / 1.5 = \mathbf{1973.3\,dp}$ (over 2.4× wider than phones!)
  * Physical Height: $1848 / 1.5 = \mathbf{1232.0\,dp}$ (over 3.4× taller than phones!)
* **Camera Cutout (Landscape Long-Edge Notch)**:
  * Location: Centered on the **top long edge** in native landscape (designed for landscape video calling).
  * Notch dimensions: `32px` = **`21.3 dp` deep**, width `110dp` in `TopCenter`.
  * Crucial difference from phones: On phones, cutouts are on the short edges (left/right in landscape). On this tablet, the cutout is on the **TOP edge in landscape**.
* **Navigation Bar & Taskbar**:
  * Samsung DeX / One UI Tablet Taskbar: bottom inset `48dp` to `56dp`.
  * Gesture Nav: thin bottom bar `16dp`.
* **Window Insets (`MainActivityBow`)**:
  * `mBounds = Rect(0, 0 - 2960, 1848)`
  * `displayCutout.safeInsets = [0, 32, 0, 0]` (top inset in landscape).

---

## Key Universal Design Learnings

1. **Vertical Physical Height Variations**:
   * Standard 1080p phones (Phones 1, 2, 3) all share `1080px` physical height and `480 dpi` (3.0× density) -> exact physical landscape height of **`360.0 dp`**.
   * Quad-HD+ phones (Pixel 3 XL) have `1440px` and `560 dpi` (3.5×) -> landscape height of **`411.4 dp`**.
   * Tablets (Tab S9 Ultra) have an immense landscape height of **`1232.0 dp`**.
   * **Rule**: Hardcoded dp heights or vertical assumptions will break tablet ergonomics and scale awkwardly on 1440p devices.
2. **Horizontal Span Variance (720dp to 1973dp)**:
   * Phone 2 (18:9) = `720 dp`
   * Phone 3 (19.5:9) = `780 dp`
   * Phone 1 (20:9) = `800 dp`
   * Pixel 3 XL (18.5:9) = `845.7 dp`
   * Tablet (16:10) = `1973.3 dp`
   * **Rule**: Layout tokens must never rely on fixed hardcoded horizontal offsets; spacers and barriers must use normalized percentages (`barrierPercent`, `spacerPercent`) or bounded layout weights (`weight(1f)`) to adapt across all aspect ratios.
3. **Cutout Geometry & Location Divergence**:
   * **Short-edge Cutouts (Phones)**: Hole-punch (Phone 1) or Bathtub notch (Pixel 3 XL) sits on Left or Right edge in landscape. Requires dynamic horizontal side clearance via `rememberLandscapeEdgeClearance()`.
   * **Bezel / Pop-up Phones (Phone 2 & Phone 3)**: Zero cutout inset. Full edge-to-edge canvas with zero camera occlusion.
   * **Long-edge Cutouts (Tablets)**: Tab S9 Ultra places the notch on the **TOP** edge in landscape. If the top header ignores `WindowInsets.displayCutout.asPaddingValues().calculateTopPadding()`, the top center header elements (e.g. video title or center status) will intersect the camera notch!
4. **Android 9 vs Android 13/14 Inset Quirk**:
   * On Android 9 (API 28), `LocalConfiguration.current.screenHeightDp` subtracts the status bar (81px = 27dp), falsely reporting `333 dp` instead of the physical `360 dp`.
   * On Android 13/14 (API 33/34), modern insets allow true edge-to-edge windowing.
   * **Rule**: Parametric contrast scrims and OSD geometry must resolve against the true display geometry (`StudioDeviceGeometry.physicalHeightDp` or `BoxWithConstraints.maxHeight`), never against raw `Configuration.screenHeightDp`.

