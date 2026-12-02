Write-Host "=== TODO: backend + frontend ===" -ForegroundColor Magenta

& "$PSScriptRoot\deploy-backend.ps1"
& "$PSScriptRoot\deploy-frontend.ps1"

Write-Host "=== TODO COMPLETADO ===" -ForegroundColor Green
