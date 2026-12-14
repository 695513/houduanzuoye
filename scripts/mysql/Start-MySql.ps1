$ErrorActionPreference = 'Stop'
$mysqlRoot = Join-Path $env:LOCALAPPDATA 'Programs\MySQL\mysql-8.4.9-winx64'
$mysqlState = Join-Path $env:USERPROFILE '.book-management\mysql'
$listener = Get-NetTCPConnection -LocalPort 3306 -State Listen -ErrorAction SilentlyContinue | Select-Object -First 1
if ($listener) {
    $server = Get-CimInstance Win32_Process -Filter "ProcessId = $($listener.OwningProcess)"
    if ($server.ExecutablePath -ne (Join-Path $mysqlRoot 'bin\mysqld.exe')) {
        throw 'Port 3306 is already used by another application.'
    }
} else {
    $process = Start-Process -FilePath (Join-Path $mysqlRoot 'bin\mysqld.exe') -ArgumentList ('--defaults-file="' + (Join-Path $mysqlState 'my.ini') + '"') -WindowStyle Hidden -PassThru
    $process.Id | Set-Content -LiteralPath (Join-Path $mysqlState 'mysql.pid')
}
$deadline = (Get-Date).AddSeconds(30)
do {
    $ready = $false
    try {
        & (Join-Path $mysqlRoot 'bin\mysql.exe') ('--defaults-extra-file=' + (Join-Path $mysqlState 'app-client.cnf')) --connect-timeout=2 --batch --skip-column-names --execute='SELECT 1;' 2>$null | Out-Null
        $ready = $LASTEXITCODE -eq 0
    } catch {
        $ready = $false
    }
    if ($ready) {
        Write-Output 'MySQL is ready at 127.0.0.1:3306 (database: springtest).'
        exit 0
    }
    Start-Sleep -Milliseconds 500
} while ((Get-Date) -lt $deadline)
throw ('MySQL did not become ready. See ' + (Join-Path $mysqlState 'mysqld.log'))
