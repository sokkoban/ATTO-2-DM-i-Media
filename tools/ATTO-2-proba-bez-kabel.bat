@echo off & chcp 65001 >nul & set "SELF=%~f0" & powershell -NoProfile -ExecutionPolicy Bypass -Command "iex (([IO.File]::ReadAllText($env:SELF,[Text.Encoding]::UTF8) -split '(?m)^#PS#',2)[1])" & pause & exit /b
#PS#
# Изтегля от Google Desktop Head Unit и го свързва с телефона по Wi-Fi. Нищо не се инсталира в Windows.
# Премахване: изтрийте папката %LOCALAPPDATA%\ATTO2-Proba
$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
[Console]::OutputEncoding = [Text.Encoding]::UTF8
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
$dir = Join-Path $env:LOCALAPPDATA 'ATTO2-Proba'
$exe = Join-Path $dir 'dhu\desktop-head-unit.exe'

# През хотспота телефонът е шлюзът на Wi-Fi мрежата.
function Get-Phone {
	foreach ($a in Get-NetAdapter -Physical | Where-Object { $_.Status -eq 'Up' -and $_.NdisPhysicalMedium -in 1, 9 }) {
		$route = Get-NetRoute -InterfaceIndex $a.ifIndex -DestinationPrefix '0.0.0.0/0' -ErrorAction SilentlyContinue | Select-Object -First 1
		$net = Get-NetConnectionProfile -InterfaceIndex $a.ifIndex -ErrorAction SilentlyContinue | Select-Object -First 1
		if ($route) { return [pscustomobject]@{ Ip = $route.NextHop; Name = $net.Name } }
	}
}

try {
	if (-not (Test-Path -LiteralPath $exe)) {
		Write-Host 'Изтегляне от Google, около 7 MB...'
		New-Item -ItemType Directory -Force $dir | Out-Null
		$zip = Join-Path $dir 'dhu.zip'
		Invoke-WebRequest 'https://dl.google.com/android/repository/desktop-head-unit-windows-x64_r02.0.zip' -OutFile $zip -UseBasicParsing
		if ((Get-FileHash $zip -Algorithm SHA1).Hash -ne '680418d5aca256cce151eb7f9527294e95b6bb8a') { throw 'Изтегленият файл е повреден. Пуснете отново.' }
		Expand-Archive -LiteralPath $zip -DestinationPath (Split-Path $exe) -Force
		Remove-Item -LiteralPath $zip
	}
	Write-Host '1. На телефона включете хотспота (точка за достъп).'
	Write-Host '2. Свържете лаптопа с Wi-Fi мрежата на телефона.'
	Write-Host '3. На телефона: настройки на Android Auto, меню с трите точки, „Start head unit server“.'
	while ($true) {
		Read-Host 'Когато трите са готови, натиснете Enter' | Out-Null
		$phone = Get-Phone
		if (-not $phone) { Write-Host 'Лаптопът не е свързан с Wi-Fi.' -ForegroundColor Yellow; continue }
		$answer = Read-Host "Лаптопът е в мрежата '$($phone.Name)'. Това телефонът ли е? Enter = да, n = не"
		if (-not $answer) { break }
	}
	Write-Host "Свързване с $($phone.Ip)... Дръжте телефона отключен."
	Write-Host 'В прозореца на колата: Shift+U = колата се движи, U = колата е спряла.'
	Set-Location -LiteralPath (Split-Path $exe)
	$ErrorActionPreference = 'Continue'
	& $exe "--adb=$($phone.Ip):5277" '--config=config\default_720p.ini'
	Write-Host ''
	Write-Host 'Край. Ако екранът на колата не се появи или остана черен, спрете и пуснете „head unit server“ на телефона и отворете файла отново.'
} catch {
	Write-Host "Грешка: $($_.Exception.Message)" -ForegroundColor Red
}
