<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<!DOCTYPE html>
<html>
<head>
    <title>${profile.nickname} 的个人资料 - 陪玩订单系统</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>
<%@ include file="/common/nav.jsp" %>
<%@ include file="/common/cover.jspf" %>
<div class="container">

    <c:if test="${not empty sessionScope.msg}">
        <div class="msg">${sessionScope.msg}</div>
        <c:remove var="msg" scope="session"/>
    </c:if>

    <%-- ===== 顶部封面 + 资料头 ===== --%>
    <div class="profile-hero" style="background-image:url('${cover}');">
        <div class="profile-cover-mask"></div>
        <div class="profile-head">
            <div class="profile-avatar">
                ${fn:substring(empty profile.nickname ? '玩' : profile.nickname, 0, 1)}
                <span class="online-dot"></span>
            </div>
            <div class="profile-ident">
                <div class="profile-name-row">
                    <h1>${profile.nickname}</h1>
                    <span class="vip">V${profile.id % 3 + 3}</span>
                    <span class="badge badge-ok">✓ 实名认证</span>
                    <span class="badge badge-info">在线接单</span>
                    <c:if test="${profile.status == 0}"><span class="badge badge-warn">资料待审核</span></c:if>
                    <c:if test="${profile.status == 2}"><span class="badge badge-gray">资料已驳回</span></c:if>
                </div>
                <div class="profile-sub">
                    <span>🎮 ${profile.gameName}</span>
                    <span>📍 ${profile.area}</span>
                    <span>ID ${profile.id}</span>
                </div>
                <div class="profile-tags">
                    <span class="tag">技术过硬</span>
                    <span class="tag">声音好听</span>
                    <span class="tag">耐心教学</span>
                    <span class="tag">秒接单</span>
                </div>
            </div>
            <div class="profile-voice">
                <div class="wave"><i></i><i></i><i></i><i></i><i></i></div>
                <span>语音介绍 · 点击试听</span>
            </div>
        </div>
    </div>

    <%-- ===== 数据统计条 ===== --%>
    <div class="stats">
        <div class="stat"><b>⭐ <fmt:formatNumber value="${empty profile.avgScore ? 5 : profile.avgScore}" pattern="0.0"/></b><span>综合评分</span></div>
        <div class="stat"><b>${orderCount}</b><span>累计接单</span></div>
        <div class="stat"><b>${goodRate}%</b><span>好评率</span></div>
        <div class="stat"><b>¥<fmt:formatNumber value="${profile.price}" pattern="0.00"/></b><span>每小时单价</span></div>
    </div>

    <%-- ===== 主体两栏 ===== --%>
    <div class="profile-layout">

        <%-- 左栏：关于我 + 玩家评价 --%>
        <div>
            <div class="panel about-panel" style="background-image:url('${cover}');">
                <div class="section-head"><h2>关于我</h2></div>
                <p class="profile-intro">${empty profile.intro
                    ? '你好呀～专注上分与教学，心态稳定不摆烂，擅长带老板轻松赢下每一局。无论是排位冲分还是休闲娱乐，都能陪你玩得开心，欢迎下单！'
                    : profile.intro}</p>
                <div class="profile-info-grid">
                    <div><span>擅长游戏</span><b>${profile.gameName}</b></div>
                    <div><span>大区 / 段位</span><b>${profile.area}</b></div>
                    <div><span>服务方式</span><b>语音开黑 · 在线教学</b></div>
                    <div><span>接单状态</span><b style="color:#55efc4;">在线 · 可预约</b></div>
                </div>
            </div>

            <div class="panel">
                <div class="section-head">
                    <h2>玩家评价 <small>${fn:length(reviews)} 条</small></h2>
                </div>
                <c:forEach var="r" items="${reviews}">
                    <div class="review-item">
                        <div class="review-head">
                            <div class="avatar" style="width:36px;height:36px;border-radius:50%;background:linear-gradient(135deg,#7c5cff,#22d3ee);display:flex;align-items:center;justify-content:center;color:#fff;font-weight:bold;">
                                ${fn:substring(r.userNickname, 0, 1)}
                            </div>
                            <div>
                                <div class="name">${r.userNickname}</div>
                                <div class="stars">
                                    <c:forEach begin="1" end="5" var="i">
                                        <span class="${i <= r.score ? 'on' : ''}">★</span>
                                    </c:forEach>
                                </div>
                            </div>
                            <span class="time"><fmt:formatDate value="${r.createTime}" pattern="yyyy-MM-dd HH:mm"/></span>
                        </div>
                        <p class="review-content">${r.content}</p>
                    </div>
                </c:forEach>
                <c:if test="${empty reviews}">
                    <div class="review-empty">
                        <div style="font-size:32px; margin-bottom:8px;">💬</div>
                        <p>还没有玩家评价，完成第一单后就会展示在这里～</p>
                    </div>
                </c:if>
            </div>
        </div>

        <%-- 右栏：下单卡 / 编辑资料 --%>
        <div>
            <div class="panel profile-side-card">
                <div class="price-box">
                    <div class="price-num">¥<fmt:formatNumber value="${profile.price}" pattern="0.00"/><small> /小时</small></div>
                    <div style="color:#9aa7c4; font-size:13px;">平台抽成 20% · 支持 1~12 小时预约</div>
                </div>
                <c:choose>
                    <c:when test="${isOwner}">
                        <button class="btn btn-lg" style="width:100%;" onclick="toggleEdit()">✎ 编辑个人资料</button>
                        <a class="btn btn-ghost btn-sm" style="width:100%; margin-top:10px; display:block; text-align:center;"
                           href="${pageContext.request.contextPath}/playmate/dashboard">返回接单工作台</a>
                    </c:when>
                    <c:when test="${loginUser.role == 0}">
                        <a class="btn btn-lg" style="width:100%; display:block; text-align:center;"
                           href="${pageContext.request.contextPath}/order/create?playmateId=${profile.id}">立即预约下单</a>
                    </c:when>
                    <c:when test="${empty loginUser}">
                        <a class="btn btn-lg btn-ghost" style="width:100%; display:block; text-align:center;"
                           href="${pageContext.request.contextPath}/login.jsp">登录后下单</a>
                    </c:when>
                    <c:otherwise>
                        <span class="badge badge-gray">仅玩家账号可下单</span>
                    </c:otherwise>
                </c:choose>
                <div class="profile-service-note">
                    <div>🛡️ 平台担保交易，服务完成后结算</div>
                    <div>⚡ 下单后陪玩师即时接单，沟通开黑</div>
                </div>
            </div>

            <%-- 本人编辑资料表单（点击按钮展开/收起） --%>
            <c:if test="${isOwner}">
                <div class="panel" id="editPanel" style="display:none;">
                    <div class="section-head"><h2>编辑个人资料</h2></div>
                    <form action="${pageContext.request.contextPath}/playmate/profile" method="post">
                        <div class="form-item">
                            <label>擅长游戏</label>
                            <input type="text" name="gameName" value="${profile.gameName}" required placeholder="如：王者荣耀">
                        </div>
                        <div class="form-item">
                            <label>大区/段位</label>
                            <input type="text" name="area" value="${profile.area}" required placeholder="如：微信区·王者50星">
                        </div>
                        <div class="form-item">
                            <label>价格(元/小时)</label>
                            <input type="number" name="price" step="0.01" min="0.01" max="9999"
                                   value="${profile.price}" required>
                        </div>
                        <div class="form-item">
                            <label>个人简介</label>
                            <textarea name="intro" rows="4" placeholder="介绍一下你的风格、擅长位置和教学特色吧～">${profile.intro}</textarea>
                        </div>
                        <div class="form-item">
                            <label></label>
                            <button type="submit" class="btn">保存修改</button>
                            <button type="button" class="btn btn-ghost btn-sm" onclick="toggleEdit()">取消</button>
                        </div>
                    </form>
                </div>
            </c:if>
        </div>
    </div>
</div>
<div class="footer">陪玩师个人主页 · 陪玩订单系统</div>
<script>
    function toggleEdit() {
        var p = document.getElementById('editPanel');
        if (p) {
            p.style.display = (p.style.display === 'none') ? 'block' : 'none';
            if (p.style.display === 'block') p.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
        }
    }
</script>
</body>
</html>
