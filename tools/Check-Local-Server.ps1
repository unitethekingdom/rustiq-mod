$ErrorActionPreference = 'Stop'
$projectRoot = [IO.Path]::GetFullPath((Split-Path -Parent $PSScriptRoot))
$listener = Get-NetTCPConnection -LocalPort 25565 -State Listen -ErrorAction SilentlyContinue | Select-Object -First 1
if (-not $listener) { exit 0 }
$service = Get-CimInstance Win32_Process -Filter "ProcessId=$($listener.OwningProcess)"
if ($service.CommandLine -and $service.CommandLine.Contains($projectRoot) -and $service.CommandLine.Contains('-Drustiq.localServer=true') -and -not $service.CommandLine.Contains('-Drustiq.multiplayerQA=true')) {
    Write-Host 'Локальный сервер Rustiq уже работает. Подключайся через меню Играть.'
    exit 10
}
Write-Host 'Порт 25565 уже занят другим приложением. Сервер не запущен.'
exit 1
