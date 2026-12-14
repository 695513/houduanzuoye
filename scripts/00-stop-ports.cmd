@echo off
REM ---------------------------------------------------------------
REM  Kill leftover dev processes on 5173 / 5174 / 8080.
REM  Use this when 03-start-frontend.cmd says "Port 5173 is in use"
REM  but you cannot find the old window to close.
REM  MySQL (3306) is NOT touched.
REM ---------------------------------------------------------------

echo Stopping leftovers on ports 5173 / 5174 / 8080 ...
powershell.exe -NoProfile -ExecutionPolicy Bypass -Command ^
  "foreach ($p in 5173,5174,8080) { $c = Get-NetTCPConnection -LocalPort $p -State Listen -ErrorAction SilentlyContinue | Select-Object -First 1; if ($c) { try { Stop-Process -Id $c.OwningProcess -Force -ErrorAction Stop; Write-Host ('  [killed] port ' + $p + '  PID ' + $c.OwningProcess) } catch { Write-Host ('  [failed] port ' + $p + '  ' + $_.Exception.Message) } } else { Write-Host ('  [free]   port ' + $p) } }"

echo.
echo Done. You can run 02-start-backend.cmd / 03-start-frontend.cmd again.
pause
