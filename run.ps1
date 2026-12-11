$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot

New-Item -ItemType Directory -Force -Path "out" | Out-Null
$sources = Get-ChildItem -Recurse -Path "src\main\java" -Filter "*.java" | ForEach-Object { $_.FullName }

Write-Host "Compiling Purchezo Java backend..." -ForegroundColor Cyan
javac -encoding UTF-8 -d "out" $sources

Write-Host "Starting Purchezo server on http://localhost:8080 ..." -ForegroundColor Green
java -cp "out" com.purchezo.PurchezoApplication @args
