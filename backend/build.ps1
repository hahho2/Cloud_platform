#!/usr/bin/env pwsh
# Build script for Cloud Storage Backend

$ErrorActionPreference = "Stop"

$projectDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$targetDir = Join-Path $projectDir "target"

Write-Host "Building Cloud Storage Backend..." -ForegroundColor Cyan

# Change to project directory
Push-Location $projectDir

try {
    # Try to find Maven in system PATH
    $mvnCmd = Get-Command mvn -ErrorAction SilentlyContinue
    
    if ($mvnCmd) {
        Write-Host "Found Maven: $($mvnCmd.Source)" -ForegroundColor Green
        & mvn clean package -DskipTests
    } else {
        Write-Host "Maven not found in PATH. Downloading..." -ForegroundColor Yellow
        $mvnWrapperPath = Join-Path $projectDir "mvn-wrapper.ps1"
        if (Test-Path $mvnWrapperPath) {
            & $mvnWrapperPath clean package -DskipTests
        } else {
            Write-Host "Error: Maven wrapper script not found!" -ForegroundColor Red
            exit 1
        }
    }
    
    if ($LASTEXITCODE -eq 0) {
        Write-Host "`nBuild completed successfully!" -ForegroundColor Green
        $jarFile = Get-ChildItem -Path $targetDir -Filter "*.jar" | Select-Object -First 1
        if ($jarFile) {
            Write-Host "JAR file created: $($jarFile.FullName)" -ForegroundColor Green
            Write-Host "`nTo run the application, execute:" -ForegroundColor Cyan
            Write-Host "java -jar `"$($jarFile.FullName)`"" -ForegroundColor Yellow
        }
    } else {
        Write-Host "Build failed with exit code: $LASTEXITCODE" -ForegroundColor Red
        exit 1
    }
}
finally {
    Pop-Location
}
