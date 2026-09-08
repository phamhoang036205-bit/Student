# ============================================================
#  MAY CLIENT - Quan ly trung tam dich vu sinh vien
#
#  Chay tren MAY B, C... - KHONG can cai MongoDB.
#  Client chi gui lenh sang may chu qua mang roi in ket qua.
#
#  Cach dung:
#      .\run-client.ps1                     -> chuong trinh hoi dia chi may chu
#      .\run-client.ps1 192.168.1.10        -> noi toi may chu, cong 5555
#      .\run-client.ps1 192.168.1.10 5556   -> chi dinh ca cong
#
#  Lay dia chi IP: xem tren man hinh MAY CHU luc khoi dong,
#  hoac go "ipconfig" tren may chu va lay dong IPv4 Address.
#
#  Yeu cau: JDK 17 tro len. Hai may phai cung mang LAN / Wi-Fi.
# ============================================================

$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot

# UTF-8 cho tieng Viet hien dung tren console
chcp 65001 > $null
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
[Console]::InputEncoding  = [System.Text.Encoding]::UTF8
$Host.UI.RawUI.WindowTitle = 'MAY CLIENT - Quan ly trung tam dich vu sinh vien'

# Client van can lib\ vi cung bien dich chung bo nguon voi server.
# Luu y: client KHONG mo ket noi MongoDB, chi noi chuyen voi may chu.
if (-not (Test-Path 'lib\mongodb-driver-sync-5.2.1.jar')) {
    Write-Host '[X] Khong tim thay driver MongoDB trong thu muc lib\'
    Write-Host '    Copy nguyen ca thu muc StudentServiceCenter sang may client.'
    Read-Host 'Enter de dong'
    exit 1
}

# Bien dich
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

# Kiem tra truoc xem may chu co song khong, de bao loi ro rang thay vi
# de chuong trinh Java doi het 5 giay roi moi bao.
if ($args.Count -gt 0) {
    $host0 = $args[0]
    $cong0 = if ($args.Count -gt 1) { [int]$args[1] } else { 5555 }
    $thu = Test-NetConnection -ComputerName $host0 -Port $cong0 -WarningAction SilentlyContinue
    if (-not $thu.TcpTestSucceeded) {
        Write-Host ''
        Write-Host "[!] Chua thay may chu o ${host0}:${cong0}."
        Write-Host '    Kiem tra: may chu da chay chua, IP co dung khong,'
        Write-Host '    hai may co cung mang khong, tuong lua co chan khong.'
        Write-Host '    Van thu ket noi tiep...'
        Write-Host ''
    }
}

& java '-Dstdout.encoding=UTF-8' '-Dstderr.encoding=UTF-8' '-Dstdin.encoding=UTF-8' `
       '-cp' 'out;lib\*' 'qltt.MainClient' @args

Read-Host 'Enter de dong'
