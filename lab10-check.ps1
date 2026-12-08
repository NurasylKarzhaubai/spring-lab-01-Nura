# Lab 10 - access matrix (task 3.4) and CSRF test (task 4.2)
# Run from the project folder while the application is running:
#   powershell -ExecutionPolicy Bypass -File .\lab10-check.ps1
$base = "http://localhost:8080"
$tmp  = $env:TEMP

function Get-Token([string]$html) {
    if ($html -match 'name="_csrf"[^>]*value="([^"]+)"') { return $Matches[1] }
    if ($html -match 'value="([^"]+)"[^>]*name="_csrf"') { return $Matches[1] }
    return $null
}

function Login([string]$name, [string]$password) {
    $jar = Join-Path $tmp "lab10-$name.txt"
    if (Test-Path $jar) { Remove-Item $jar }
    $page  = curl.exe -s -c $jar -b $jar "$base/login"
    $token = Get-Token ($page -join "`n")
    $code  = curl.exe -s -o NUL -w "%{http_code} -> %{redirect_url}" -c $jar -b $jar -X POST "$base/login" `
             --data-urlencode "username=$name" --data-urlencode "password=$password" --data-urlencode "_csrf=$token"
    Write-Host ("LOGIN {0,-6}: {1}" -f $name, $code)
    return $jar
}

function Show([string]$what, [string]$jar, [string]$method, [string]$path, [string]$data) {
    $ca = @("-s", "-o", "NUL", "-w", "%{http_code} %{redirect_url}", "-X", $method)
    if ($jar)  { $ca += @("-b", $jar, "-c", $jar) }
    if ($data) { $ca += @("-d", $data) }
    $r = & curl.exe @ca "$base$path"
    Write-Host ("{0,-10} {1,-5} {2,-9} -> {3}" -f $what, $method, $path, $r)
}

Write-Host "================ TASK 3.4 - ACCESS MATRIX ================"
$userJar  = Login "user"  "user123"
$adminJar = Login "admin" "admin123"
$userTok  = Get-Token ((curl.exe -s -b $userJar  "$base/books") -join "`n")
$adminTok = Get-Token ((curl.exe -s -b $adminJar "$base/books") -join "`n")
$book = "title=Matrix+Test&author=Lab+Ten&year=2026"

foreach ($p in "/", "/books", "/admin", "/nowhere") {
    Show "anonymous" $null     "GET" $p $null
    Show "user"      $userJar  "GET" $p $null
    Show "admin"     $adminJar "GET" $p $null
}
Show "anonymous" $null     "POST" "/books" $book
Show "user"      $userJar  "POST" "/books" "$book&_csrf=$userTok"
Show "admin"     $adminJar "POST" "/books" "$book&_csrf=$adminTok"

Write-Host ""
Write-Host "================ TASK 4.2 - CSRF ================"
Write-Host ("admin _csrf token (first 8 chars): {0}" -f $adminTok.Substring(0, 8))
Show "1-login"    $adminJar "GET"  "/books" $null
Show "2-noToken"  $adminJar "POST" "/books" "title=Forged&author=Hacker&year=2020"
Show "3-token"    $adminJar "POST" "/books" "title=Genuine&author=Admin&year=2020&_csrf=$adminTok"
Write-Host ""
Write-Host "Expected: 2-noToken -> 403 (CSRF), 3-token -> 302 redirect to /books"
