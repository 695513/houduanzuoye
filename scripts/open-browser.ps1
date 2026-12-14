# 等待服务起来，然后打开浏览器并把它带到前台
# 用法: powershell -File open-browser.ps1 -Url http://localhost:5173/ -Port 5173
#
# 为什么用 HTTP 探测而不是 TCP 连接：
# Vite 默认只监听 IPv6 的 ::1，Java/Tomcat 监听 0.0.0.0，
# 用 127.0.0.1 做 TCP 探测会永远连不上前端（历史 bug）。

param(
    [string]$Url = 'http://localhost:5173/',
    [int]$Port = 5173,
    [int]$TimeoutSec = 90
)

$log = Join-Path $env:TEMP 'open-browser.log'
function Write-Log([string]$msg) {
    $line = "{0}  {1}" -f (Get-Date -Format 'HH:mm:ss'), $msg
    Add-Content -Path $log -Value $line -Encoding UTF8
}

function Test-Service([int]$PortNumber) {
    try {
        $resp = Invoke-WebRequest -Uri ("http://localhost:" + $PortNumber + "/") -UseBasicParsing -TimeoutSec 2
        return ($resp.StatusCode -ge 200 -and $resp.StatusCode -lt 500)
    } catch {
        if ($_.Exception.Response) { return $true }
        return $false
    }
}

$nativeReady = $true
try {
    Add-Type -Namespace Win32 -Name Native -MemberDefinition @'
[DllImport("user32.dll")] public static extern bool SetForegroundWindow(IntPtr hWnd);
[DllImport("user32.dll")] public static extern bool ShowWindow(IntPtr hWnd, int nCmdShow);
[DllImport("user32.dll")] public static extern bool IsIconic(IntPtr hWnd);
'@ -ErrorAction Stop
} catch {
    $nativeReady = $false
    Write-Log "Add-Type failed: $($_.Exception.Message)"
}

Write-Log "start: url=$Url port=$Port"

$deadline = (Get-Date).AddSeconds($TimeoutSec)
$ready = $false
while ((Get-Date) -lt $deadline) {
    if (Test-Service $Port) { $ready = $true; break }
    Start-Sleep -Milliseconds 500
}

Write-Log "service ready=$ready"

try {
    Start-Process $Url -ErrorAction Stop
    Write-Log "Start-Process ok"
} catch {
    Write-Log "Start-Process failed: $($_.Exception.Message)"
    & cmd.exe /c start "" $Url
    Write-Log "fallback cmd start done"
}

Start-Sleep -Milliseconds 1500

if ($nativeReady) {
    $procs = Get-Process -Name msedge, chrome, firefox -ErrorAction SilentlyContinue |
        Where-Object { $_.MainWindowHandle -ne 0 }
    Write-Log "browser windows: $($procs.Count)"
    foreach ($p in $procs) {
        $h = $p.MainWindowHandle
        if ([Win32.Native]::IsIconic($h)) { [void][Win32.Native]::ShowWindow($h, 9) }
        [void][Win32.Native]::SetForegroundWindow($h)
    }
}

Write-Log "done"
exit 0
