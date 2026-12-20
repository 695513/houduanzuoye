# 本地环境自检：演示/启动前跑一遍，看哪一项没准备好
# 由 05-check-env.cmd 调用

$root = Split-Path -Parent $PSScriptRoot
$ok = 0
$bad = 0
$resolver = Join-Path $PSScriptRoot 'resolve-env.ps1'

function Line($status, $name, $hint) {
    if ($status) {
        Write-Host ("  [OK]   " + $name)
        $script:ok++
    } else {
        Write-Host ("  [FAIL] " + $name) -ForegroundColor Red
        if ($hint) { Write-Host ("         -> " + $hint) -ForegroundColor Yellow }
        $script:bad++
    }
}

Write-Host ""
Write-Host "==== 环境自检 ====" -ForegroundColor Cyan
Write-Host ""

# 1. JDK 21（自动探测：C:\Program Files\Java\jdk-21、IDEA 自带 JBR、环境变量）
$javaHome = & $resolver java
$jdk = if ($javaHome) { Join-Path $javaHome 'bin\java.exe' } else { '' }
Line ($jdk -and (Test-Path $jdk)) ("JDK 17+ 存在" + $(if ($jdk) { "（$jdk）" } else { '' })) "装 JDK 21，或设置环境变量 ZUOYE_JAVA_HOME / JAVA_HOME"

if (Test-Path $jdk) {
    $ver = (& $jdk -version 2>&1 | Select-Object -First 1)
    Line ($ver -match '21') "JDK 版本为 21（$ver）" "PATH 上的 java 可能是 1.8，必须用 JDK 21 跑 Spring Boot 3"
}

# 2. MySQL 端口
$mysqlListen = Get-NetTCPConnection -LocalPort 3306 -State Listen -ErrorAction SilentlyContinue
Line ($null -ne $mysqlListen) "MySQL 正在监听 3306" "双击 scripts\01-start-mysql.cmd"

# 3. 后端 jar
$jar = Join-Path $root "backend\target\lab-equipment-0.0.1-SNAPSHOT.jar"
Line (Test-Path $jar) "后端 jar 已打包" "cd backend; mvn package -DskipTests（或 IDEA Maven package）"

# 4. 数据库配置
$cfg = Join-Path $root "backend\application-local.yml"
Line (Test-Path $cfg) "application-local.yml 已存在" "copy backend\application-local.example.yml backend\application-local.yml 并填密码"

# 5. 前端依赖
$nm = Join-Path $root "frontend\node_modules"
Line (Test-Path $nm) "前端依赖已安装（node_modules）" "cd frontend; npm install"

# 6. Node
$nodeDir = & $resolver node
$npm = if ($nodeDir) { Join-Path $nodeDir 'npm.cmd' } else { '' }
Line ($npm -and (Test-Path $npm)) ("Node/npm 存在" + $(if ($npm) { "（$npm）" } else { '' })) "装 Node 18+，或设置环境变量 NODE_DIR"

# 7. 数据库连通性（有配置和 mysql 客户端才测）
if ((Test-Path $cfg) -and $mysqlListen) {
    $pw = (Select-String -Path $cfg -Pattern '^\s*password:\s*(\S+)\s*$').Matches
    $mysqlRoot = & $resolver mysql
    $client = if ($mysqlRoot) { Join-Path $mysqlRoot 'bin\mysql.exe' } else { '' }
    if ($pw.Count -gt 0 -and $client -and (Test-Path $client)) {
        $env:MYSQL_PWD = $pw[0].Groups[1].Value
        $out = & $client -u lab_app --host=127.0.0.1 --batch --skip-column-names -e "SELECT COUNT(*) FROM lab_db.sys_user;" 2>&1
        if ($LASTEXITCODE -eq 0) {
            Line $true ("数据库连接正常（lab_db.sys_user 有 " + ($out -join "").Trim() + " 条）")
        } else {
            $msg = ($out -join " ").Trim()
            Line $false "数据库连接失败：$msg" "检查密码是否与 application-local.yml 一致；或先跑 db/create-app-user.sql"
        }
        Remove-Item Env:\MYSQL_PWD -ErrorAction SilentlyContinue
    }
}

# 8. 端口占用
foreach ($port in 8080, 5173) {
    $c = Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($c) {
        Write-Host ("  [INFO] 端口 " + $port + " 已被占用（PID " + $c.OwningProcess + "），若启动报错先双击 00-stop-ports.cmd") -ForegroundColor DarkGray
    } else {
        Write-Host ("  [INFO] 端口 " + $port + " 空闲") -ForegroundColor DarkGray
    }
}

Write-Host ""
if ($bad -eq 0) {
    Write-Host "全部通过，可以按 01 -> 02 -> 03 启动" -ForegroundColor Green
} else {
    Write-Host ("有 " + $bad + " 项没准备好，按上面黄色提示处理") -ForegroundColor Yellow
}
Write-Host ""
