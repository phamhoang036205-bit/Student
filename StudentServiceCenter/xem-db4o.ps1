# ============================================================
#  XEM DU LIEU DB4O - dung de demo cho giang vien
#
#  In toan bo du lieu dang co trong file db4o (mac dinh qltt.db4o)
#  ra man hinh, da noi quan he (sinh vien - yeu cau - nhan vien...).
#
#  Cach dung:
#      .\xem-db4o.ps1                  -> doc qltt.db4o canh chuong trinh
#      .\xem-db4o.ps1 duong\dan\khac.db4o
# ============================================================

$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot

chcp 65001 > $null
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
[Console]::InputEncoding  = [System.Text.Encoding]::UTF8
$Host.UI.RawUI.WindowTitle = 'Xem du lieu db4o'

if (-not (Test-Path 'out')) { New-Item -ItemType Directory 'out' | Out-Null }
$nguon = Get-ChildItem -Recurse -Filter *.java src | ForEach-Object { $_.FullName }
$nguon | Set-Content 'out\sources.txt' -Encoding ASCII

& javac -nowarn -encoding UTF-8 -cp 'lib\*' -d out '@out\sources.txt'
if ($LASTEXITCODE -ne 0) {
    Write-Host ''
    Write-Host '[X] Bien dich that bai.'
    Read-Host 'Enter de dong'
    exit 1
}

# --add-opens: db4o dung reflection de doc/ghi truc tiep cac truong private
# cua LocalDate va cac lop JDK khac - xem giai thich trong run.ps1.
& java '-Dstdout.encoding=UTF-8' '-Dstderr.encoding=UTF-8' '-Dstdin.encoding=UTF-8' `
       '--add-opens' 'java.base/java.time=ALL-UNNAMED' `
       '--add-opens' 'java.base/java.util=ALL-UNNAMED' `
       '--add-opens' 'java.base/java.lang=ALL-UNNAMED' `
       '-cp' 'out;lib\*' 'qltt.XemDb4o' @args

Read-Host 'Enter de dong'
