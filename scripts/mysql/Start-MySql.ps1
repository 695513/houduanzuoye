$ErrorActionPreference = 'Stop'
$resolve = Join-Path (Split-Path -Parent $PSScriptRoot) 'resolve-env.ps1'
if (-not (Test-Path $resolve)) { throw ('resolve-env.ps1 not found: ' + $resolve) }

# 1) 找 mysqld.exe：环境变量 ZUOYE_MYSQL_HOME > %LOCALAPPDATA%\Programs\MySQL\... > E:\mysql > Program Files
$mysqlRoot = & $resolve mysql | Select-Object -First 1
if (-not $mysqlRoot) {
    throw 'MySQL not found (bin\mysqld.exe). Install MySQL 8.x/9.x, or set ZUOYE_MYSQL_HOME to its install folder.'
}
$mysqld = Join-Path $mysqlRoot 'bin\mysqld.exe'

# 2) 3306 已经在监听？是本机 mysqld 就直接用，别的程序占用就报错
$listener = Get-NetTCPConnection -LocalPort 3306 -State Listen -ErrorAction SilentlyContinue | Select-Object -First 1
if ($listener) {
    $server = Get-CimInstance Win32_Process -Filter "ProcessId = $($listener.OwningProcess)" -ErrorAction SilentlyContinue
    if ($server -and $server.Name -ieq 'mysqld.exe') {
        Write-Output 'MySQL is already running at 127.0.0.1:3306 (database: lab_db).'
        exit 0
    }
    throw 'Port 3306 is already used by another application.'
}

# 3) 两种数据目录布局：
#    A) 开发机的 my.ini 布局：%USERPROFILE%\.book-management\mysql\my.ini + app-client.cnf
#    B) 免配置布局：直接 --datadir 启动（root 空密码，数据目录来自 resolve-env.ps1 mysql-data）
$stateDir = $null
$myIni = $null
$dataDir = $null
foreach ($s in @($env:ZUOYE_MYSQL_STATE, (Join-Path $env:USERPROFILE '.book-management\mysql'))) {
    if ($s -and (Test-Path (Join-Path $s 'my.ini'))) { $stateDir = $s; $myIni = Join-Path $s 'my.ini'; break }
}
if (-not $myIni) {
    $dataDir = & $resolve mysql-data | Select-Object -First 1
    if (-not $dataDir) {
        throw 'MySQL data folder not found. Set ZUOYE_MYSQL_DATADIR (e.g. G:\zuoye-mysql\data) to the folder that contains mysql\ and lab_db\.'
    }
}

# 4) 启动（独立进程，后台隐藏窗口）
if ($myIni) {
    $process = Start-Process -FilePath $mysqld -ArgumentList ('--defaults-file="' + $myIni + '"') -WindowStyle Hidden -PassThru
} else {
    $argLine = '--datadir="' + $dataDir + '" --basedir="' + $mysqlRoot + '" --port=3306 --console'
    $logOut = Join-Path $dataDir 'mysql-start.out.log'
    $logErr = Join-Path $dataDir 'mysql-start.err.log'
    $process = Start-Process -FilePath $mysqld -ArgumentList $argLine -WindowStyle Hidden -RedirectStandardOutput $logOut -RedirectStandardError $logErr -PassThru
}
if ($stateDir) {
    $process.Id | Set-Content -LiteralPath (Join-Path $stateDir 'mysql.pid')
}

# 5) 等 3306 端口就绪（最多 30 秒）
$deadline = (Get-Date).AddSeconds(30)
$ready = $false
while ((Get-Date) -lt $deadline) {
    $listen = Get-NetTCPConnection -LocalPort 3306 -State Listen -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($listen) { $ready = $true; break }
    if ($process.HasExited) { break }
    Start-Sleep -Milliseconds 500
}
if (-not $ready) {
    $hint = ''
    if ($myIni) {
        $hint = 'See ' + (Join-Path $stateDir 'mysqld.log')
    } else {
        $hint = 'See ' + $logErr
        if (Test-Path $logErr) {
            $tail = Get-Content $logErr -Tail 8 -ErrorAction SilentlyContinue
            if ($tail) { Write-Host ($tail -join "`n") -ForegroundColor DarkYellow }
        }
    }
    throw ('MySQL did not become ready. ' + $hint)
}
Write-Output 'MySQL is ready at 127.0.0.1:3306 (database: lab_db).'
