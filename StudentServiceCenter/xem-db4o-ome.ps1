# ============================================================
#  Mo file qltt.db4o bang ObjectManager (OME) - dung de demo cho
#  giang vien voi giao dien do hoa thay vi console.
#
#  Vi sao khong chi "java -jar ObjectManager.jar" nhu binh thuong:
#  cac ban ghi luu trong qltt.db4o la lop long private cua chinh
#  chuong trinh (Db4oStore$BanGhiSinhVien...), khong nam trong
#  ObjectManager.jar hay lib cua no, nen OME mo duoc file nhung
#  khong "resolve" duoc kieu du lieu -> cay object rong.
#
#  Cach nay them thu muc out\ (class da bien dich cua chuong trinh
#  chinh) vao classpath TRUOC ObjectManager.jar, va goi thang toi
#  Main-Class cua OME thay vi dung -jar (vi -jar bo qua moi -cp
#  truyen kem, chi dung Class-Path khai trong MANIFEST.MF).
#
#  Cach dung:
#      .\xem-db4o-ome.ps1
# ============================================================

$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot

# Bien dich truoc de out\ co du cac lop Db4oStore$BanGhi*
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

$omeDir = Join-Path (Split-Path $PSScriptRoot -Parent) 'OME Java'
if (-not (Test-Path $omeDir)) {
    Write-Host "[X] Khong tim thay thu muc OME Java canh StudentServiceCenter: $omeDir"
    Read-Host 'Enter de dong'
    exit 1
}

$classpath = @(
    'out',
    (Join-Path $omeDir 'ObjectManager.jar'),
    (Join-Path $omeDir 'lib\*')
) -join ';'

Write-Host "[i] Mo ObjectManager voi classpath co san cac lop cua chuong trinh..."
Write-Host "[i] Trong OME: File > Open, chon file qltt.db4o o day: $PSScriptRoot\qltt.db4o"
Write-Host ''

& java '--add-opens' 'java.base/java.time=ALL-UNNAMED' `
       '--add-opens' 'java.base/java.util=ALL-UNNAMED' `
       '--add-opens' 'java.base/java.lang=ALL-UNNAMED' `
       '--add-exports' 'java.desktop/com.sun.java.swing.plaf.windows=ALL-UNNAMED' `
       '-cp' $classpath 'com.db4o.objectManager.v2.Dashboard'
