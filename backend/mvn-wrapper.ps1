#!/usr/bin/env pwsh
# Maven wrapper - downloads and runs Maven

$ErrorActionPreference = "Stop"

$mavenVersion = "3.9.6"
$mavenHome = Join-Path $env:TEMP "apache-maven-$mavenVersion"
$mavenBin = Join-Path (Join-Path $mavenHome "bin") "mvn.cmd"

if (-not (Test-Path $mavenBin)) {
    Write-Host "Downloading Apache Maven $mavenVersion..." -ForegroundColor Cyan
    
    # Try multiple download sources
    $mavenUrls = @(
        "https://dlcdn.apache.org/maven/maven-3/$mavenVersion/apache-maven-$mavenVersion-bin.zip",
        "https://archive.apache.org/dist/maven/maven-3/$mavenVersion/apache-maven-$mavenVersion-bin.zip",
        "https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/$mavenVersion/apache-maven-$mavenVersion-bin.zip"
    )
    
    $zipFile = Join-Path $env:TEMP "maven-$mavenVersion.zip"
    $downloaded = $false
    
    try {
        foreach ($mavenUrl in $mavenUrls) {
            Write-Host "Trying: $mavenUrl" -ForegroundColor Gray
            try {
                Invoke-WebRequest -Uri $mavenUrl -OutFile $zipFile -UseBasicParsing -TimeoutSec 30
                $downloaded = $true
                Write-Host "Download successful!" -ForegroundColor Green
                break
            } catch {
                Write-Host "  Failed: $_" -ForegroundColor DarkYellow
                continue
            }
        }
        
        if (-not $downloaded) {
            throw "Failed to download Maven from all sources"
        }
        
        Write-Host "Extracting Maven..." -ForegroundColor Cyan
        Expand-Archive -Path $zipFile -DestinationPath $env:TEMP -Force
        Write-Host "Maven installed at: $mavenHome" -ForegroundColor Green
    } catch {
        Write-Host "Error downloading/extracting Maven: $_" -ForegroundColor Red
        exit 1
    }
}

# Run Maven
Write-Host "Running Maven build..." -ForegroundColor Cyan
& "$mavenBin" @args
