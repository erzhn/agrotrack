# Проверка и запуск AgroTrack одной командой (Windows, нужен только Docker Desktop).
# Создаёт .env, прогоняет тесты, поднимает приложение и пишет журнал в check.log.

$ErrorActionPreference = 'Continue'
try { [Console]::OutputEncoding = [System.Text.Encoding]::UTF8 } catch { }

$root = Split-Path -Parent $PSScriptRoot
Set-Location -LiteralPath $root
$log = Join-Path $root 'check.log'
Set-Content -LiteralPath $log -Encoding UTF8 -Value "AgroTrack, проверка $(Get-Date -Format 'yyyy-MM-dd HH:mm:ss')"

function Say([string]$text) {
    Write-Host $text
    Add-Content -LiteralPath $log -Encoding UTF8 -Value $text
}

function Stop-Check([string]$text) {
    Say ''
    Say "ОСТАНОВКА: $text"
    Say "Журнал: $log"
    exit 1
}

# Запускает docker, показывает вывод и возвращает код завершения.
function Invoke-Docker([string[]]$arguments) {
    & docker @arguments 2>&1 | ForEach-Object { Say "$_" }
    return $LASTEXITCODE
}

function New-Password {
    $alphabet = 'ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789'
    $bytes = New-Object byte[] 20
    $generator = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    $generator.GetBytes($bytes)
    $generator.Dispose()
    return -join ($bytes | ForEach-Object { $alphabet[$_ % $alphabet.Length] })
}

function Test-PortFree([int]$port) {
    $listener = New-Object System.Net.Sockets.TcpListener([System.Net.IPAddress]::Loopback, $port)
    try {
        $listener.Start()
        return $true
    } catch {
        return $false
    } finally {
        $listener.Stop()
    }
}

Say '1/4. Docker'
if (-not (Get-Command docker -ErrorAction SilentlyContinue)) {
    Stop-Check 'Docker не найден. Установите Docker Desktop и запустите файл ещё раз.'
}
& docker info 2>&1 | Out-Null
if ($LASTEXITCODE -ne 0) {
    Stop-Check 'Docker установлен, но не запущен. Откройте Docker Desktop, дождитесь запуска и повторите.'
}
Say 'Docker работает.'

Say ''
Say '2/4. Файл .env'
$envFile = Join-Path $root '.env'
$secrets = 'DB_PASSWORD', 'RABBITMQ_PASSWORD', 'ADMIN_PASSWORD', 'DISPATCHER_PASSWORD', 'DEMO_KEY_SEED'
if (Test-Path -LiteralPath $envFile) {
    # Новые версии проекта добавляют переменные. Дописываем недостающие, остальное не трогаем.
    $current = [System.IO.File]::ReadAllText($envFile)
    $missing = @()
    foreach ($line in [System.IO.File]::ReadAllLines((Join-Path $root '.env.example'))) {
        if ($line -match '^([A-Z_]+)=(.*)$' -and $current -notmatch "(?m)^$($Matches[1])=") {
            $null = $line -match '^([A-Z_]+)=(.*)$'
            $value = $Matches[2]
            if ($secrets -contains $Matches[1]) { $value = New-Password }
            $missing += "$($Matches[1])=$value"
        }
    }
    if ($missing.Count -gt 0) {
        $text = $current.TrimEnd() + "`n" + ($missing -join "`n") + "`n"
        [System.IO.File]::WriteAllText($envFile, $text, (New-Object System.Text.UTF8Encoding($false)))
        Say "В .env добавлены новые переменные: $(($missing | ForEach-Object { $_.Split('=')[0] }) -join ', ')."
    } else {
        Say 'Файл .env уже есть, оставляю его без изменений.'
    }
} else {
    & docker volume inspect agrotrack_db-data 2>&1 | Out-Null
    if ($LASTEXITCODE -eq 0) {
        Stop-Check 'Есть база от прошлого запуска, а файла .env с её паролем нет. Верните прежний .env или удалите базу: docker volume rm agrotrack_db-data'
    }

    $port = 5432
    while (-not (Test-PortFree $port)) { $port++ }

    $text = [System.IO.File]::ReadAllText((Join-Path $root '.env.example'))
    foreach ($name in $secrets) {
        $text = $text -replace "(?m)^$name=[ \t]*(?=\r?$)", "$name=$(New-Password)"
    }
    $text = $text -replace '(?m)^DB_PORT=\d+', "DB_PORT=$port"
    # Без BOM: иначе Docker Compose не прочитает первую строку.
    [System.IO.File]::WriteAllText($envFile, $text, (New-Object System.Text.UTF8Encoding($false)))
    Say "Создан .env со случайными паролями. Порт базы: $port."
}

Say ''
Say '3/4. Сборка и тесты (первый раз скачиваются библиотеки, это дольше)'
$code = Invoke-Docker @(
    'run', '--rm',
    '-v', "${root}:/src",
    '-v', 'agrotrack-maven:/root/.m2',
    '-v', '/var/run/docker.sock:/var/run/docker.sock',
    '-e', 'TESTCONTAINERS_HOST_OVERRIDE=host.docker.internal',
    '-w', '/src',
    'maven:3.9-eclipse-temurin-21',
    'mvn', '-B', '-ntp', 'verify'
)
if ($code -ne 0) {
    Stop-Check 'Сборка или тесты завершились с ошибкой.'
}
$summary = Select-String -LiteralPath $log -Pattern 'Tests run: \d+, Failures: \d+, Errors: \d+, Skipped: \d+' |
    Select-Object -Last 1
$tests = 'число тестов не найдено в журнале'
if ($summary) { $tests = $summary.Matches[0].Value }

Say ''
Say '4/4. Запуск приложения'
$code = Invoke-Docker @('compose', 'up', '--build', '-d')
if ($code -ne 0) {
    Stop-Check 'Контейнеры не запустились. Частая причина: порт 8080, 5672 или 15672 занят другой программой.'
}

$ready = $false
for ($i = 0; $i -lt 60 -and -not $ready; $i++) {
    try {
        $response = Invoke-WebRequest -Uri 'http://localhost:8080/actuator/health' -UseBasicParsing -TimeoutSec 3
        $ready = $response.StatusCode -eq 200
    } catch {
        Start-Sleep -Seconds 2
    }
}
if (-not $ready) {
    Invoke-Docker @('compose', 'logs', '--tail', '80', 'app') | Out-Null
    Stop-Check 'Приложение не ответило за две минуты.'
}

Say ''
Say 'ИТОГ: всё работает.'
Say "Тесты: $tests"
Say 'Адрес: http://localhost:8080'
Say 'Логины и пароли лежат в файле .env.'
Say 'Показать 25 машин: docker compose --profile demo up --build'
Say 'Остановить: docker compose --profile demo down'
try { Start-Process 'http://localhost:8080' -ErrorAction Stop } catch { }
