$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
New-Item -ItemType Directory -Force build | Out-Null
javac --release 17 -encoding UTF-8 -d build src/Hannya.java
if ($LASTEXITCODE -ne 0) { throw 'Falha ao compilar Hannya.java' }
New-Item -ItemType Directory -Force build/assets | Out-Null
Copy-Item assets/*.rgb.gz build/assets/ -Force
jar --create --file HANNYA.jar --main-class Hannya -C build .
if ($LASTEXITCODE -ne 0) { throw 'Falha ao criar o JAR' }
Write-Host 'HANNYA.jar compilado com todos os mapas incorporados.' -ForegroundColor Green
