# ============================================================
#  Bien dich va chay chuong trinh Quan ly trung tam dich vu SV
#  --- CHE DO MOT MAY (khong qua mang) ---
#
#  Chuong trinh co 3 cach chay:
#      .\run.ps1          -> mot may: giao dien + du lieu + MongoDB chung 1 tien trinh
#      .\run-server.ps1   -> MAY CHU  (may A, co MongoDB)
#      .\run-client.ps1   -> MAY CLIENT (may B, noi vao may A qua LAN)
#
#  File nay la che do mot may, giu nguyen nhu ban dau - tien de tu kiem tra
#  nghiep vu ma khong can dung toi mang.
#
#  Vi sao dung PowerShell chu khong phai .bat: cua so cmd.exe tren may
#  nay bi ep dung font raster "Terminal" (khong co dai Vietnamese
#  Extended U+1EA0-U+1EF9) nen chu ra "Qu?n ly". Cua so PowerShell dung
#  Consolas nen tieng Viet hien dung.
#
#  Yeu cau: JDK 17 tro len, MongoDB dang chay.
# ============================================================

$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot

# UTF-8 cho ca luong ra va luong vao
chcp 65001 > $null
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
[Console]::InputEncoding  = [System.Text.Encoding]::UTF8
$Host.UI.RawUI.WindowTitle = 'Quan ly trung tam dich vu sinh vien dai hoc'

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

# Canh bao neu service MongoDB khong chay
$svc = Get-Service MongoDB -ErrorAction SilentlyContinue
if ($null -ne $svc -and $svc.Status -ne 'Running') {
    Write-Host "[!] Service MongoDB dang $($svc.Status) - chay: Start-Service MongoDB"
}

# Bien dich
if (-not (Test-Path 'out')) { New-Item -ItemType Directory 'out' | Out-Null }
$nguon = Get-ChildItem -Recurse -Filter *.java src | ForEach-Object { $_.FullName }
# Ghi bang ASCII: Set-Content -Encoding UTF8 cua PowerShell 5.1 them BOM,
# ma javac doc BOM thanh mot phan ten file roi bao "Invalid filename".
$nguon | Set-Content 'out\sources.txt' -Encoding ASCII

& javac -nowarn -encoding UTF-8 -cp 'lib\*' -d out '@out\sources.txt'
if ($LASTEXITCODE -ne 0) {
    Write-Host ''
    Write-Host '[X] Bien dich that bai.'
    Read-Host 'Enter de dong'
    exit 1
}

# Cac tham so -D phai boc trong dau nhay: PowerShell tach "-Dstdout.encoding"
# thanh nhieu doi so neu de tran, lam java hieu sai ten lop chinh.
#
# --add-opens: can cho db4o (storage.type=db4o) - thu vien nay dung reflection
# de doc/ghi truc tiep cac truong private cua LocalDate va cac lop JDK khac,
# ma tu Java 9 tro di module java.base mac dinh khong cho phep ("opens") viec
# do. Khong anh huong gi khi dung MongoDB (mac dinh).
& java '-Dstdout.encoding=UTF-8' '-Dstderr.encoding=UTF-8' '-Dstdin.encoding=UTF-8' `
       '--add-opens' 'java.base/java.time=ALL-UNNAMED' `
       '--add-opens' 'java.base/java.util=ALL-UNNAMED' `
       '--add-opens' 'java.base/java.lang=ALL-UNNAMED' `
       '-cp' 'out;lib\*' 'qltt.Main' @args

Read-Host 'Enter de dong'
