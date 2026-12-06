# Auto-connect to user's phone via mDNS or fallback
param(
    [switch]$Watch
)

$adb = "C:\Users\cinnamon\AppData\Local\Android\Sdk\platform-tools\adb.exe"
if (-not (Test-Path $adb)) {
    if ($env:ANDROID_HOME) {
        $adb = Join-Path $env:ANDROID_HOME "platform-tools\adb.exe"
    } else {
        $adb = "adb"
    }
}

function Connect-Phone {
    $services = & $adb mdns services
    $match = $services | Select-String -Pattern "(\d{1,3}\.\d{1,3}\.\d{1,3}\.\d{1,3}):\d+"
    if ($match) {
        $ip = $match.Matches[0].Groups[1].Value
        & $adb connect "$ip`:5555" > $null 2>&1
    }
    & $adb connect 192.168.137.98:5555 > $null 2>&1
    & $adb connect 192.168.137.41:5555 > $null 2>&1
    & $adb connect 192.168.31.2:5555 > $null 2>&1
}

Write-Host "Scanning & connecting to phone..."
Connect-Phone
& $adb devices -l

if ($Watch) {
    Write-Host "Keeping ADB daemon alive (watchdog loop)..."
    while ($true) {
        Start-Sleep -Seconds 10
        $devs = & $adb devices
        if ($devs -notmatch "device\b") {
            Connect-Phone
        }
    }
}
