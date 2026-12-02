$User = "luis-sex"
$VpsHost = "68.155.154.235"
$VPS = "$User@$VpsHost"
$JAR = "target/backend-0.1.0.jar"
$HOME_VPS = "/home/raciel-azure"

Write-Host "=== BACKEND: package ===" -ForegroundColor Cyan
Set-Location "$PSScriptRoot\..\backend"
.\mvnw.cmd clean package -DskipTests -q

Write-Host "=== BACKEND: upload ===" -ForegroundColor Cyan
scp $JAR "$VPS`:/tmp/backend.jar.new"

Write-Host "=== BACKEND: deploy ===" -ForegroundColor Cyan
ssh -t "$VPS" "sudo mv /tmp/backend.jar.new $HOME_VPS/saludoax/app/backend.jar && sudo systemctl restart saludoax-backend"

Write-Host "=== VERIFICAR ===" -ForegroundColor Cyan
ssh "$VPS" "curl -s -o /dev/null -w '%{http_code}\n' https://saludoax.me/api/especialidades"

Write-Host "=== LISTO ===" -ForegroundColor Green
