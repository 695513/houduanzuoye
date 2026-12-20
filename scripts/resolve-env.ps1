# 自动探测本机工具路径（Java / Node / MySQL / MySQL 数据目录）
# 用法：powershell -NoProfile -ExecutionPolicy Bypass -File scripts\resolve-env.ps1 java
# 输出：一行路径（找不到时无输出）。可用环境变量覆盖：
#   ZUOYE_JAVA_HOME / JAVA_HOME、NODE_DIR / ZUOYE_NODE_DIR、
#   ZUOYE_MYSQL_HOME / MYSQL_HOME、ZUOYE_MYSQL_DATADIR
param([Parameter(Mandatory = $true)][ValidateSet('java', 'node', 'mysql', 'mysql-data')][string]$Tool)

$ErrorActionPreference = 'Stop'

function Find-JavaHome {
    $cands = @()
    if ($env:ZUOYE_JAVA_HOME) { $cands += $env:ZUOYE_JAVA_HOME }
    if ($env:JAVA_HOME) { $cands += $env:JAVA_HOME }
    $cands += 'C:\Program Files\Java\jdk-21'
    if ($env:ProgramFiles) { $cands += (Join-Path $env:ProgramFiles 'Java\jdk-21') }
    # 常见解压目录 + IDEA 自带 JBR（都是 21）
    $bases = @('C:\Program Files\Java', 'D:\downloads\IJ', 'F:\ruanjian', "$env:LOCALAPPDATA\Programs", "$env:LOCALAPPDATA\JetBrains", 'C:\Program Files\JetBrains')
    foreach ($base in $bases) {
        if (-not $base -or -not (Test-Path $base)) { continue }
        Get-ChildItem $base -Directory -ErrorAction SilentlyContinue | ForEach-Object {
            if ($_.Name -match 'jdk|jre|java') { $cands += $_.FullName }
            if ($_.Name -match 'IntelliJ|IDEA|JetBrains|PyCharm') {
                $cands += $_.FullName
                $cands += (Join-Path $_.FullName 'jbr')
            }
        }
        # 有些目录多套一层（如 ...\IJ\IntelliJ IDEA 2025.3.3\jbr）
        Get-ChildItem $base -Directory -ErrorAction SilentlyContinue | ForEach-Object {
            $cands += (Join-Path $_.FullName 'jbr')
            Get-ChildItem $_.FullName -Directory -ErrorAction SilentlyContinue | ForEach-Object {
                if ($_.Name -match 'jdk|java') { $cands += $_.FullName }
                $cands += (Join-Path $_.FullName 'jbr')
            }
        }
    }
    $wc = Get-Command java.exe -ErrorAction SilentlyContinue
    if ($wc) {
        $cands += (Split-Path -Parent (Split-Path -Parent $wc.Source))
    }
    $seen = @{}
    foreach ($c in $cands) {
        if (-not $c -or $seen.ContainsKey($c)) { continue }
        $seen[$c] = $true
        $exe = Join-Path $c 'bin\java.exe'
        if (-not (Test-Path $exe)) { continue }
        # 注意：java -version 写 stderr，用 cmd 合并输出避免 PowerShell 报 NativeCommandError
        $out = (cmd /c "`"$exe`" -version 2>&1") -join "`n"
        if ($out -match 'version "(\d+)' -and [int]$Matches[1] -ge 17) { return $c }
    }
    return $null
}

function Find-NodeDir {
    $cands = @()
    if ($env:ZUOYE_NODE_DIR) { $cands += $env:ZUOYE_NODE_DIR }
    if ($env:NODE_DIR) { $cands += $env:NODE_DIR }
    $cands += 'F:\ruanjian\nodejs'
    $cands += 'C:\Program Files\nodejs'
    $cands += (Join-Path $env:LOCALAPPDATA 'Programs\nodejs')
    $p = Join-Path $env:LOCALAPPDATA 'Programs\NodeJS'
    if (Test-Path $p) {
        Get-ChildItem $p -Directory -ErrorAction SilentlyContinue | Sort-Object Name -Descending | ForEach-Object { $cands += $_.FullName }
    }
    $wc = Get-Command node.exe -ErrorAction SilentlyContinue
    if ($wc) { $cands += (Split-Path -Parent $wc.Source) }
    $wp = Get-Command npm.cmd -ErrorAction SilentlyContinue
    if ($wp) { $cands += (Split-Path -Parent $wp.Source) }
    foreach ($c in $cands) {
        # 用 .NET Exists 而不是 Test-Path/Join-Path：候选里可能有不存在的盘符（如 F:），Join-Path 会直接抛 DriveNotFound
        if ($c -and [IO.File]::Exists("$c\node.exe") -and [IO.File]::Exists("$c\npm.cmd")) { return $c }
    }
    return $null
}

function Find-MysqlRoot {
    $cands = @()
    if ($env:ZUOYE_MYSQL_HOME) { $cands += $env:ZUOYE_MYSQL_HOME }
    if ($env:MYSQL_HOME) { $cands += $env:MYSQL_HOME }
    $cands += (Join-Path $env:LOCALAPPDATA 'Programs\MySQL\mysql-8.4.9-winx64')
    $cands += 'E:\mysql'
    $cands += 'C:\Program Files\MySQL\MySQL Server 9.0'
    $cands += 'C:\Program Files\MySQL\MySQL Server 8.4'
    $p = Join-Path $env:LOCALAPPDATA 'Programs\MySQL'
    if (Test-Path $p) {
        Get-ChildItem $p -Directory -ErrorAction SilentlyContinue | Sort-Object Name -Descending | ForEach-Object { $cands += $_.FullName }
    }
    $wc = Get-Command mysqld.exe -ErrorAction SilentlyContinue
    if ($wc) { $cands += (Split-Path -Parent (Split-Path -Parent $wc.Source)) }
    foreach ($c in $cands) {
        if ($c -and [IO.File]::Exists("$c\bin\mysqld.exe") -and [IO.File]::Exists("$c\bin\mysql.exe")) { return $c }
    }
    return $null
}

function Find-MysqlData {
    $cands = @()
    if ($env:ZUOYE_MYSQL_DATADIR) { $cands += $env:ZUOYE_MYSQL_DATADIR }
    $cands += (Join-Path $env:USERPROFILE '.book-management\mysql\data')
    $cands += 'G:\zuoye-mysql\data'
    $root = Find-MysqlRoot
    if ($root) { $cands += (Join-Path $root 'data') }
    $cands += 'C:\ProgramData\MySQL\MySQL Server 9.0\Data'
    foreach ($c in $cands) {
        # 判定为数据目录：有 mysql 系统库 + auto.cnf（initialize 生成）
        if ($c -and [IO.Directory]::Exists("$c\mysql") -and [IO.File]::Exists("$c\auto.cnf")) { return $c }
    }
    return $null
}

switch ($Tool) {
    'java' { Find-JavaHome }
    'node' { Find-NodeDir }
    'mysql' { Find-MysqlRoot }
    'mysql-data' { Find-MysqlData }
}
