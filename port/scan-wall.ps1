# DEPRECATED: use port/scan-wall.sh (Git Bash). Kept only as a record of the PowerShell approach.
﻿# Scans the whole source tree with a standalone javac and aggregates the error wall.
#
# Why not `gradlew compileJava`: Gradle dies (daemon OOM) when it has to relay
# thousands of diagnostics, and PowerShell's error-record formatting wraps lines,
# which corrupts any regex analysis. So the classpath comes from a Gradle task,
# and javac is invoked directly with its own argfile and raw stream redirection.
#
# Usage: pwsh -NoProfile -File port/scan-wall.ps1  [-Proj <path>]

param(
	[string]$Proj = 'D:\codename_EndDavid\hello java\GensokyoLegacy_Futo'
)

Set-Location $Proj

Write-Output '[1/4] dumping compile classpath'
cmd /c "gradlew.bat dumpCompileClasspath --console=plain > dump.log 2>&1"
if ($LASTEXITCODE -ne 0) {
	Write-Output 'dumpCompileClasspath failed; see dump.log'
	exit 1
}

Write-Output '[2/4] building javac argfile'
$cp = (Get-Content build\compile-cp.txt -Raw).Trim() -replace '\\', '/'
$sources = Get-Content build\java-sources.txt
$head = @(
	'-J-Duser.language=en', '-J-Duser.country=US', '-J-Dfile.encoding=UTF-8',
	'-Xmaxerrs', '100000', '-nowarn', '-proc:none', '--release', '17',
	'-encoding', 'UTF-8', '-d', 'build/javac-out', '-cp', ('"' + $cp + '"')
)
$body = $sources | ForEach-Object { '"' + ($_ -replace '\\', '/') + '"' }
[IO.File]::WriteAllText("$PWD\build\javac-args.txt", (($head + $body) -join "`n"),
	(New-Object System.Text.UTF8Encoding($false)))

Write-Output ('[3/4] javac on ' + $sources.Count + ' files')
$p = Start-Process -FilePath 'C:\Program Files\Java\jdk-17\bin\javac.exe' `
	-ArgumentList '@build/javac-args.txt' -NoNewWindow -Wait -PassThru `
	-RedirectStandardOutput 'wall.log' -RedirectStandardError 'wall.err'

$err = Get-Content 'wall.err'
Write-Output ('[4/4] javac exit=' + $p.ExitCode + ' lines=' + $err.Count)

$pkg = @{}
$sym = @{}
$dir = @{}
foreach ($line in $err) {
	$m = [regex]::Match($line, '程序包\s*([\w.]+)\s*不存在')
	if ($m.Success) { $k = $m.Groups[1].Value; $pkg[$k] = 1 + [int]$pkg[$k]; continue }
	$m = [regex]::Match($line, 'symbol:\s+(class|interface|method|variable)\s+([\w.]+)')
	if ($m.Success) { $k = $m.Groups[1].Value + ' ' + $m.Groups[2].Value; $sym[$k] = 1 + [int]$sym[$k]; continue }
	$m = [regex]::Match($line, '符号:\s*(类|方法|变量|接口)\s+([\w.]+)')
	if ($m.Success) { $k = $m.Groups[1].Value + ' ' + $m.Groups[2].Value; $sym[$k] = 1 + [int]$sym[$k]; continue }
	$m = [regex]::Match($line, 'src/main/java/dev/xkmc/gensokyolegacy/([\w/]+)/[\w]+\.java:\d+:')
	if ($m.Success) { $k = $m.Groups[1].Value; $dir[$k] = 1 + [int]$dir[$k] }
}

Write-Output ''
Write-Output ('missing packages: ' + $pkg.Keys.Count + '   missing symbols: ' + $sym.Keys.Count)
Write-Output '=== missing packages by error count'
$pkg.GetEnumerator() | Sort-Object Value -Descending | Select-Object -First 40 |
	ForEach-Object { '{0,5}  {1}' -f $_.Value, $_.Key }
Write-Output ''
Write-Output '=== missing symbols by error count'
$sym.GetEnumerator() | Sort-Object Value -Descending | Select-Object -First 30 |
	ForEach-Object { '{0,5}  {1}' -f $_.Value, $_.Key }
Write-Output ''
Write-Output '=== errors by source directory'
$dir.GetEnumerator() | Sort-Object Value -Descending | Select-Object -First 25 |
	ForEach-Object { '{0,5}  {1}' -f $_.Value, $_.Key }
