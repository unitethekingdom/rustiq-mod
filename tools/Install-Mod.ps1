param([Parameter(Mandatory=$true)][string]$GameDirectory)
$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
$jar = Join-Path $projectRoot 'build\libs\rustiq-0.8.29.jar'
if (-not (Test-Path -LiteralPath $jar)) { throw 'Сначала запустите gradlew.bat build.' }
$mods = Join-Path ([IO.Path]::GetFullPath($GameDirectory)) 'mods'
New-Item -ItemType Directory -Path $mods -Force | Out-Null
foreach ($oldVersion in @('0.1.0','0.2.0','0.3.0','0.4.0','0.5.0','0.6.0','0.6.1','0.6.2','0.7.0','0.7.1','0.8.0','0.8.1','0.8.2','0.8.3','0.8.4','0.8.5','0.8.6','0.8.7','0.8.8','0.8.9','0.8.10','0.8.11','0.8.12','0.8.13','0.8.14','0.8.15','0.8.16','0.8.17','0.8.18','0.8.19','0.8.20','0.8.21','0.8.22','0.8.23','0.8.24','0.8.25','0.8.26','0.8.27','0.8.28')) {
    foreach ($prefix in @('rustcraft','rustiq')) {
        $previous = Join-Path $mods "$prefix-$oldVersion.jar"
        if (Test-Path -LiteralPath $previous) { Move-Item -LiteralPath $previous -Destination (Join-Path $mods "$prefix-$oldVersion.jar.disabled") -Force }
    }
}
Copy-Item -LiteralPath $jar -Destination (Join-Path $mods 'rustiq-0.8.29.jar') -Force
$api = Join-Path $mods 'fabric-api-0.116.17+1.21.1.jar'
if (-not (Test-Path -LiteralPath $api)) {
    Invoke-WebRequest 'https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/0.116.17+1.21.1/fabric-api-0.116.17+1.21.1.jar' -OutFile $api
}
Write-Host "Мод установлен в $mods. Выберите Minecraft 1.21.1 с Fabric Loader 0.16.0 или новее."
