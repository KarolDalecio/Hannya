param([ValidateSet('ascii','pontilhismo','areia')][string]$estilo='ascii')
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
java -jar .\HANNYA.jar --all --style $estilo --out saida
if ($LASTEXITCODE -ne 0) { throw 'Falha na exportação. Verifique se o FFmpeg está no PATH.' }
