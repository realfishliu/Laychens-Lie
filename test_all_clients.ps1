param(
    [string[]]$Only = @(),
    [string[]]$Skip = @(),
    [string]$StartFrom = "",
    [ValidateSet("all", "forge", "neoforge", "fabric")]
    [string]$Loader = "all",
    [string]$WorldName = "LaychenTest",
    [switch]$NoReset,
    [switch]$DryRun,
    [string]$ReportPath = "D:\spawner\client_test_report.md"
)

$ErrorActionPreference = "Stop"

# Ordered by loader & MC version (most popular/representative first inside each loader)
$allModules = @(
    "forge-1.20.1", "forge-1.21.1", "forge-1.21.4", "forge-1.21.8", "forge-1.21.11",
    "neoforge-1.21.1", "neoforge-1.21.4", "neoforge-1.21.8", "neoforge-1.21.11",
    "neoforge-26.1", "neoforge-26.3", "neoforge-26.4", "neoforge-26.4.1",
    "fabric-1.20.1", "fabric-1.21.1", "fabric-1.21.7", "fabric-1.21.8", "fabric-1.21.11",
    "fabric-26.1", "fabric-26.2", "fabric-26.3", "fabric-26.4", "fabric-26.4.1"
)

# Normalize comma-separated args passed via -File
if ($Only.Count -gt 0) {
    $Only = @($Only | ForEach-Object { $_ -split ',' } | ForEach-Object { $_.Trim() } | Where-Object { $_ -ne '' })
}
if ($Skip.Count -gt 0) {
    $Skip = @($Skip | ForEach-Object { $_ -split ',' } | ForEach-Object { $_.Trim() } | Where-Object { $_ -ne '' })
}

$queue = @()
$started = [string]::IsNullOrWhiteSpace($StartFrom)
foreach ($m in $allModules) {
    if ($Loader -ne "all" -and -not $m.StartsWith("$Loader-")) { continue }
    if (-not $started) {
        if ($m -eq $StartFrom) { $started = $true } else { continue }
    }
    if ($Only.Count -gt 0) {
        $hit = $false
        foreach ($pat in $Only) {
            if ($m -like "*$pat*") { $hit = $true; break }
        }
        if (-not $hit) { continue }
    }
    if ($Skip.Count -gt 0) {
        $skipped = $false
        foreach ($pat in $Skip) {
            if ($m -like "*$pat*") { $skipped = $true; break }
        }
        if ($skipped) { continue }
    }
    $queue += $m
}

if ($queue.Count -eq 0) {
    Write-Warning "No modules matched the filter."
    exit 0
}

Write-Host "=====================================================" -ForegroundColor Cyan
Write-Host "Laychen's Lie Sequential Client Test ($($queue.Count) versions)" -ForegroundColor Cyan
Write-Host "World: $WorldName | Reset: $(-not $NoReset) | Report: $ReportPath" -ForegroundColor Cyan
Write-Host "=====================================================" -ForegroundColor Cyan

if (-not $DryRun -and -not (Test-Path $ReportPath)) {
    $header = @(
        "# Laychen's Lie Client Test Report",
        "",
        "| Module | Status | Notes | Timestamp |",
        "| :--- | :--- | :--- | :--- |"
    ) -join "`n"
    [System.IO.File]::WriteAllText($ReportPath, "$header`n", (New-Object System.Text.UTF8Encoding $false))
}

$prepScript = "D:\spawner\tools\prepare_test_env.py"
$initScript = "D:\spawner\tools\quickplay.init.gradle"

$idx = 0
foreach ($m in $queue) {
    $idx++
    $modDir = "D:\spawner\$m"
    Write-Host ""
    Write-Host "[$idx / $($queue.Count)] === $m ===" -ForegroundColor Yellow

    if ($DryRun) {
        $pyArgs = @($prepScript, $m, "--world", $WorldName)
        if ($NoReset) { $pyArgs += "--no-reset" }
        Write-Host "  [DRY-RUN] python $($pyArgs -join ' ')"
        Write-Host "  [DRY-RUN] gradlew.bat runClient --init-script `"$initScript`" -Dlaychen.quickPlay=`"$WorldName`" --no-daemon"
        continue
    }

    if (-not (Test-Path "$modDir\gradlew.bat")) {
        Write-Warning "Missing gradlew.bat in $modDir, skipping."
        Add-Content -Path $ReportPath -Value "| $m | SKIP (missing gradlew) | | $(Get-Date -Format 'yyyy-MM-dd HH:mm') |" -Encoding UTF8
        continue
    }

    $keepLoop = $true
    while ($keepLoop) {
        $keepLoop = $false
        $pyArgs = @($prepScript, $m, "--world", $WorldName)
        if ($NoReset) { $pyArgs += "--no-reset" }
        Write-Host "  Preparing test world..." -ForegroundColor DarkCyan
        & python @pyArgs
        if ($LASTEXITCODE -ne 0) {
            Write-Warning "World prep failed for $m."
            Add-Content -Path $ReportPath -Value "| $m | PREP_FAIL | | $(Get-Date -Format 'yyyy-MM-dd HH:mm') |" -Encoding UTF8
            break
        }

        Write-Host "  Checklist:" -ForegroundColor Gray
        Write-Host "    1. 確認工作台配方 (4玻璃 + 1按鈕 + 1鑽石) -> 哥的謊言" -ForegroundColor Gray
        Write-Host "    2. 右鍵牛 (Bessie, HP 6) -> 確認瓶子名稱、染色與 Tooltip 顏色" -ForegroundColor Gray
        Write-Host "    3. 右鍵村民 -> 確認直接抓起、不開交易視窗" -ForegroundColor Gray
        Write-Host "    4. 右鍵馬   -> 確認直接抓起、不騎上馬" -ForegroundColor Gray
        Write-Host "    5. 釋放回地上 -> 確認血量/名稱/裝備保留、返還空瓶" -ForegroundColor Gray
        Write-Host "    6. 按下場地左側木/石按鈕切創造 -> 確認抓怪不吃掉整疊空瓶" -ForegroundColor Gray
        Write-Host "  Launching client (close game window when done)..." -ForegroundColor Green

        Push-Location $modDir
        & .\gradlew.bat runClient --init-script "$initScript" "-Dlaychen.quickPlay=$WorldName" --no-daemon
        $exitCode = $LASTEXITCODE
        Pop-Location

        $ts = Get-Date -Format "yyyy-MM-dd HH:mm"
        Write-Host "  $m closed (Gradle exit code: $exitCode)." -ForegroundColor Cyan
        $ans = Read-Host "  結果 [P=通過 / F=失敗 / R=重開 / S=跳過 / Q=退出]"
        switch ($ans.Trim().ToUpper()) {
            "P" {
                Add-Content -Path $ReportPath -Value "| $m | PASS | exit=$exitCode | $ts |" -Encoding UTF8
            }
            "F" {
                $note = Read-Host "  請簡述問題"
                Add-Content -Path $ReportPath -Value "| $m | FAIL | $note (exit=$exitCode) | $ts |" -Encoding UTF8
            }
            "R" {
                $keepLoop = $true
            }
            "S" {
                Add-Content -Path $ReportPath -Value "| $m | SKIP | exit=$exitCode | $ts |" -Encoding UTF8
            }
            "Q" {
                Write-Host "已儲存進度到 $ReportPath。下次可用 -StartFrom `"$m`" 繼續。" -ForegroundColor Yellow
                exit 0
            }
            default {
                Add-Content -Path $ReportPath -Value "| $m | UNMARKED | exit=$exitCode | $ts |" -Encoding UTF8
            }
        }
    }
}

Write-Host ""
Write-Host "全部完成！報告位置：$ReportPath" -ForegroundColor Green
