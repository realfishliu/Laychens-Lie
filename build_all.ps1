Write-Host "==========================================" -ForegroundColor Cyan
Write-Host "Building Laychen's Lie for All Targets" -ForegroundColor Cyan
Write-Host "==========================================" -ForegroundColor Cyan

$root = $PSScriptRoot

$targets = @(
    @{ Name = "Forge 1.20.1"; Dir = "forge-1.20.1"; Task = "jar"; Jar = "forge-1.20.1\build\libs\laychenslie-forge-1.20.1-2.0.0.jar" },
    @{ Name = "Fabric 1.20.1"; Dir = "fabric-1.20.1"; Task = "build"; Jar = "fabric-1.20.1\build\libs\laychenslie-fabric-1.20.1-2.0.0.jar" },
    @{ Name = "Fabric 1.21.1"; Dir = "fabric-1.21.1"; Task = "build"; Jar = "fabric-1.21.1\build\libs\laychenslie-fabric-1.21.1-2.0.0.jar" },
    @{ Name = "NeoForge 1.21.1"; Dir = "neoforge-1.21.1"; Task = "build"; Jar = "neoforge-1.21.1\build\libs\laychenslie-neoforge-1.21.1-2.0.0.jar" },
    @{ Name = "Fabric 1.21.7"; Dir = "fabric-1.21.7"; Task = "build"; Jar = "fabric-1.21.7\build\libs\laychenslie-fabric-1.21.7-2.0.0.jar" },
    @{ Name = "Fabric 1.21.8"; Dir = "fabric-1.21.8"; Task = "build"; Jar = "fabric-1.21.8\build\libs\laychenslie-fabric-1.21.8-2.0.0.jar" },
    @{ Name = "Fabric 1.21.11"; Dir = "fabric-1.21.11"; Task = "build"; Jar = "fabric-1.21.11\build\libs\laychenslie-fabric-1.21.11-2.0.0.jar" },
    @{ Name = "Fabric 26.1"; Dir = "fabric-26.1"; Task = "build"; Jar = "fabric-26.1\build\libs\laychenslie-fabric-26.1-2.0.0.jar" },
    @{ Name = "Fabric 26.2"; Dir = "fabric-26.2"; Task = "build"; Jar = "fabric-26.2\build\libs\laychenslie-fabric-26.2-2.0.0.jar" },
    @{ Name = "Fabric 26.3"; Dir = "fabric-26.3"; Task = "build"; Jar = "fabric-26.3\build\libs\laychenslie-fabric-26.3-2.0.0.jar" }
)

$i = 1
foreach ($target in $targets) {
    Write-Host "`n[$i/10] Building $($target.Name)..." -ForegroundColor Yellow
    Push-Location "$root\$($target.Dir)"
    & ".\gradlew.bat" $target.Task
    $code = $LASTEXITCODE
    Pop-Location
    if ($code -ne 0) {
        Write-Error "$($target.Name) build failed with exit code $code"
        exit 1
    }
    $i++
}

$outputDir = "$root\jars"
if (!(Test-Path $outputDir)) {
    New-Item -ItemType Directory -Force -Path $outputDir | Out-Null
}

Write-Host "`n==========================================" -ForegroundColor Green
Write-Host "All modules built successfully!" -ForegroundColor Green
Write-Host "Copying jars to $outputDir..." -ForegroundColor Green
foreach ($target in $targets) {
    Copy-Item "$root\$($target.Jar)" $outputDir -Force
    Write-Host " - $(Split-Path $target.Jar -Leaf)"
}
Write-Host "==========================================" -ForegroundColor Green
