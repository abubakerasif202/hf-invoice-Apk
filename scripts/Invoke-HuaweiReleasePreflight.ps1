#Requires -Version 5.1
[CmdletBinding(SupportsShouldProcess, ConfirmImpact = 'High')]
param(
    [Parameter(Mandatory)][string]$Apk,
    [Parameter(Mandatory)][ValidateRange(1,2147483647)][int]$ExpectedVersionCode,
    [Parameter(Mandatory)][ValidatePattern('^[a-f0-9]{40}$')][string]$BackendRevision,
    [string]$SdkRoot = "$env:LOCALAPPDATA\Android\Sdk",
    [switch]$Install
)

$ErrorActionPreference = 'Stop'
$serial = 'DUM0219504000380'
$package = 'com.hfremovalsadelaide.invoices'
$certificate = 'cbf41361728b002f46a4b5b88c368411b86055af9c36acdd4b82f65e0e002d91'
$sourceApk = (Get-Item -LiteralPath $Apk).FullName

# v2.4.3 advisory A1: verify and install the SAME bytes. The candidate is copied into a private staging folder and held
# open with read-only sharing until the script exits, so nothing can replace or edit it between the signer, version and
# checksum checks and `adb install`. Every check below runs on the staged copy only.
$stagingFolder = Join-Path ([IO.Path]::GetTempPath()) ('hf-apk-' + [Guid]::NewGuid().ToString('N'))
New-Item -Path $stagingFolder -ItemType Directory | Out-Null
$apkPath = Join-Path $stagingFolder 'candidate.apk'
Copy-Item -LiteralPath $sourceApk -Destination $apkPath
$apkLock = [IO.File]::Open($apkPath, [IO.FileMode]::Open, [IO.FileAccess]::Read, [IO.FileShare]::Read)
function Remove-StagedApk {
    if ($script:apkLock) { $script:apkLock.Dispose(); $script:apkLock = $null }
    Remove-Item -LiteralPath $script:stagingFolder -Recurse -Force -ErrorAction SilentlyContinue
}
trap { Remove-StagedApk; break }
$adb = Join-Path $SdkRoot 'platform-tools\adb.exe'
$apksigner = Join-Path $SdkRoot 'build-tools\36.0.0\apksigner.bat'
$aapt = Join-Path $SdkRoot 'build-tools\36.0.0\aapt.exe'
foreach ($tool in @($adb, $apksigner, $aapt)) {
    if (!(Test-Path -LiteralPath $tool -PathType Leaf)) { throw "Android SDK tool missing at $tool" }
}

function Invoke-Checked([string]$Tool, [string[]]$Arguments) {
    $output = & $Tool @Arguments
    if ($LASTEXITCODE -ne 0) { throw "Android SDK command failed (exit $LASTEXITCODE): $Tool" }
    return ($output -join [Environment]::NewLine)
}

function Invoke-Huawei([string[]]$Arguments) {
    Invoke-Checked $adb (@('-s', $serial) + $Arguments)
}

function Read-Apk([string]$Path) {
    $certInfo = Invoke-Checked $apksigner @('verify', '--print-certs', $Path)
    $digests = [regex]::Matches($certInfo, '(?mi)^Signer #\d+ certificate SHA-256 digest:\s*([a-f0-9]{64})\s*$')
    if ($digests.Count -ne 1 -or $digests[0].Groups[1].Value -ne $certificate) {
        throw 'APK signing certificate differs from the pinned Huawei production signer.'
    }
    $badging = Invoke-Checked $aapt @('dump','badging',$Path)
    $identity = [regex]::Match($badging, "(?m)^package: name='([^']+)' versionCode='(\d+)'")
    if (!$identity.Success -or $identity.Groups[1].Value -ne $package -or $badging -match '(?m)^application-debuggable') {
        throw 'APK identity or release debuggability check failed.'
    }
    return [int]$identity.Groups[2].Value
}

function Read-InstalledState {
    $paths = Invoke-Huawei @('shell','pm','path','--user','0',$package)
    $base = [regex]::Match($paths, '(?m)^package:(\S*/base\.apk)\s*$')
    if (!$base.Success) { throw 'Existing production package is missing or its base APK path is unavailable.' }
    $state = Invoke-Huawei @('shell','dumpsys','package',$package)
    $version = [regex]::Match($state, '(?m)^\s*versionCode=(\d+)\b')
    $installed = [regex]::Match($state, '(?m)^\s*firstInstallTime=(.+)$')
    if (!$version.Success -or !$installed.Success) { throw 'Installed package state is incomplete.' }
    return @{ Path=$base.Groups[1].Value; Version=[int]$version.Groups[1].Value; FirstInstall=$installed.Groups[1].Value.Trim() }
}

if ((Invoke-Huawei @('get-state')).Trim() -ne 'device' -or
    (Invoke-Huawei @('get-serialno')).Trim() -ne $serial -or
    (Invoke-Huawei @('shell','getprop','ro.product.model')).Trim() -ne 'VOG-L29' -or
    (Invoke-Huawei @('shell','getprop','ro.kernel.qemu')).Trim() -eq '1') {
    throw 'Approved physical Huawei identity check failed.'
}
$before = Read-InstalledState
$replacement = Read-Apk $apkPath
if ($replacement -ne $ExpectedVersionCode -or $replacement -le $before.Version) {
    throw 'Replacement versionCode must match the approved target and upgrade the installed application.'
}
$tempFolder = Join-Path ([IO.Path]::GetTempPath()) ([Guid]::NewGuid().ToString('N'))
New-Item -Path $tempFolder -ItemType Directory | Out-Null
try {
    $baseApk = Join-Path $tempFolder 'installed.apk'
    Invoke-Huawei @('pull',$before.Path,$baseApk) | Out-Null
    if ((Read-Apk $baseApk) -ne $before.Version) { throw 'Installed APK version differs from package metadata.' }
} finally {
    Remove-Item -LiteralPath $tempFolder -Recurse -Force
}
function Assert-BackendCompatibility {
    $compatibility = Invoke-RestMethod -Uri 'https://hf-invoice-generator.vercel.app/api/release-compatibility' -TimeoutSec 15 -MaximumRedirection 0
    if ($compatibility.androidContract -lt $ExpectedVersionCode -or $compatibility.revision -cne $BackendRevision) {
        throw 'Deployed backend revision or Android compatibility contract differs from the approved release.'
    }
}
Assert-BackendCompatibility
$checksum = (Get-FileHash -LiteralPath $apkPath -Algorithm SHA256).Hash.ToLowerInvariant()
$sourceChecksum = (Get-FileHash -LiteralPath $sourceApk -Algorithm SHA256).Hash.ToLowerInvariant()
if ($sourceChecksum -cne $checksum) { throw 'The source APK changed while it was being staged.' }
Write-Output "Preflight passed for $serial. Installed=$($before.Version) firstInstallTime=$($before.FirstInstall) replacement=$replacement signer=$certificate APK_SHA256=$checksum"
if (!$Install -or !$PSCmdlet.ShouldProcess("$serial / $package", "Install in place with versionCode $replacement")) { Remove-StagedApk; return }
Assert-BackendCompatibility
$current = Read-InstalledState
if ($current.Version -ne $before.Version -or $current.FirstInstall -ne $before.FirstInstall -or $current.Path -ne $before.Path) {
    throw 'Installed package state changed after preflight.'
}
if ((Get-FileHash -LiteralPath $apkPath -Algorithm SHA256).Hash.ToLowerInvariant() -cne $checksum) {
    throw 'Replacement APK changed after verification.'
}
$installOutput = Invoke-Huawei @('install','-r',$apkPath)
if ($installOutput -notmatch '(?m)^Success\s*$') { throw 'ADB did not report a successful in-place install.' }
$after = Read-InstalledState
if ($after.Version -ne $replacement -or $after.FirstInstall -ne $before.FirstInstall) {
    throw 'Post-install check failed for versionCode or firstInstallTime.'
}
$launch = Invoke-Huawei @('shell','cmd','package','resolve-activity','--brief','-a','android.intent.action.MAIN','-c','android.intent.category.LAUNCHER',$package)
$component = ($launch -split '\r?\n' | Select-Object -Last 1).Trim()
if (!$component.StartsWith("$package/")) { throw 'Could not resolve the production launcher activity.' }
$result = Invoke-Huawei @('shell','am','start','-W','-n',$component)
if ($result -notmatch '(?m)^Status: ok\s*$') { throw 'Production application did not launch successfully.' }
Remove-StagedApk
Write-Output "In-place update verified. versionCode=$($after.Version) firstInstallTime=$($after.FirstInstall). Verify the signed-in screen on the Huawei."
