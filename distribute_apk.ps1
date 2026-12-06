$src = 'C:\Users\cinnamon\Documents\media player project\FreedomPlayer\app\build\outputs\apk\debug\app-debug.apk'
$v = '204'
$desktop = 'C:\Users\cinnamon\Desktop'
$project = 'C:\Users\cinnamon\Documents\media player project'

Remove-Item -Path "$desktop\FreedomPlayer-*.apk" -Recurse -Force -ErrorAction SilentlyContinue
Remove-Item -Path "$project\FreedomPlayer-*.apk" -Recurse -Force -ErrorAction SilentlyContinue
if (Test-Path 'E:\') {
    Remove-Item -Path "E:\FreedomPlayer-*.apk" -Recurse -Force -ErrorAction SilentlyContinue
}

[System.IO.File]::Copy($src, "$desktop\FreedomPlayer-dev$v.apk", $true)
Write-Output "Copied to Desktop: $desktop\FreedomPlayer-dev$v.apk"

[System.IO.File]::Copy($src, "$project\FreedomPlayer-dev$v.apk", $true)
Write-Output "Copied to Project: $project\FreedomPlayer-dev$v.apk"

if (Test-Path 'E:\') {
    [System.IO.File]::Copy($src, "E:\FreedomPlayer-dev$v.apk", $true)
    Write-Output "Copied to E: E:\FreedomPlayer-dev$v.apk"
}
