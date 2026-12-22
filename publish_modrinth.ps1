param(
    [string]$ProjectId = "WNklj88W",
    [string]$ModVersion = "2.0.2",
    [string]$Token = $env:MODRINTH_TOKEN,
    [string]$JarsDir = "D:\spawner\jars",
    [string[]]$Only = @(),
    [string]$Changelog = @"
### Bug Fixes & Improvements (2.0.2)
- Excluded Ender Dragon from being captured to prevent breaking the End fight.
- Added spectator mode and interaction/placement permission checks (`mayInteract`, `mayUseItemAt`).
- Added release facing alignment and basic collision checks to prevent large mobs from suffocating inside walls on release.
- Added bottle empty sound effect when releasing a captured entity.
- Localized tooltip labels (`tooltip.laychenslie.health`, `tooltip.laychenslie.type`) and displayed localized entity names with `Locale.ROOT` health formatting.
- Reduced redundant `CustomData.copyTag()` calls (using `getUnsafe()` where available on 1.21.1–1.21.8).
- Fixed missing `custom_bottle.png` texture in Fabric 1.20.1.
- Cleaned up comments, unused imports, and stale version metadata in Forge 1.20.1 `build.gradle`.
"@,
    [switch]$DryRun
)

$ErrorActionPreference = "Stop"

if ($Only.Count -gt 0) {
    $Only = @($Only | ForEach-Object { $_ -split ',' } | ForEach-Object { $_.Trim() } | Where-Object { $_ -ne '' })
}

if (-not $DryRun -and [string]::IsNullOrWhiteSpace($Token)) {
    Write-Error "Missing Modrinth PAT. Set `$env:MODRINTH_TOKEN = 'mrp_...' or pass -Token 'mrp_...' (or use -DryRun to preview)."
    exit 1
}

$fabricApiDep = @(
    @{
        project_id      = "P7dR8mSH"
        dependency_type = "required"
    }
)

$targets = @(
    @{ File = "laychenslie-forge-1.20.1-$ModVersion.jar";     Label = "Forge 1.20.1";     VersionNumber = "$ModVersion+1.20.1-forge";     Loaders = @("forge");    GameVersions = @("1.20.1");  Deps = @() },
    @{ File = "laychenslie-forge-1.21.1-$ModVersion.jar";     Label = "Forge 1.21.1";     VersionNumber = "$ModVersion+1.21.1-forge";     Loaders = @("forge");    GameVersions = @("1.21.1");  Deps = @() },
    @{ File = "laychenslie-forge-1.21.4-$ModVersion.jar";     Label = "Forge 1.21.4";     VersionNumber = "$ModVersion+1.21.4-forge";     Loaders = @("forge");    GameVersions = @("1.21.4");  Deps = @() },
    @{ File = "laychenslie-forge-1.21.8-$ModVersion.jar";     Label = "Forge 1.21.8";     VersionNumber = "$ModVersion+1.21.8-forge";     Loaders = @("forge");    GameVersions = @("1.21.8");  Deps = @() },
    @{ File = "laychenslie-forge-1.21.11-$ModVersion.jar";    Label = "Forge 1.21.11";    VersionNumber = "$ModVersion+1.21.11-forge";    Loaders = @("forge");    GameVersions = @("1.21.11"); Deps = @() },
    @{ File = "laychenslie-neoforge-1.21.1-$ModVersion.jar";  Label = "NeoForge 1.21.1";  VersionNumber = "$ModVersion+1.21.1-neoforge";  Loaders = @("neoforge"); GameVersions = @("1.21.1");  Deps = @() },
    @{ File = "laychenslie-neoforge-1.21.4-$ModVersion.jar";  Label = "NeoForge 1.21.4";  VersionNumber = "$ModVersion+1.21.4-neoforge";  Loaders = @("neoforge"); GameVersions = @("1.21.4");  Deps = @() },
    @{ File = "laychenslie-neoforge-1.21.8-$ModVersion.jar";  Label = "NeoForge 1.21.8";  VersionNumber = "$ModVersion+1.21.8-neoforge";  Loaders = @("neoforge"); GameVersions = @("1.21.8");  Deps = @() },
    @{ File = "laychenslie-neoforge-1.21.11-$ModVersion.jar"; Label = "NeoForge 1.21.11"; VersionNumber = "$ModVersion+1.21.11-neoforge"; Loaders = @("neoforge"); GameVersions = @("1.21.11"); Deps = @() },
    @{ File = "laychenslie-neoforge-26.1-$ModVersion.jar";    Label = "NeoForge 26.1";    VersionNumber = "$ModVersion+26.1-neoforge";    Loaders = @("neoforge"); GameVersions = @("26.1");    Deps = @() },
    @{ File = "laychenslie-neoforge-26.3-$ModVersion.jar";    Label = "NeoForge 26.3";    VersionNumber = "$ModVersion+26.3-neoforge";    Loaders = @("neoforge"); GameVersions = @("26.3");    Deps = @() },
    @{ File = "laychenslie-neoforge-26.4-$ModVersion.jar";    Label = "NeoForge 26.4";    VersionNumber = "$ModVersion+26.4-neoforge";    Loaders = @("neoforge"); GameVersions = @("26.4");    Deps = @() },
    @{ File = "laychenslie-neoforge-26.4.1-$ModVersion.jar";  Label = "NeoForge 26.4.1";  VersionNumber = "$ModVersion+26.4.1-neoforge";  Loaders = @("neoforge"); GameVersions = @("26.4.1");  Deps = @() },
    @{ File = "laychenslie-fabric-1.20.1-$ModVersion.jar";    Label = "Fabric 1.20.1";    VersionNumber = "$ModVersion+1.20.1-fabric";    Loaders = @("fabric");   GameVersions = @("1.20.1");  Deps = $fabricApiDep },
    @{ File = "laychenslie-fabric-1.21.1-$ModVersion.jar";    Label = "Fabric 1.21.1";    VersionNumber = "$ModVersion+1.21.1-fabric";    Loaders = @("fabric");   GameVersions = @("1.21.1");  Deps = $fabricApiDep },
    @{ File = "laychenslie-fabric-1.21.7-$ModVersion.jar";    Label = "Fabric 1.21.7";    VersionNumber = "$ModVersion+1.21.7-fabric";    Loaders = @("fabric");   GameVersions = @("1.21.7");  Deps = $fabricApiDep },
    @{ File = "laychenslie-fabric-1.21.8-$ModVersion.jar";    Label = "Fabric 1.21.8";    VersionNumber = "$ModVersion+1.21.8-fabric";    Loaders = @("fabric");   GameVersions = @("1.21.8");  Deps = $fabricApiDep },
    @{ File = "laychenslie-fabric-1.21.11-$ModVersion.jar";   Label = "Fabric 1.21.11";   VersionNumber = "$ModVersion+1.21.11-fabric";   Loaders = @("fabric");   GameVersions = @("1.21.11"); Deps = $fabricApiDep },
    @{ File = "laychenslie-fabric-26.1-$ModVersion.jar";      Label = "Fabric 26.1";      VersionNumber = "$ModVersion+26.1-fabric";      Loaders = @("fabric");   GameVersions = @("26.1");    Deps = $fabricApiDep },
    @{ File = "laychenslie-fabric-26.2-$ModVersion.jar";      Label = "Fabric 26.2";      VersionNumber = "$ModVersion+26.2-fabric";      Loaders = @("fabric");   GameVersions = @("26.2");    Deps = $fabricApiDep },
    @{ File = "laychenslie-fabric-26.3-$ModVersion.jar";      Label = "Fabric 26.3";      VersionNumber = "$ModVersion+26.3-fabric";      Loaders = @("fabric");   GameVersions = @("26.3");    Deps = $fabricApiDep },
    @{ File = "laychenslie-fabric-26.4-$ModVersion.jar";      Label = "Fabric 26.4";      VersionNumber = "$ModVersion+26.4-fabric";      Loaders = @("fabric");   GameVersions = @("26.4");    Deps = $fabricApiDep },
    @{ File = "laychenslie-fabric-26.4.1-$ModVersion.jar";    Label = "Fabric 26.4.1";    VersionNumber = "$ModVersion+26.4.1-fabric";    Loaders = @("fabric");   GameVersions = @("26.4.1");  Deps = $fabricApiDep }
)

$utf8NoBom = New-Object System.Text.UTF8Encoding $false
$succeeded = 0
$failed = @()

foreach ($t in $targets) {
    if ($Only.Count -gt 0) {
        $matched = $false
        foreach ($f in $Only) {
            if ($t.File -like "*$f*" -or $t.Label -like "*$f*" -or $t.VersionNumber -like "*$f*") {
                $matched = $true
                break
            }
        }
        if (-not $matched) { continue }
    }
    $jarPath = Join-Path $JarsDir $t.File
    if (-not (Test-Path $jarPath)) {
        Write-Warning "JAR not found: $jarPath"
        $failed += $t.Label
        continue
    }

    $payload = [ordered]@{
        name           = "Laychen's Lie $ModVersion ($($t.Label))"
        version_number = $t.VersionNumber
        changelog      = $Changelog
        dependencies   = @($t.Deps)
        game_versions  = @($t.GameVersions)
        version_type   = "release"
        loaders        = @($t.Loaders)
        featured       = $true
        project_id     = $ProjectId
        file_parts     = @("file")
        primary_file   = "file"
    }

    $jsonText = $payload | ConvertTo-Json -Depth 6 -Compress

    if ($DryRun) {
        Write-Host "[DRY-RUN] $($t.Label) -> $($t.File)" -ForegroundColor Cyan
        Write-Host "  Payload: $jsonText"
        $succeeded++
        continue
    }

    $tempJson = [System.IO.Path]::GetTempFileName()
    try {
        [System.IO.File]::WriteAllText($tempJson, $jsonText, $utf8NoBom)
        Write-Host "Uploading $($t.Label) ($($t.File))..." -ForegroundColor Yellow

        $rawOutput = & curl.exe -sS -w "`n%{http_code}" `
            -X POST "https://api.modrinth.com/v2/version" `
            -H "Authorization: $Token" `
            -H "User-Agent: realfishliu/Laychens-Lie-Publisher/1.0" `
            -F "data=<$tempJson;type=application/json" `
            -F "file=@$jarPath;type=application/java-archive"

        $lines = $rawOutput -split "`r?`n"
        $httpCode = $lines[-1]
        $body = ($lines[0..($lines.Length - 2)] -join "`n")

        if ($httpCode -ge 200 -and $httpCode -lt 300) {
            $respObj = $body | ConvertFrom-Json
            Write-Host "  OK ($httpCode) -> https://modrinth.com/mod/$ProjectId/version/$($respObj.id)" -ForegroundColor Green
            $succeeded++
        } else {
            Write-Host "  FAILED ($httpCode): $body" -ForegroundColor Red
            $failed += "$($t.Label) (HTTP $httpCode)"
        }
    } finally {
        if (Test-Path $tempJson) { Remove-Item $tempJson -Force }
    }
}

Write-Host ""
Write-Host "Summary: $succeeded / $($targets.Count) succeeded." -ForegroundColor Cyan
if ($failed.Count -gt 0) {
    Write-Host "Failed: $($failed -join ', ')" -ForegroundColor Red
    exit 1
}
