#!/usr/bin/env pwsh
# Run script for Cloud Storage Backend

$ErrorActionPreference = "Stop"

$projectDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$targetDir = Join-Path $projectDir "target"
$envFile = Join-Path $projectDir ".env"

Write-Host "Starting Cloud Storage Backend..." -ForegroundColor Cyan

# Load environment variables from .env file
if (Test-Path $envFile) {
    Write-Host "Loading environment variables from .env..." -ForegroundColor Yellow
    Get-Content $envFile | ForEach-Object {
        if ($_ -match '^\s*([^#][^=]*?)\s*=\s*(.*)$') {
            $key = $matches[1].Trim()
            $value = $matches[2].Trim()
            if ($value -match '^".*"$' -or $value -match "^'.*'$") {
                $value = $value.Substring(1, $value.Length - 2)
            }
            [System.Environment]::SetEnvironmentVariable($key, $value)
            if ($key -notmatch "PASSWORD|SECRET") {
                Write-Host "  $key = $value" -ForegroundColor DarkGreen
            } else {
                Write-Host "  $key = ***" -ForegroundColor DarkGreen
            }
        }
    }
}

# Find the JAR file
$jarFile = Get-ChildItem -Path $targetDir -Filter "*.jar" -Exclude "*original*", "*sources*" | Where-Object { $_.Name -match "cloud-meta-storage-backend" } | Select-Object -First 1

if (-not $jarFile) {
    Write-Host "Error: JAR file not found in $targetDir" -ForegroundColor Red
    Write-Host "Please run 'build.ps1' first" -ForegroundColor Yellow
    exit 1
}

Write-Host "`nRunning: java -jar `"$($jarFile.FullName)`"" -ForegroundColor Green
Write-Host "`nApplication will start on: http://localhost:8080" -ForegroundColor Cyan
Write-Host "API Documentation: http://localhost:8080/swagger-ui.html" -ForegroundColor Cyan
Write-Host "`n" -ForegroundColor Green

# Run the application
& java -jar "$($jarFile.FullName)"
