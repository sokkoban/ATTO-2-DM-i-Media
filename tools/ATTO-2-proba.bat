@echo off & chcp 65001 >nul & set "SELF=%~f0" & powershell -NoProfile -ExecutionPolicy Bypass -Command "iex (([IO.File]::ReadAllText($env:SELF,[Text.Encoding]::UTF8) -split '(?m)^#PS#',2)[1])" & pause & exit /b
#PS#
# Изтегля от Google Desktop Head Unit. AA Proxy Wireless на телефона се свързва към този лаптоп, както към колата.
# Нищо не се инсталира. Докато прозорецът е отворен, защитната стена пуска само телефона, само на порт 5000.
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
		if ($route) { 
			$own = Get-NetIPAddress -InterfaceIndex $a.ifIndex -AddressFamily IPv4 | Select-Object -First 1
			return [pscustomobject]@{ Ip = $route.NextHop; Name = $net.Name; Own = $own.IPAddress }
		}
	}
}

Add-Type -TypeDefinition @'
using System.Net.Sockets;
using System.Threading;
public static class AttoRelay {
	public static void Start(TcpClient phone, TcpListener local) {
		Run(delegate {
			TcpClient dhu;
			try { dhu = local.AcceptTcpClient(); } catch { phone.Close(); return; }
			phone.NoDelay = dhu.NoDelay = true;
			Run(delegate { Pipe(phone, dhu); });
			Pipe(dhu, phone);
		});
	}
	static void Run(ThreadStart f) { Thread t = new Thread(f); t.IsBackground = true; t.Start(); }
	static void Pipe(TcpClient a, TcpClient b) {
		try { a.GetStream().CopyTo(b.GetStream()); } catch { }
		a.Close(); b.Close();
	}
}
'@

$car = $null
$local = $null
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
	Write-Host 'На телефона включете хотспота и свържете лаптопа с него.'
	while ($true) {
		Read-Host 'Готово ли е? Натиснете Enter' | Out-Null
		$phone = Get-Phone
		if (-not $phone) { Write-Host 'Лаптопът не е свързан с Wi-Fi.' -ForegroundColor Yellow; continue }
		$answer = Read-Host "Лаптопът е в мрежата '$($phone.Name)'. Това телефонът ли е? Enter = да, n = не"
		if (-not $answer) { break }
	}

	$car = New-Object Net.Sockets.TcpListener ([Net.IPAddress]$phone.Own), 5000
	$car.Start()
	$rule = @"
Remove-NetFirewallRule -Name ATTO2-Proba -ErrorAction SilentlyContinue
New-NetFirewallRule -Name ATTO2-Proba -DisplayName 'ATTO 2 Proba' -Direction Inbound -Action Allow -Protocol TCP -LocalPort 5000 -RemoteAddress $($phone.Ip) | Out-Null
Wait-Process -Id $PID -ErrorAction SilentlyContinue
Remove-NetFirewallRule -Name ATTO2-Proba
"@
	Write-Host 'Windows ще попита за разрешение. Натиснете „Да“, за да може телефонът да се свърже.'
	$code = [Convert]::ToBase64String([Text.Encoding]::Unicode.GetBytes($rule))
	try { Start-Process powershell -Verb RunAs -WindowStyle Hidden -ArgumentList "-NoProfile -EncodedCommand $code" }
	catch { Write-Host 'Без разрешение телефонът може да не успее да се свърже.' -ForegroundColor Yellow }

	Write-Host ''
	Write-Host 'На телефона:'
	Write-Host '1. Android Auto, меню с трите точки: пуснете сървъра. Ако пише „Спиране на сървъра“, вече работи.'
	Write-Host '2. AA Proxy Wireless, най-долу „Diagnostics“, поле „Test head unit“. Изтрийте всичко и напишете:'
	Write-Host ''
	Write-Host "        $($phone.Own):5000" -ForegroundColor Green
	Write-Host ''
	Write-Host '3. Натиснете „Start test session“.'
	Write-Host ''
	Write-Host 'Чакам телефона...'
	while ($true) {
		while (-not $car.Pending()) { Start-Sleep -Milliseconds 200 }
		$client = $car.AcceptTcpClient()
		if ($client.Client.RemoteEndPoint.Address.ToString() -ne $phone.Ip) { $client.Close(); continue }
		Write-Host 'Телефонът се свърза. Отваря се екранът на колата. Дръжте телефона отключен.' -ForegroundColor Green
		Write-Host 'В прозореца на колата: Shift+U = колата се движи, U = колата е спряла.'
		$local = New-Object Net.Sockets.TcpListener ([Net.IPAddress]::Loopback), 0
		$local.Start()
		[AttoRelay]::Start($client, $local)
		Push-Location -LiteralPath (Split-Path $exe)
		$ErrorActionPreference = 'Continue'
		& $exe "--adb=127.0.0.1:$($local.LocalEndpoint.Port)" '--config=config\default_720p.ini'
		$ErrorActionPreference = 'Stop'
		Pop-Location
		$local.Stop()
		$client.Close()
		Write-Host ''
		Write-Host 'Екранът на колата е затворен. За нов опит: пуснете пак сървъра в Android Auto и „Start test session“.'
		Write-Host 'Чакам телефона...'
	}
} catch {
	Write-Host "Грешка: $($_.Exception.Message)" -ForegroundColor Red
} finally {
	if ($local) { $local.Stop() }
	if ($car) { $car.Stop() }
}
