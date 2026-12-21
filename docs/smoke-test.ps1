param([string]$BaseUrl = 'http://localhost:8081/StayMate')
$ErrorActionPreference = 'Stop'
$BaseUrl = $BaseUrl.TrimEnd('/')
foreach ($path in @('/', '/properties', '/login', '/register', '/assets/css/dashboard.css', '/assets/js/dashboard.js', '/assets/js/stays.js')) {
    $result = Invoke-WebRequest -UseBasicParsing -Uri "$BaseUrl$path"
    if ($result.StatusCode -ne 200) { throw "Unexpected HTTP response for $path" }
    if ($path -in @('/', '/properties', '/login', '/register') -and !$result.Content.Contains('StayMate')) {
        throw "Missing StayMate page at $path"
    }
    Write-Output "PASS $path"
}
try {
    Invoke-WebRequest -UseBasicParsing -Uri "$BaseUrl/WEB-INF/views/stays/reports.jsp" | Out-Null
    throw 'Protected JSP was publicly accessible'
} catch {
    if (!$_.Exception.Response -or [int]$_.Exception.Response.StatusCode -notin @(403,404)) { throw }
    Write-Output 'PASS direct JSP access blocked'
}
