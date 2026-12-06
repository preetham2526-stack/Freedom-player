Add-Type -AssemblyName System.Drawing

$projectRoot = "c:\Users\cinnamon\Documents\media player project\FreedomPlayer"
$src1 = "C:\Users\cinnamon\Documents\1dm+\1.png"
$src2 = "C:\Users\cinnamon\Documents\1dm+\2.png"

function Save-Resized-Image($srcBitmap, $outPath, $targetWidth, $targetHeight, $contentScale, $isForeground) {
    $dir = [System.IO.Path]::GetDirectoryName($outPath)
    if (-not (Test-Path $dir)) { New-Item -ItemType Directory -Path $dir -Force | Out-Null }

    $dest = New-Object System.Drawing.Bitmap($targetWidth, $targetHeight, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
    $g = [System.Drawing.Graphics]::FromImage($dest)
    $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
    $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::HighQuality
    $g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality
    $g.CompositingQuality = [System.Drawing.Drawing2D.CompositingQuality]::HighQuality

    if ($isForeground) {
        $g.Clear([System.Drawing.Color]::FromArgb(0, 0, 0, 0)) # transparent canvas for adaptive foreground
    } else {
        $g.Clear([System.Drawing.Color]::Black)
    }

    $drawW = [int]($targetWidth * $contentScale)
    $drawH = [int]($targetHeight * $contentScale)
    $drawX = [int](($targetWidth - $drawW) / 2)
    $drawY = [int](($targetHeight - $drawH) / 2)

    $g.DrawImage($srcBitmap, $drawX, $drawY, $drawW, $drawH)
    $g.Dispose()

    $dest.Save($outPath, [System.Drawing.Imaging.ImageFormat]::Png)
    $dest.Dispose()
    Write-Output "Generated: $outPath ($targetWidth x $targetHeight)"
}

$bmp1 = [System.Drawing.Bitmap]::FromFile($src1)
$bmp2 = [System.Drawing.Bitmap]::FromFile($src2)

# 1. In-app preview drawables (512x512) in core-ui/src/main/res/drawable/
Save-Resized-Image $bmp1 "$projectRoot\core-ui\src\main\res\drawable\ic_app_icon_silver_preview.png" 512 512 1.0 $false
Save-Resized-Image $bmp2 "$projectRoot\core-ui\src\main\res\drawable\ic_app_icon_gold_preview.png" 512 512 1.0 $false

# 2. Adaptive icon foregrounds across densities (scale 0.90) in core-ui/src/main/res/drawable-<density>/
# Also save one in drawable/ for fallback
Save-Resized-Image $bmp1 "$projectRoot\core-ui\src\main\res\drawable\ic_launcher_silver_foreground.png" 432 432 0.90 $true
Save-Resized-Image $bmp2 "$projectRoot\core-ui\src\main\res\drawable\ic_launcher_gold_foreground.png" 432 432 0.90 $true

$densities = @(
    @{ Folder = "drawable-mdpi"; Size = 108 },
    @{ Folder = "drawable-hdpi"; Size = 162 },
    @{ Folder = "drawable-xhdpi"; Size = 216 },
    @{ Folder = "drawable-xxhdpi"; Size = 324 },
    @{ Folder = "drawable-xxxhdpi"; Size = 432 }
)

foreach ($d in $densities) {
    Save-Resized-Image $bmp1 "$projectRoot\core-ui\src\main\res\$($d.Folder)\ic_launcher_silver_foreground.png" $d.Size $d.Size 0.90 $true
    Save-Resized-Image $bmp2 "$projectRoot\core-ui\src\main\res\$($d.Folder)\ic_launcher_gold_foreground.png" $d.Size $d.Size 0.90 $true
}

# 3. Legacy mipmap launcher bitmaps across densities in app/src/main/res/mipmap-<density>/
$mipmapDensities = @(
    @{ Folder = "mipmap-mdpi"; Size = 48 },
    @{ Folder = "mipmap-hdpi"; Size = 72 },
    @{ Folder = "mipmap-xhdpi"; Size = 96 },
    @{ Folder = "mipmap-xxhdpi"; Size = 144 },
    @{ Folder = "mipmap-xxxhdpi"; Size = 192 }
)

foreach ($m in $mipmapDensities) {
    Save-Resized-Image $bmp1 "$projectRoot\app\src\main\res\$($m.Folder)\ic_launcher_silver.png" $m.Size $m.Size 1.0 $false
    Save-Resized-Image $bmp2 "$projectRoot\app\src\main\res\$($m.Folder)\ic_launcher_gold.png" $m.Size $m.Size 1.0 $false
}

$bmp1.Dispose()
$bmp2.Dispose()
Write-Output "All asset images generated successfully."
