$ErrorActionPreference = "Stop"

$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
$package = "com.example.actividad_10"
$activity = "$package/.MainActivity"
$deviceA = "10HF5EFS1L000CJ"
$deviceB = "FKTVB20305001740"
$devices = @($deviceA, $deviceB)
$lanUrl = "http://192.168.1.115:8080"

function ADB($device, [string[]]$argsList) {
    & $adb -s $device @argsList
}

function ADB-Optional($device, [string[]]$argsList) {
    try {
        & $adb -s $device @argsList 2>$null | Out-Null
    } catch {
        Write-Host "optional_adb_failed:${device}:$($argsList -join ' ')"
    }
}

function Start-EventStaff($device, $serverUrl) {
    ADB $device @("shell", "am", "force-stop", $package) | Out-Null
    ADB $device @("shell", "am", "start", "-W", "-n", $activity, "-e", "server_url", $serverUrl) | Out-Null
    Start-Sleep -Seconds 1
}

function Dump-Ui($device, $name) {
    ADB $device @("shell", "uiautomator", "dump", "/sdcard/$name.xml") | Out-Null
    ADB $device @("pull", "/sdcard/$name.xml", "$name-$device.xml") | Out-Null
    Get-Content -Raw "$name-$device.xml"
}

function Find-Bounds($xml, $text) {
    $pattern = 'text="' + [regex]::Escape($text) + '"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"'
    $match = [regex]::Match($xml, $pattern)
    if (-not $match.Success) {
        return $null
    }

    $x1 = [int]$match.Groups[1].Value
    $y1 = [int]$match.Groups[2].Value
    $x2 = [int]$match.Groups[3].Value
    $y2 = [int]$match.Groups[4].Value
    @{ X = [int](($x1 + $x2) / 2); Y = [int](($y1 + $y2) / 2) }
}

function Tap-Text($device, $text) {
    for ($i = 0; $i -lt 10; $i++) {
        $xml = Dump-Ui $device "tap-$i"
        $bounds = Find-Bounds $xml $text
        if ($bounds -ne $null) {
            if ($bounds.Y -gt 1480) {
                ADB $device @("shell", "input", "swipe", "360", "1320", "360", "920", "250") | Out-Null
                Start-Sleep -Milliseconds 700
                continue
            }

            ADB $device @("shell", "input", "tap", "$($bounds.X)", "$($bounds.Y)") | Out-Null
            Start-Sleep -Seconds 1
            Write-Host "tap:${device}:$text"
            return $true
        }

        ADB $device @("shell", "input", "swipe", "360", "1380", "360", "430", "400") | Out-Null
        Start-Sleep -Milliseconds 700
    }

    Write-Host "tap_failed:${device}:$text"
    return $false
}

function Contains-Text($device, $text) {
    for ($i = 0; $i -lt 10; $i++) {
        $xml = Dump-Ui $device "find-$i"
        if ($xml -like "*$text*") {
            return $true
        }

        ADB $device @("shell", "input", "swipe", "360", "1380", "360", "430", "400") | Out-Null
        Start-Sleep -Milliseconds 700
    }

    return $false
}

function Prepare-Device($device) {
    ADB-Optional $device @("shell", "pm", "clear", $package)
    ADB-Optional $device @("reverse", "tcp:8080", "tcp:8080")
    ADB-Optional $device @("shell", "pm", "grant", $package, "android.permission.READ_CONTACTS")
    ADB-Optional $device @("shell", "pm", "grant", $package, "android.permission.POST_NOTIFICATIONS")
    ADB-Optional $device @("shell", "appops", "set", $package, "POST_NOTIFICATION", "allow")
}

foreach ($device in $devices) {
    Prepare-Device $device
}

Write-Host "== permissions/content providers =="
foreach ($device in $devices) {
    Start-EventStaff $device "local"
    $tap = Tap-Text $device "Importar contactos"
    $ok = Contains-Text $device "Contactos consultados con ContentResolver"
    Write-Host "contacts:${device}:$ok"
}

Write-Host "== local/offline storage =="
foreach ($device in $devices) {
    Start-EventStaff $device "local"
    Tap-Text $device "Guardar resumen" | Out-Null
    ADB $device @("shell", "am", "force-stop", $package) | Out-Null
    Start-EventStaff $device "local"
    $persisted = Contains-Text $device "Evento guardado: Cena privada terraza"
    Write-Host "local_persisted:${device}:$persisted"

    Tap-Text $device "Enviar asignacion" | Out-Null
    $localSent = Contains-Text $device "Asignacion local guardada"
    Write-Host "local_transfer:${device}:$localSent"
}

Write-Host "== usb service exchange =="
Start-EventStaff $deviceA "http://127.0.0.1:8080"
Tap-Text $deviceA "Enviar asignacion" | Out-Null
Start-Sleep -Seconds 2
$usbAfterA = Invoke-RestMethod -Uri "http://127.0.0.1:8080/assignments"
Write-Host "usb_server_count_after_A:$($usbAfterA.Count)"

Start-EventStaff $deviceB "http://127.0.0.1:8080"
Tap-Text $deviceB "Recibir asignaciones" | Out-Null
Start-Sleep -Seconds 2
$usbB = Contains-Text $deviceB "Asignaciones recibidas del servidor"
Write-Host "usb_received_B:$usbB"

Write-Host "== lan service exchange =="
Start-EventStaff $deviceB $lanUrl
Tap-Text $deviceB "Enviar asignacion" | Out-Null
Start-Sleep -Seconds 3
$lanAfterB = Invoke-RestMethod -Uri "http://127.0.0.1:8080/assignments"
Write-Host "lan_server_count_after_B:$($lanAfterB.Count)"

Start-EventStaff $deviceA $lanUrl
Tap-Text $deviceA "Recibir asignaciones" | Out-Null
Start-Sleep -Seconds 2
$lanA = Contains-Text $deviceA "Asignaciones recibidas del servidor"
Write-Host "lan_received_A:$lanA"

Write-Host "== final server payload =="
Invoke-RestMethod -Uri "http://127.0.0.1:8080/assignments" | ConvertTo-Json -Depth 6
