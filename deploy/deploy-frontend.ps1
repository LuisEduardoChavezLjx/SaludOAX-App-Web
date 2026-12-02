$User = "luis-sex"
$VpsHost = "68.155.154.235"
$VPS = "$User@$VpsHost"
$HOME_VPS = "/home/raciel-azure"

Write-Host "=== FRONTEND: build ===" -ForegroundColor Cyan
Set-Location "$PSScriptRoot\..\frontend"
$env:VITE_API_BASE_URL = "/api"
npx vite build --logLevel error

Write-Host "=== FRONTEND: upload ===" -ForegroundColor Cyan
scp -r dist\* "$VPS`:/tmp/saludoax-web/"

Write-Host "=== FRONTEND: deploy ===" -ForegroundColor Cyan
ssh -t "$VPS" "sudo rsync -a --delete /tmp/saludoax-web/ /var/www/saludoax/ && sudo chown -R www-data:www-data /var/www/saludoax && rm -rf /tmp/saludoax-web/"

Write-Host "=== VERIFICAR ===" -ForegroundColor Cyan
ssh "$VPS" "curl -s -o /dev/null -w '%{http_code}\n' https://saludoax.me"

Write-Host "=== LISTO ===" -ForegroundColor Green
