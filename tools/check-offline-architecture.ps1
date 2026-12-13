# Offline-architecture check (ROADMAP §4 offline-first contract, Stage 6).
# pwsh script for local Windows use and CI (GitHub ubuntu runners ship pwsh).
# Exits 1 on any violation, 0 when clean. $ErrorActionPreference = Stop.
$ErrorActionPreference = 'Stop'

$repoRoot = Split-Path -Parent $PSScriptRoot
$manifestPath = Join-Path $repoRoot 'android/app/src/main/AndroidManifest.xml'
$mainSrc = Join-Path $repoRoot 'android/app/src/main/java/com/manicpanic82/survivor'

$violations = @()

function Add-Violation([string]$message) {
    $script:violations += $message
    Write-Host "::error::$message"
}

# (a) Manifest permissions must be a subset of the allowlist.
$allowlist = @(
    'INTERNET', 'ACCESS_NETWORK_STATE', 'ACCESS_FINE_LOCATION',
    'ACCESS_COARSE_LOCATION', 'CAMERA', 'RECORD_AUDIO', 'POST_NOTIFICATIONS'
)
$manifestLines = Get-Content $manifestPath
$permissionPattern = 'android\.permission\.([A-Z_]+)'
$declared = @()
for ($i = 0; $i -lt $manifestLines.Count; $i++) {
    $line = $manifestLines[$i]
    # Strip XML comments on the line itself so commented-out permissions never count.
    $codeLine = ($line -split '<!--')[0]
    if ($codeLine -match $permissionPattern) {
        $name = $Matches[1]
        $declared += $name
        if ($name -notin $allowlist) {
            Add-Violation "Permission $name is not in the offline allowlist ($($allowlist -join ', '))."
        }
        # Justification comment: warn-only (look back up to 6 lines for '<!--').
        $hasComment = $false
        for ($j = [Math]::Max(0, $i - 6); $j -lt $i; $j++) {
            if ($manifestLines[$j] -match '<!--') { $hasComment = $true }
        }
        if (-not $hasComment) {
            Write-Warning "Permission $name (manifest line $($i + 1)) has no justification comment above it."
        }
    }
}
Write-Host "Declared permissions: $($declared -join ', ')"

# (b) Explicitly forbidden permissions (redundant with (a), clearer message).
$forbidden = @('CALL_PHONE', 'BLUETOOTH', 'BLUETOOTH_SCAN', 'BLUETOOTH_CONNECT', 'BLUETOOTH_ADVERTISE')
foreach ($name in $forbidden) {
    if ($name -in $declared) {
        Add-Violation "Forbidden permission $name declared. Emergency calls use ACTION_DIAL; nearby transport is spike S4 (deferred)."
    }
}

# (c) No network stacks in ui/ or domain/: HttpURLConnection/OkHttp/Retrofit/Socket.
$uiDomainFiles = @()
foreach ($sub in @('ui', 'domain')) {
    $dir = Join-Path $mainSrc $sub
    if (Test-Path $dir) {
        $uiDomainFiles += Get-ChildItem -Recurse -Filter '*.kt' -File $dir
    }
}
$bannedUiDomain = @('HttpURLConnection', 'OkHttpClient', 'okhttp3', 'Retrofit', 'retrofit2', 'java.net.Socket')
foreach ($file in $uiDomainFiles) {
    $content = Get-Content $file.FullName -Raw
    foreach ($pattern in $bannedUiDomain) {
        if ($content -match [regex]::Escape($pattern)) {
            $relative = $file.FullName.Substring($repoRoot.Length + 1)
            Add-Violation "$relative uses '$pattern'. Network code belongs in data/resources only (pack downloads); ui/domain stay offline-pure."
        }
    }
}

# (d) HttpURLConnection/OkHttp allowed ONLY under data/resources.
# Speech (data/platform/AndroidSpeech) uses the framework SpeechRecognizer/TextToSpeech
# APIs and must contain no HTTP either, so this check covers it too.
$allKt = Get-ChildItem -Recurse -Filter '*.kt' -File $mainSrc
foreach ($file in $allKt) {
    $path = $file.FullName.Replace('\', '/')
    if ($path -match '/data/resources/') { continue }
    $content = Get-Content $file.FullName -Raw
    foreach ($pattern in @('HttpURLConnection', 'OkHttpClient', 'okhttp3')) {
        if ($content -match [regex]::Escape($pattern)) {
            $relative = $file.FullName.Substring($repoRoot.Length + 1)
            Add-Violation "$relative uses '$pattern' outside data/resources. Only the pack downloader may use HTTP."
        }
    }
}

if ($violations.Count -gt 0) {
    Write-Host "OFFLINE ARCHITECTURE CHECK FAILED: $($violations.Count) violation(s)."
    exit 1
}
Write-Host "OK: offline architecture check passed (permissions=$($declared.Count), ui/domain files checked=$($uiDomainFiles.Count))."
exit 0
