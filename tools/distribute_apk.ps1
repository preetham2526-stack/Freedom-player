param(
    [Parameter(Mandatory=$true)]
    [int]$DevVersion
)

$src = "FreedomPlayer\app\build\outputs\apk\debug\app-debug.apk"
if (-not (Test-Path $src)) {
    Write-Error "Build artifact not found at $src"
    exit 1
}

$dest1 = "C:\Users\cinnamon\Desktop\FreedomPlayer-dev$DevVersion.apk"
$dest2 = "c:\Users\cinnamon\Documents\media player project\FreedomPlayer-dev$DevVersion.apk"
$dest3 = "E:\FreedomPlayer-dev$DevVersion.apk"

# Clean old dev apks from Desktop
Get-ChildItem "C:\Users\cinnamon\Desktop\FreedomPlayer-dev*.apk" -ErrorAction SilentlyContinue | Where-Object { $_.FullName -ne $dest1 } | Remove-Item -Force -ErrorAction SilentlyContinue

Copy-Item -Path $src -Destination $dest1 -Force
Write-Host "Copied to Desktop: $dest1 (Size: $((Get-Item $dest1).Length) bytes)"

Copy-Item -Path $src -Destination $dest2 -Force
Write-Host "Copied to Project Root: $dest2"

if (Test-Path "E:\") {
    Copy-Item -Path $src -Destination $dest3 -Force
    Write-Host "Copied to Drive E: $dest3"
} else {
    Write-Host "Drive E:\ not present, skipping."
}

# Check connected adb devices
Write-Host "`nADB Devices:"
& adb devices

