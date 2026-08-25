# ============================================================
#  Bien dich va chay chuong trinh Quan ly trung tam dich vu SV
#
#  Vi sao dung PowerShell chu khong phai .bat: cua so cmd.exe tren may
#  nay bi ep dung font raster "Terminal" (khong co dai Vietnamese
#  Extended U+1EA0-U+1EF9) nen chu ra "Qu?n ly". Cua so PowerShell dung
#  Consolas nen tieng Viet hien dung.
#
#  Du an dung Maven. Script tu tim mvn theo thu tu:
#      1. mvn co trong PATH
#      2. Maven di kem NetBeans (khong can cai Maven rieng)
#  Neu khong tim thay ca hai thi bao loi kem huong dan.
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

# ---------- Tim Maven ----------
# NetBeans cai kem Maven trong thu muc java/maven/bin, dung duoc luon
# ma khong can cai Maven rieng va them vao PATH.
function Tim-Maven {
    $trongPath = Get-Command mvn -ErrorAction SilentlyContinue
    if ($null -ne $trongPath) { return $trongPath.Source }

    $thuMucTim = @(
        "$env:ProgramFiles\NetBeans*\netbeans\java\maven\bin\mvn.cmd"
        "$env:ProgramFiles\NetBeans*\java\maven\bin\mvn.cmd"
        "${env:ProgramFiles(x86)}\NetBeans*\java\maven\bin\mvn.cmd"
        "$env:LOCALAPPDATA\Programs\NetBeans*\netbeans\java\maven\bin\mvn.cmd"
    )
    foreach ($mau in $thuMucTim) {
        $tim = Get-ChildItem -Path $mau -ErrorAction SilentlyContinue |
               Sort-Object FullName -Descending | Select-Object -First 1
        if ($null -ne $tim) { return $tim.FullName }
    }
    return $null
}

$mvn = Tim-Maven
if ($null -eq $mvn) {
    Write-Host '[X] Khong tim thay Maven.'
    Write-Host ''
    Write-Host '    Chon mot trong hai cach:'
    Write-Host '      1. Mo du an bang NetBeans (File > Open Project) - NetBeans co san Maven'
    Write-Host '      2. Cai Maven roi them vao PATH: https://maven.apache.org/download.cgi'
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

# ---------- Bien dich ----------
# Lan dau chay se lau vi Maven tai driver MongoDB tu Maven Central ve ~\.m2
# (can mang). Nhung lan sau lay tu cache nen nhanh va chay duoc offline.
if (-not (Test-Path 'target\student-service-center.jar')) {
    Write-Host '[i] Lan dau bien dich - Maven dang tai thu vien, can ket noi mang...'
}

& $mvn -q --batch-mode package
if ($LASTEXITCODE -ne 0) {
    Write-Host ''
    Write-Host '[X] Bien dich that bai.'
    Read-Host 'Enter de dong'
    exit 1
}

# ---------- Chay ----------
# Chay tu file jar da gop san thu vien, khong phai dung -cp voi lib\* nua.
# Cac tham so -D phai boc trong dau nhay: PowerShell tach "-Dstdout.encoding"
# thanh nhieu doi so neu de tran, lam java hieu sai ten lop chinh.
& java '-Dstdout.encoding=UTF-8' '-Dstderr.encoding=UTF-8' '-Dstdin.encoding=UTF-8' `
       '-jar' 'target\student-service-center.jar' @args

Read-Host 'Enter de dong'
