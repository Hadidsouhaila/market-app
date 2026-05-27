@echo off
REM ===================================================
REM  build-installer.bat — بناء مثبّت Windows يدوياً
REM  المتطلبات: JDK 21+ في PATH ، Maven في PATH
REM  شغّل هذا الملف من مجلد المشروع الرئيسي
REM ===================================================

setlocal enabledelayedexpansion

set APP_NAME=MarketApp
set APP_VERSION=1.0.0
set MAIN_CLASS=com.market.app.MainApp
set JAR_NAME=market-1.0.0-fat.jar

echo.
echo ==========================================
echo   بناء وتغليف سوق الجملة للخضر والفواكه
echo ==========================================
echo.

REM ── تحقق من وجود Java ──────────────────────────
where java >nul 2>&1
if %ERRORLEVEL% neq 0 (
    echo [خطأ] Java غير موجودة في PATH
    echo حمّل JDK 21 من: https://adoptium.net/
    pause
    exit /b 1
)

REM ── تحقق من وجود Maven ─────────────────────────
where mvn >nul 2>&1
if %ERRORLEVEL% neq 0 (
    echo [خطأ] Maven غير موجودة في PATH
    echo حمّل Maven من: https://maven.apache.org/download.cgi
    pause
    exit /b 1
)

REM ── 1. بناء الـ Fat JAR ─────────────────────────
echo [1/3] بناء المشروع (قد يأخذ دقيقة)...
call mvn clean package -DskipTests -q
if %ERRORLEVEL% neq 0 (
    echo [خطأ] فشل بناء المشروع. تحقق من الإخراج أعلاه.
    pause
    exit /b 1
)
echo [✓] تم بناء JAR بنجاح: target\%JAR_NAME%

REM ── 2. إنشاء مجلد الإخراج ──────────────────────
if not exist "dist" mkdir dist

REM ── 3. تشغيل jpackage ──────────────────────────
echo [2/3] إنشاء الـ Installer (قد يأخذ دقيقتين)...

set JPACKAGE_CMD=jpackage ^
  --type exe ^
  --name "%APP_NAME%" ^
  --app-version "%APP_VERSION%" ^
  --description "نظام إدارة سوق الجملة للخضر والفواكه" ^
  --vendor "MarketSystem" ^
  --input target ^
  --main-jar "%JAR_NAME%" ^
  --main-class "%MAIN_CLASS%" ^
  --dest dist ^
  --win-dir-chooser ^
  --win-menu ^
  --win-shortcut ^
  --win-menu-group "MarketApp" ^
  --java-options "--add-opens=javafx.graphics/com.sun.javafx.css=ALL-UNNAMED" ^
  --java-options "-Dfile.encoding=UTF-8"

REM أضف الأيقونة إن كانت موجودة
if exist "packaging\icon.ico" (
    set JPACKAGE_CMD=%JPACKAGE_CMD% --icon "packaging\icon.ico"
    echo [✓] تم إضافة الأيقونة المخصصة
)

%JPACKAGE_CMD%

if %ERRORLEVEL% neq 0 (
    echo.
    echo [خطأ] فشل إنشاء الـ Installer
    echo إذا ظهر خطأ WiX: ثبّت WiX Toolset من https://wixtoolset.org/
    pause
    exit /b 1
)

echo [3/3] اكتمل!
echo.
echo ===========================================
echo   ✅ الملف جاهز في: dist\%APP_NAME%-1.0.0.exe
echo ===========================================
echo.
echo الآن يمكنك:
echo  1. رفع الملف على GitHub Releases
echo  2. أو رفعه على Google Drive
echo  3. أو أرسله مباشرة
echo.
pause
