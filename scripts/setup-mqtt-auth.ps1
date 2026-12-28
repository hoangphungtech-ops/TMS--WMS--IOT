$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $PSScriptRoot
$envPath = Join-Path $root ".env.mqtt"
$configDir = Join-Path $root "infrastructure\mosquitto\config"
$dataDir = Join-Path $root "infrastructure\mosquitto\data"
$logDir = Join-Path $root "infrastructure\mosquitto\log"
$volumeName = "tms-wms-mosquitto-auth"
$dataVolumeName = "tms-wms-mosquitto-data"
$logVolumeName = "tms-wms-mosquitto-log"
$image = "eclipse-mosquitto:2"

function Get-VolumeFiles {
    param(
        [string]$Volume,
        [string]$Path
    )

    $args = @(
        "run", "--rm", "--volume", "${Volume}:${Path}",
        "--entrypoint", "/bin/ls", $image, "-A", $Path
    )
    $files = @(& docker @args)
    if ($LASTEXITCODE -ne 0) {
        throw "Could not inspect a Mosquitto volume."
    }
    return @($files | ForEach-Object { "$_".Trim() } | Where-Object { $_ })
}

if (!(Test-Path $envPath)) {
    throw "Missing local MQTT environment file: .env.mqtt"
}

$values = @{}
foreach ($line in Get-Content -LiteralPath $envPath) {
    if ($line -match '^\s*([^#=]+)=(.*)$') {
        $values[$matches[1].Trim()] = $matches[2].Trim().Trim('"').Trim("'")
    }
}

foreach ($key in @("MQTT_USERNAME", "MQTT_PASSWORD", "MQTT_DEVICE_USERNAME", "MQTT_DEVICE_PASSWORD")) {
    if ([string]::IsNullOrWhiteSpace($values[$key])) {
        throw "Missing required MQTT setting: $key"
    }
}

if ($values["MQTT_USERNAME"] -ne "tmswms_backend" -or
    $values["MQTT_DEVICE_USERNAME"] -ne "tmswms_device") {
    throw "MQTT usernames must match the configured ACL principals."
}

if ($values["MQTT_PASSWORD"].Length -lt 32 -or $values["MQTT_DEVICE_PASSWORD"].Length -lt 32) {
    throw "MQTT passwords must contain at least 32 characters."
}

$brokerState = docker inspect "tms-wms-mosquitto" --format '{{.State.Status}}' 2>$null
if ($LASTEXITCODE -eq 0 -and $brokerState -eq "running") {
    throw "Stop only the Mosquitto service before provisioning its persistent named volumes."
}

$imageId = docker image inspect $image --format '{{.Id}}' 2>$null
if ($LASTEXITCODE -ne 0 -or [string]::IsNullOrWhiteSpace($imageId)) {
    throw "Mosquitto image is not available locally; no image pull was attempted."
}

$volumeNames = docker volume ls --format '{{.Name}}'
if ($LASTEXITCODE -ne 0) {
    throw "Could not inspect local Docker volumes."
}

foreach ($name in @($volumeName, $dataVolumeName, $logVolumeName)) {
    if ($volumeNames -notcontains $name) {
        docker volume create $name | Out-Null
        if ($LASTEXITCODE -ne 0) {
            throw "Could not create the local Mosquitto volume."
        }
    }
}

Push-Location $root
try {
    $authArgs = @(
        "run", "--rm", "--user", "0:0", "--env-file", ".env.mqtt",
        "--volume", "${volumeName}:/mosquitto/auth",
        "--entrypoint", "/bin/sh", $image, "-c",
        'mosquitto_passwd -b -c /mosquitto/auth/passwd "$MQTT_USERNAME" "$MQTT_PASSWORD" >/dev/null && mosquitto_passwd -b /mosquitto/auth/passwd "$MQTT_DEVICE_USERNAME" "$MQTT_DEVICE_PASSWORD" >/dev/null'
    )
    $authFiles = Get-VolumeFiles $volumeName "/mosquitto/auth"
    if ($authFiles -notcontains "passwd") {
        & docker @authArgs
        if ($LASTEXITCODE -ne 0) {
            throw "Could not create the Mosquitto password file."
        }
    }

    if ($authFiles -notcontains "acl") {
        $copyAclArgs = @(
            "run", "--rm", "--user", "0:0",
            "--volume", "${volumeName}:/mosquitto/auth",
            "--volume", "${configDir}\acl:/source/acl:ro",
            "--entrypoint", "/bin/cp", $image, "-a", "/source/acl", "/mosquitto/auth/acl"
        )
        & docker @copyAclArgs
        if ($LASTEXITCODE -ne 0) {
            throw "Could not copy the Mosquitto ACL into its protected volume."
        }
    }

    $existingData = Get-VolumeFiles $dataVolumeName "/mosquitto/data"
    if ($existingData -notcontains "mosquitto.db") {
        if ($existingData.Count -gt 0) {
            throw "Mosquitto data volume is nonempty without its database; refusing to merge."
        }
        $copyDataArgs = @(
            "run", "--rm", "--user", "0:0",
            "--volume", "${dataVolumeName}:/mosquitto/data",
            "--volume", "${dataDir}:/source-data:ro",
            "--entrypoint", "/bin/sh", $image, "-c", "cp -a /source-data/. /mosquitto/data/"
        )
        & docker @copyDataArgs
        if ($LASTEXITCODE -ne 0) {
            throw "Could not copy existing Mosquitto data into its protected volume."
        }
    }

    $existingLogs = Get-VolumeFiles $logVolumeName "/mosquitto/log"
    if ($existingLogs -notcontains "mosquitto.log") {
        if ($existingLogs.Count -gt 0) {
            throw "Mosquitto log volume is nonempty without its log; refusing to merge."
        }
        $copyLogArgs = @(
            "run", "--rm", "--user", "0:0",
            "--volume", "${logVolumeName}:/mosquitto/log",
            "--volume", "${logDir}:/source-log:ro",
            "--entrypoint", "/bin/sh", $image, "-c", "cp -a /source-log/. /mosquitto/log/"
        )
        & docker @copyLogArgs
        if ($LASTEXITCODE -ne 0) {
            throw "Could not copy existing Mosquitto logs into their protected volume."
        }
    }

    $permissionsArgs = @(
        "run", "--rm", "--user", "0:0",
        "--volume", "${volumeName}:/mosquitto/auth",
        "--volume", "${dataVolumeName}:/mosquitto/data",
        "--volume", "${logVolumeName}:/mosquitto/log",
        "--entrypoint", "/bin/sh", $image, "-c",
        "chown -R 1883:1883 /mosquitto/auth /mosquitto/data /mosquitto/log && chmod 700 /mosquitto/auth /mosquitto/data /mosquitto/log && find /mosquitto/auth /mosquitto/data /mosquitto/log -type f -exec chmod 600 {} +"
    )
    & docker @permissionsArgs
    if ($LASTEXITCODE -ne 0) {
        throw "Could not set Mosquitto volume ownership and file permissions."
    }

    $verifyArgs = @(
        "run", "--rm", "--user", "1883:1883",
        "--volume", "${volumeName}:/mosquitto/auth",
        "--volume", "${dataVolumeName}:/mosquitto/data",
        "--volume", "${logVolumeName}:/mosquitto/log",
        "--entrypoint", "/bin/sh", $image, "-c",
        "test -r /mosquitto/auth/passwd && test -r /mosquitto/auth/acl && test -r /mosquitto/data/mosquitto.db && test -w /mosquitto/data && test -w /mosquitto/log && grep -q '^tmswms_backend:' /mosquitto/auth/passwd && grep -q '^tmswms_device:' /mosquitto/auth/passwd"
    )
    & docker @verifyArgs
    if ($LASTEXITCODE -ne 0) {
        throw "Mosquitto named-volume validation failed."
    }
}
finally {
    Pop-Location
}

Write-Host "Local Mosquitto authentication volume is ready; credential values were not displayed."
