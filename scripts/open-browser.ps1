# 等待指定端口开始监听，然后打开浏览器（默认浏览器 = Edge）
# 用法: powershell -File open-browser.ps1 -Url http://localhost:5173/ -Port 5173

param(
    [string]$Url = 'http://localhost:5173/',
    [int]$Port = 5173,
    [int]$TimeoutSec = 90
)

$deadline = (Get-Date).AddSeconds($TimeoutSec)

while ((Get-Date) -lt $deadline) {
    $client = New-Object System.Net.Sockets.TcpClient
    try {
        $iar = $client.BeginConnect('127.0.0.1', $Port, $null, $null)
        if ($iar.AsyncWaitHandle.WaitOne(300) -and $client.Connected) {
            $client.EndConnect($iar)
            $client.Close()
            Start-Process $Url
            exit 0
        }
    } catch {
        # 端口还没起来，继续等
    } finally {
        try { $client.Close() } catch { }
    }
    Start-Sleep -Milliseconds 500
}

# 超时也尝试打开一次，避免用户以为脚本没反应
Start-Process $Url
exit 0
