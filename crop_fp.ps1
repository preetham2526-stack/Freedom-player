Add-Type -AssemblyName System.Drawing
$img = [System.Drawing.Image]::FromFile((Get-Item 'tools/screenshots/live_fp_portrait_controls.png').FullName)
Write-Output "Image loaded: $($img.Width)x$($img.Height)"

function Crop-Image($x, $y, $w, $h, $outName) {
    $bmp = New-Object System.Drawing.Bitmap $w, $h
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    $srcRect = New-Object System.Drawing.Rectangle $x, $y, $w, $h
    $destRect = New-Object System.Drawing.Rectangle 0, 0, $w, $h
    $g.DrawImage($img, $destRect, $srcRect, [System.Drawing.GraphicsUnit]::Pixel)
    $bmp.Save($outName, [System.Drawing.Imaging.ImageFormat]::Png)
    $g.Dispose()
    $bmp.Dispose()
    Write-Output "Saved $outName"
}

Crop-Image 0 88 1080 608 'fp_cur_video_window.png'
Crop-Image 0 88 1080 150 'fp_cur_top_bar.png'
Crop-Image 0 250 1080 260 'fp_cur_center.png'
Crop-Image 0 550 1080 150 'fp_cur_bottom.png'
Crop-Image 0 680 1080 35 'fp_cur_scrubber.png'
$img.Dispose()

