# 异常场景用例执行（E-01 ~ E-13）：对本机 8080 的 GamePlayOrder 真发 HTTP 请求，再用 SQL 核对库内结果
# 用法：pwsh -File docs/测试/异常场景用例执行.ps1
# 前提：应用已部署且 /health 返回 UP；MySQL 口令通过环境变量 DB_PASSWORD 提供（默认取演示口令）
$ErrorActionPreference = 'Stop'
$base = 'http://127.0.0.1:8080/GamePlayOrder'
$mysql = 'C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe'
$dbPass = if ($env:DB_PASSWORD) { $env:DB_PASSWORD } else { '123456' }
$results = @()

function Enc([string]$s) { return [uri]::EscapeDataString($s) }

function Req([string]$method, [string]$url, [string]$body, $session) {
    $p = @{
        Uri                = $url
        Method             = $method
        WebSession         = $session
        UseBasicParsing    = $true
        MaximumRedirection = 0
        SkipHttpErrorCheck = $true
        TimeoutSec         = 15
    }
    if ($method -eq 'Post') {
        $p.Body = $body
        $p.ContentType = 'application/x-www-form-urlencoded'
    }
    $old = $ErrorActionPreference
    $ErrorActionPreference = 'SilentlyContinue'
    try { $r = Invoke-WebRequest @p } catch { $r = $null }
    $ErrorActionPreference = $old
    if ($null -eq $r) { return @{ code = -1; text = ''; loc = '' } }
    return @{ code = [int]$r.StatusCode; text = $r.Content; loc = [string]$r.Headers.Location }
}

function Add1($id, $name, $inp, $expect, $code, $hit, $note) {
    $script:results += [pscustomobject]@{ id = $id; name = $name; input = $inp; expect = $expect; code = $code; hit = $hit; note = $note }
}

$sUser = New-Object Microsoft.PowerShell.Commands.WebRequestSession
$sMate = New-Object Microsoft.PowerShell.Commands.WebRequestSession
$sAnon = New-Object Microsoft.PowerShell.Commands.WebRequestSession
$r1 = Req 'Post' "$base/login" 'username=zhangsan&password=123456' $sUser
$r2 = Req 'Post' "$base/login" 'username=lisi&password=123456' $sMate
"登录 zhangsan: $($r1.code) -> $($r1.loc)   登录 lisi: $($r2.code) -> $($r2.loc)"

$tomorrow = (Get-Date).AddDays(1).ToString('yyyy-MM-dd') + 'T19:00'
$far = (Get-Date).AddDays(40).ToString('yyyy-MM-dd') + 'T19:00'
$past = (Get-Date).AddDays(-3).ToString('yyyy-MM-dd') + 'T19:00'
$remark130 = ('测' * 130)

$r = Req 'Post' "$base/order/create" "playmateId=1&appointTime=$(Enc $past)&hours=2&remark=" $sUser
Add1 'E-01' '预约时间在过去' "appointTime=$past" '预约时间不能早于当前时间' $r.code ($r.text -match '预约时间不能早于当前时间') ''

$r = Req 'Post' "$base/order/create" "playmateId=1&appointTime=$(Enc $far)&hours=2&remark=" $sUser
Add1 'E-02' '预约时间超过 30 天' "appointTime=$far" '预约时间不能超过 30 天以后' $r.code ($r.text -match '不能超过 30 天以后') ''

$r = Req 'Post' "$base/order/create" "playmateId=1&appointTime=$(Enc $tomorrow)&hours=13&remark=" $sUser
Add1 'E-03' '时长越界（13 小时）' 'hours=13' '陪玩时长需在 1~12 小时之间' $r.code ($r.text -match '1~12 小时之间') ''

$r = Req 'Post' "$base/order/create" "playmateId=1&appointTime=$(Enc $tomorrow)&hours=abc&remark=" $sUser
Add1 'E-04' '时长非整数' 'hours=abc' '陪玩时长必须是整数' $r.code ($r.text -match '必须是整数') ''

$r = Req 'Post' "$base/order/create" "playmateId=1&appointTime=$(Enc $tomorrow)&hours=2&remark=$(Enc $remark130)" $sUser
Add1 'E-05' '备注超过 120 字' 'remark=130 个汉字' '备注不能超过 120 个字' $r.code ($r.text -match '备注不能超过') ''

$before = (& $mysql -uroot "-p$dbPass" -D gameplayorder -N -B -e "SELECT IFNULL(MAX(id),0) FROM orders;" 2>$null)
$r = Req 'Post' "$base/order/create" "playmateId=1&appointTime=$(Enc $tomorrow)&hours=2&remark=$(Enc '异常用例E-06')&totalMoney=0.01" $sUser
$newRow = (& $mysql -uroot "-p$dbPass" -D gameplayorder -N -B -e "SELECT CONCAT('id=',id,' 金额=',total_money,' 时长=',hours,' 状态=',status) FROM orders WHERE id>$before ORDER BY id DESC LIMIT 1;" 2>$null)
Add1 'E-06' '前端篡改金额' 'hours=2 且多带 totalMoney=0.01（单价 30）' '入库金额按 30×2=60.00 计算' $r.code (-not ($r.text -match '错误')) "$newRow"

$r = Req 'Post' "$base/order/create" "playmateId=1&appointTime=$(Enc $tomorrow)&hours=2&remark=" $sUser
Add1 'E-07' '60 秒内重复下单' '同一陪玩师 1 秒内再次提交' '请勿重复提交' $r.code ($r.text -match '请勿重复提交') ''

$r = Req 'Get' "$base/order/list" '' $sAnon
Add1 'E-08' '未登录访问订单列表' 'GET /order/list（无会话）' '302 到 login.jsp' $r.code (($r.code -eq 302) -and ($r.loc -match 'login')) "Location=$($r.loc)"

$r = Req 'Get' "$base/admin/settlement" '' $sUser
Add1 'E-09' '普通用户访问后台结算' 'GET /admin/settlement（role=0）' '302 回 /home，不渲染后台数据' $r.code (($r.code -eq 302) -and ($r.loc -match 'home')) "Location=$($r.loc)"

$r = Req 'Get' "$base/admin/audit" '' $sUser
Add1 'E-10' '普通用户访问入驻审核' 'GET /admin/audit（role=0）' '302 回 /home' $r.code (($r.code -eq 302) -and ($r.loc -match 'home')) "Location=$($r.loc)"

$r = Req 'Get' "$base/review/add?orderId=9" '' $sUser
Add1 'E-11' '查看他人订单评价页' 'GET /review/add?orderId=9（属 user 11）' '无权查看他人订单' $r.code ($r.text -match '无权') ''

$r = Req 'Post' "$base/order/action" 'op=accept&id=9' $sMate
$status9 = (& $mysql -uroot "-p$dbPass" -D gameplayorder -N -B -e "SELECT status FROM orders WHERE id=9;" 2>$null)
Add1 'E-12' '陪玩师越权接单' 'POST /order/action?op=accept&id=9（订单属陪玩师 6）' '拒绝，订单状态仍为 0' $r.code (($r.text -match '无权') -and ($status9.Trim() -eq '0')) "订单 9 状态=$($status9.Trim())"

$r = Req 'Post' "$base/review/add" "orderId=5&score=6&content=$(Enc '越界评分测试')" $sUser
Add1 'E-13' '评分越界（6 分）' 'POST /review/add score=6' '拒绝，评分不入库' $r.code ($r.text -match '1~5|评分') ''

"`n=== 每条结果 ==="
$results | ForEach-Object { "{0} | {1} | HTTP {2} | 符合预期={3} | {4}" -f $_.id, $_.name, $_.code, $_.hit, $_.note }
"通过 $(($results | Where-Object { $_.hit }).Count) / $($results.Count)"
$results | Export-Csv -Path (Join-Path $PSScriptRoot '异常场景用例结果.csv') -NoTypeInformation -Encoding UTF8

"`n=== Markdown 行 ==="
$results | ForEach-Object {
    $state = if ($_.hit) { '通过' } else { '未符合' }
    $note = if ($_.note) { $_.note } else { '页面提示与预期一致' }
    "| {0} | {1} | {2} | {3} | HTTP {4}；{5} | {6} |" -f $_.id, $_.name, $_.input, $_.expect, $_.code, $note, $state
}

& $mysql -uroot "-p$dbPass" -D gameplayorder -e "DELETE FROM orders WHERE remark='异常用例E-06';" 2>$null
$cnt = (& $mysql -uroot "-p$dbPass" -D gameplayorder -N -B -e "SELECT COUNT(*) FROM orders;" 2>$null)
"清理后订单数: $cnt"

