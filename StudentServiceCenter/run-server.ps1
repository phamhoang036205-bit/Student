# ============================================================
#  MAY CHU (SERVER) - Quan ly trung tam dich vu sinh vien
#
#  Chay tren MAY A - may co cai MongoDB.
#  May chu giu toan bo du lieu; cac may client noi vao qua mang LAN.
#
#  Cach dung:
#      .\run-server.ps1              -> cong mac dinh 5555
#      .\run-server.ps1 5556         -> doi cong khac
#      .\run-server.ps1 5555 mongodb://127.0.0.1:27017 ten_db
#
#  Yeu cau: JDK 17 tro len, MongoDB dang chay tren chinh may nay.
# ============================================================

$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot

# UTF-8 cho tieng Viet hien dung tren console
chcp 65001 > $null
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
[Console]::InputEncoding  = [System.Text.Encoding]::UTF8
$Host.UI.RawUI.WindowTitle = 'MAY CHU - Quan ly trung tam dich vu sinh vien'

if (-not (Test-Path 'lib\mongodb-driver-sync-5.2.1.jar')) {
    Write-Host '[X] Khong tim thay driver MongoDB trong thu muc lib\'
    Write-Host '    Can 3 file: mongodb-driver-sync, mongodb-driver-core, bson'
    Read-Host 'Enter de dong'
    exit 1
}

# Lan dau chay thi tu tao config.properties tu file mau
if (-not (Test-Path 'config.properties') -and (Test-Path 'config.properties.example')) {
    Copy-Item 'config.properties.example' 'config.properties'
    Write-Host '[i] Da tao config.properties tu file mau - mo ra sua URI neu can.'
}

# May chu bat buoc phai co MongoDB; canh bao som cho de hieu
$svc = Get-Service MongoDB -ErrorAction SilentlyContinue
if ($null -ne $svc -and $svc.Status -ne 'Running') {
    Write-Host "[!] Service MongoDB dang $($svc.Status) - chay: Start-Service MongoDB"
}

# Bien dich
if (-not (Test-Path 'out')) { New-Item -ItemType Directory 'out' | Out-Null }
$nguon = Get-ChildItem -Recurse -Filter *.java src | ForEach-Object { $_.FullName }
# Ghi ASCII: Set-Content -Encoding UTF8 cua PS 5.1 them BOM, javac doc BOM
# thanh mot phan ten file roi bao "Invalid filename".
$nguon | Set-Content 'out\sources.txt' -Encoding ASCII

& javac -nowarn -encoding UTF-8 -cp 'lib\*' -d out '@out\sources.txt'
if ($LASTEXITCODE -ne 0) {
    Write-Host ''
    Write-Host '[X] Bien dich that bai.'
    Read-Host 'Enter de dong'
    exit 1
}

# Nhac mo tuong lua neu chua co rule - client o may khac se bi chan neu thieu
$cong = if ($args.Count -gt 0) { $args[0] } else { '5555' }
$rule = Get-NetFirewallRule -DisplayName 'QLTT Server' -ErrorAction SilentlyContinue
if ($null -eq $rule) {
    Write-Host ''
    Write-Host "[!] Chua mo cong $cong tren tuong lua Windows."
    Write-Host '    May client o may KHAC se khong ket noi duoc (cung may thi van chay).'
    Write-Host '    Mo PowerShell quyen Administrator roi chay:'
    Write-Host "    New-NetFirewallRule -DisplayName 'QLTT Server' -Direction Inbound ``"
    Write-Host "        -LocalPort $cong -Protocol TCP -Action Allow"
    Write-Host ''
}

# Cac tham so -D phai boc trong dau nhay: PowerShell tach "-Dstdout.encoding"
# thanh nhieu doi so neu de tran, lam java hieu sai ten lop chinh.
#
# --add-opens: can cho db4o (storage.type=db4o) - xem giai thich trong run.ps1.
& java '-Dstdout.encoding=UTF-8' '-Dstderr.encoding=UTF-8' '-Dstdin.encoding=UTF-8' `
       '--add-opens' 'java.base/java.time=ALL-UNNAMED' `
       '--add-opens' 'java.base/java.util=ALL-UNNAMED' `
       '--add-opens' 'java.base/java.lang=ALL-UNNAMED' `
       '-cp' 'out;lib\*' 'qltt.MainServer' @args

Read-Host 'Enter de dong'
