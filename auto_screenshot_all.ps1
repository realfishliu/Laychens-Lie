param(
    [string[]]$Targets = @(),
    [string]$OutRoot = "D:\spawner\screenshots",
    [string]$WorldName = "LaychenTest"
)

$ErrorActionPreference = "Stop"

if ($Targets.Count -eq 0) {
    $Targets = Get-ChildItem -Directory "D:\spawner" |
        Where-Object { $_.Name -match '^(fabric|forge|neoforge)-\d' } |
        Sort-Object Name |
        Select-Object -ExpandProperty Name
} else {
    $Targets = @($Targets | ForEach-Object { $_ -split ',' } | ForEach-Object { $_.Trim() } | Where-Object { $_ -ne '' })
}

New-Item -ItemType Directory -Force -Path $OutRoot | Out-Null
$prepScript = "D:\spawner\tools\prepare_test_env.py"
$initScript = "D:\spawner\tools\quickplay.init.gradle"

$sections = @()

foreach ($m in $Targets) {
    Write-Host "=====================================================" -ForegroundColor Cyan
    Write-Host "Auto-Screenshot: $m" -ForegroundColor Cyan
    Write-Host "=====================================================" -ForegroundColor Cyan

    $shotDir = Join-Path $OutRoot $m
    if (Test-Path $shotDir) { Remove-Item $shotDir -Recurse -Force }
    New-Item -ItemType Directory -Force -Path $shotDir | Out-Null

    # 1. Prepare clean world + datapack
    & python $prepScript $m --world $WorldName
    if ($LASTEXITCODE -ne 0) {
        Write-Warning "prepare_test_env failed for $m"
        continue
    }

    # 2. Launch clientAutoShot -> auto-enter LaychenTest -> checks + 3 shots -> auto-exit
    $modDir = "D:\spawner\$m"
    $isFG7 = ($m -match '^forge-1\.21')
    Push-Location $modDir
    $stagedDir = $null
    $modsTomlBak = $null
    $modsTomlPath = $null
    try {
        if ($isFG7) {
            # FG7 only populates mainClass on built-in runs like runClient, and only scans build/classes/java/main.
            & .\gradlew.bat classes gametestClasses --no-daemon | Out-Null
            if ($LASTEXITCODE -ne 0) {
                $code = $LASTEXITCODE
            } else {
                $gtClassDir = Join-Path $modDir "build\classes\java\gametest\com\example\laychenslie\gametest"
                $stagedDir = Join-Path $modDir "build\classes\java\main\com\example\laychenslie\gametest"
                New-Item -ItemType Directory -Force -Path $stagedDir | Out-Null
                Copy-Item -Path (Join-Path $gtClassDir "AutoScreenshotClient*.class") -Destination $stagedDir -Force
                if ($m -match '^forge-1\.21\.(8|11)$') {
                    $modsTomlPath = Join-Path $modDir "build\classes\java\main\META-INF\mods.toml"
                    if (Test-Path $modsTomlPath) {
                        $modsTomlBak = [System.IO.File]::ReadAllText($modsTomlPath)
                        $extraMod = @"

[[mods]]
modId="laychenslie_gametest"
version="2.0.2"
displayName="Laychen's Lie GameTest"
description='''Dev-only auto-screenshot harness.'''
"@
                        [System.IO.File]::WriteAllText($modsTomlPath, $modsTomlBak + $extraMod, (New-Object System.Text.UTF8Encoding $false))
                    }
                }
                & .\gradlew.bat runClient -x processResources `
                    --init-script "$initScript" `
                    "-Dlaychen.quickPlay=$WorldName" `
                    "-Dlaychen.autoShot=true" `
                    "-Dlaychen.shotDir=$shotDir" `
                    --no-daemon
                $code = $LASTEXITCODE
            }
        } else {
            & .\gradlew.bat runClientAutoShot `
                --init-script "$initScript" `
                "-Dlaychen.quickPlay=$WorldName" `
                "-Dlaychen.autoShot=true" `
                "-Dlaychen.shotDir=$shotDir" `
                --no-daemon
            $code = $LASTEXITCODE
        }
    } finally {
        if ($stagedDir -and (Test-Path $stagedDir)) {
            Remove-Item $stagedDir -Recurse -Force -ErrorAction SilentlyContinue
        }
        if ($modsTomlPath -and $null -ne $modsTomlBak) {
            [System.IO.File]::WriteAllText($modsTomlPath, $modsTomlBak, (New-Object System.Text.UTF8Encoding $false))
        }
        Pop-Location
    }

    Write-Host "  $m finished (exit=$code)" -ForegroundColor ($(if ($code -eq 0) { "Green" } else { "Red" }))

    # 3. Scan latest.log for missing textures/models/recipes/laychenslie errors
    $logFile = Join-Path $modDir "run\logs\latest.log"
    $logAlerts = @()
    if (Test-Path $logFile) {
        $logAlerts = Select-String -Path $logFile -Pattern "missingno|Unable to load model|Missing texture|ERROR.*laychenslie|Failed to load function" |
            Select-Object -First 15 | ForEach-Object { $_.Line }
    }

    $checksFile = Join-Path $shotDir "checks.txt"
    $checksText = if (Test-Path $checksFile) { Get-Content $checksFile -Raw } else { "(no checks.txt generated)" }
    $alertHtml = if ($logAlerts.Count -gt 0) {
        "<pre class='warn'>" + ([System.Net.WebUtility]::HtmlEncode(($logAlerts -join "`n"))) + "</pre>"
    } else {
        "<div class='ok'>Log scan: 0 model/texture/function errors</div>"
    }

    $imgsHtml = ""
    foreach ($img in @("01_arena_overview.png", "02_filled_bottle_hand.png", "03_inventory_tooltip.png")) {
        $p = Join-Path $shotDir $img
        if (Test-Path $p) {
            $imgsHtml += "<figure><a href='$m/$img' target='_blank'><img src='$m/$img' alt='$img'/></a><figcaption>$img</figcaption></figure>`n"
        } else {
            $imgsHtml += "<figure class='missing'>Missing: $img</figure>`n"
        }
    }

    $sections += @"
<section>
  <h2>$m <small>(exit=$code)</small></h2>
  <pre class="checks">$([System.Net.WebUtility]::HtmlEncode($checksText))</pre>
  $alertHtml
  <div class="grid">
    $imgsHtml
  </div>
</section>
"@
}

$html = @"
<!doctype html>
<html lang="zh-Hant">
<head>
<meta charset="utf-8"/>
<title>Laychen's Lie Auto-Screenshot Report</title>
<style>
  body { font-family: system-ui, sans-serif; background: #14161a; color: #e6e8ec; margin: 24px; }
  h1 { margin-bottom: 4px; }
  section { background: #1d2128; border: 1px solid #303640; border-radius: 10px; padding: 16px; margin: 18px 0; }
  .grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(320px, 1fr)); gap: 12px; margin-top: 12px; }
  figure { margin: 0; background: #111317; border-radius: 6px; padding: 6px; text-align: center; }
  img { width: 100%; border-radius: 4px; display: block; }
  figcaption { font-size: 12px; color: #9aa3b2; margin-top: 4px; }
  pre.checks { background: #0f1216; padding: 10px; border-radius: 6px; font-size: 12px; overflow-x: auto; }
  pre.warn { background: #331e1e; color: #ffb4b4; padding: 10px; border-radius: 6px; font-size: 12px; overflow-x: auto; }
  .ok { color: #7ae582; font-size: 13px; margin-top: 6px; }
  .missing { color: #ff8080; padding: 40px 10px; }
</style>
</head>
<body>
  <h1>Laychen's Lie 自動化截圖驗收相簿</h1>
  <p>產生時間：$(Get-Date -Format "yyyy-MM-dd HH:mm:ss")</p>
  $($sections -join "`n")
</body>
</html>
"@

$indexPath = Join-Path $OutRoot "index.html"
[System.IO.File]::WriteAllText($indexPath, $html, (New-Object System.Text.UTF8Encoding $false))
Write-Host ""
Write-Host "Report generated: $indexPath" -ForegroundColor Green
