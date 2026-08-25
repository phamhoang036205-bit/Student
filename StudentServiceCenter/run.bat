@echo off
REM ============================================================
REM  Khoi chay chuong trinh Quan ly trung tam dich vu sinh vien
REM
REM  File nay chi lam MOT viec: mo mot cua so PowerShell roi chay
REM  run.ps1 trong do.
REM
REM  Ly do: cua so cmd.exe tren may nay bi ep dung font raster
REM  "Terminal", ma font do KHONG co dai Vietnamese Extended
REM  (U+1EA0-U+1EF9) nen chu ra dang "Qu?n ly", "Thi?t b?". Da thu
REM  ghi FaceName=Consolas vao HKCU\Console (ca profile mac dinh,
REM  profile cmd.exe va profile theo title) nhung conhost khong doc.
REM  SetCurrentConsoleFontEx cung khong doi duoc font render thuc.
REM  Cua so PowerShell thi dung Consolas san -> tieng Viet hien dung.
REM
REM  Truyen tham so: run.bat mongodb://host:27017 ten_db
REM ============================================================

cd /d "%~dp0"

start "Quan ly trung tam dich vu sinh vien dai hoc" powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0run.ps1" %*
