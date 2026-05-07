# Verify screen-contract-api with Maven (same as IDEA Bundled Maven + .mvn/maven.config)
# Run from repo root: powershell -ExecutionPolicy Bypass -File .\scripts\verify.ps1

$ErrorActionPreference = "Stop"
$root = Split-Path $PSScriptRoot -Parent
$api = Join-Path $root "screen-contract-api"
$pom = Join-Path $api "pom.xml"
if (-not (Test-Path $pom)) {
    Write-Error "pom.xml not found. Run this script from repo root."
    exit 1
}

function Find-MvnCmd {
    $cmd = Get-Command mvn -ErrorAction SilentlyContinue
    if ($cmd -and $cmd.Source) { return $cmd.Source }

    # Maven Wrapper 下载的发行版（路径含随机目录名，如 apache-maven-3.9.5-bin\<hash>\apache-maven-3.9.5\bin\mvn.cmd）
    $wrapperDists = Join-Path $env:USERPROFILE ".m2\wrapper\dists"
    if (Test-Path $wrapperDists) {
        $w = Get-ChildItem -Path $wrapperDists -Recurse -Filter "mvn.cmd" -ErrorAction SilentlyContinue |
            Where-Object { $_.FullName -match "\\apache-maven-[^\\]+\\bin\\mvn\.cmd$" } |
            Select-Object -First 1
        if ($w) { return $w.FullName }
    }

    $searchRoots = @(
        "$env:LOCALAPPDATA\JetBrains\Toolbox\apps",
        "$env:LOCALAPPDATA\JetBrains",
        "C:\Program Files\JetBrains"
    )
    foreach ($sr in $searchRoots) {
        if (-not (Test-Path $sr)) { continue }
        $hit = Get-ChildItem -Path $sr -Recurse -Filter "mvn.cmd" -ErrorAction SilentlyContinue |
            Where-Object { $_.FullName -match "plugins[\\/]maven[\\/]lib[\\/]maven3[\\/]bin[\\/]mvn\.cmd$" } |
            Select-Object -First 1
        if ($hit) { return $hit.FullName }
    }
    return $null
}

$mvn = Find-MvnCmd
if (-not $mvn -and $env:MVN_CMD -and (Test-Path $env:MVN_CMD)) {
    $mvn = $env:MVN_CMD
}
if (-not $mvn) {
    Write-Host "mvn.cmd not found in PATH or JetBrains folders."
    Write-Host "IDEA: Settings - Build Tools - Maven - copy Maven home path, add \bin to PATH"
    Write-Host "Or set env MVN_CMD to full path of mvn.cmd"
    exit 1
}

Write-Host "Maven: $mvn"
& $mvn -version
Push-Location $api
try {
    & $mvn -q test
    Write-Host "mvn test: OK"
    exit 0
}
finally {
    Pop-Location
}
