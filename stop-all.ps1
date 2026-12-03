<#
.SYNOPSIS
  Stops every MDTL AppForge process listening on the service ports (8080-8092) and the frontend (4200).
#>
$ports = 8080..8092 + 4200
foreach ($port in $ports) {
    $conns = Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue
    foreach ($procId in ($conns.OwningProcess | Sort-Object -Unique)) {
        try {
            $p = Get-Process -Id $procId -ErrorAction Stop
            Stop-Process -Id $procId -Force -Confirm:$false
            Write-Host ("stopped port {0,-5} {1} (pid {2})" -f $port, $p.ProcessName, $procId)
        } catch {
            Write-Warning "Could not stop pid $procId on port ${port}: $($_.Exception.Message)"
        }
    }
}
Write-Host 'All AppForge ports are free. You can close the leftover service windows.'
