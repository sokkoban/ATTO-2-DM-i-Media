@echo off & chcp 65001 >nul & set "SELF=%~f0" & powershell -NoProfile -ExecutionPolicy Bypass -Command "iex (([IO.File]::ReadAllText($env:SELF,[Text.Encoding]::UTF8) -split '(?m)^#PS#',2)[1])" & pause & exit /b
#PS#
# Изтегля от Google adb и Desktop Head Unit и ги пуска. Нищо не се инсталира в Windows.
# Премахване: изтрийте папката %LOCALAPPDATA%\ATTO2-Proba
$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
[Console]::OutputEncoding = [Text.Encoding]::UTF8
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
$dir = Join-Path $env:LOCALAPPDATA 'ATTO2-Proba'
$url = 'https://dl.google.com/android/repository/'

function Get-Package($zip, $to, $sha1) {
	$file = Join-Path $dir $zip
	Invoke-WebRequest ($url + $zip) -OutFile $file -UseBasicParsing
	if ($sha1 -and (Get-FileHash $file -Algorithm SHA1).Hash -ne $sha1) { throw "Файлът $zip е повреден. Пуснете отново." }
	Expand-Archive -LiteralPath $file -DestinationPath $to -Force
	Remove-Item -LiteralPath $file
}

try {
	New-Item -ItemType Directory -Force $dir | Out-Null
	$adb = Join-Path $dir 'platform-tools\adb.exe'
	$dhu = Join-Path $dir 'dhu\desktop-head-unit.exe'
	if (-not (Test-Path -LiteralPath $adb) -or -not (Test-Path -LiteralPath $dhu)) {
		Write-Host 'Изтегляне от Google, около 15 MB...'
		Get-Package 'platform-tools-latest-windows.zip' $dir
		Get-Package 'desktop-head-unit-windows-x64_r02.0.zip' (Join-Path $dir 'dhu') '680418d5aca256cce151eb7f9527294e95b6bb8a'
	}
	$ErrorActionPreference = 'Continue'
	& $adb start-server
	$shown = ''
	while ($true) {
		$lines = @(& $adb devices | Select-Object -Skip 1 | Where-Object { $_ -match '\t' })
		$ready = @($lines | Where-Object { $_ -match '\tdevice$' })
		if ($ready.Count -eq 1) { break }
		if ($ready.Count -gt 1) { $state = 'Свързани са няколко телефона. Оставете само един.' }
		elseif ($lines -match 'unauthorized') { $state = 'Отключете телефона и разрешете отстраняването на грешки през USB.' }
		else { $state = 'Чакам телефона: свържете го с кабела и включете „Отстраняване на грешки през USB“.' }
		if ($state -ne $shown) { Write-Host $state; $shown = $state }
		Start-Sleep 2
	}
	$serial = ($ready[0] -split '\t')[0]
	Write-Host 'Телефонът е свързан.'
	& $adb -s $serial forward tcp:5277 tcp:5277 | Out-Null
	if ($LASTEXITCODE -ne 0) { throw 'Връзката с телефона не стана. Извадете кабела, свържете го отново и пуснете файла пак.' }
	Write-Host ''
	Write-Host 'На телефона: настройки на Android Auto, меню с трите точки, „Start head unit server“.'
	Read-Host 'После натиснете Enter тук' | Out-Null
	Write-Host 'Отваря се екранът на колата. Дръжте телефона отключен.'
	Write-Host 'В неговия прозорец: Shift+U = колата се движи, U = колата е спряла.'
	Set-Location -LiteralPath (Split-Path $dhu)
	& $dhu '--config=config\default_720p.ini'
	Write-Host ''
	Write-Host 'Екранът е затворен. При черен екран или грешка спрете и пуснете „head unit server“ на телефона и отворете файла отново.'
} catch {
	Write-Host "Грешка: $($_.Exception.Message)" -ForegroundColor Red
}
