<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<!DOCTYPE html>
<html>
<head>
    <title>接单工作台 - 陪玩订单系统</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>
<%@ include file="/common/nav.jsp" %>
<div class="container">

    <%-- 欢迎横幅 --%>
    <div class="banner" style="height:210px; background-image:url('${pageContext.request.contextPath}/images/esports-team.jpg'); margin-bottom:20px;">
        <div class="banner-text" style="bottom:34px;">
            <span class="hero-tag">PLAYMATE WORKSPACE</span>
            <h1 style="font-size:30px;">你好，${loginUser.nickname} <em>接单工作台</em></h1>
            <p>及时处理预约订单、跟进服务进度，把每一局都打成漂亮仗</p>
        </div>
    </div>

    <c:if test="${not empty msg}">
        <div class="msg">${msg}</div>
    </c:if>

    <%-- 数据卡 --%>
    <div class="stats">
        <div class="stat"><b>${orderCount}</b><span>我的订单</span></div>
        <div class="stat"><b>${waitAccept}</b><span>待接单</span></div>
        <div class="stat"><b>${inService}</b><span>服务中</span></div>
        <div class="stat"><b>${finished}</b><span>已完成</span></div>
        <div class="stat"><b>¥${income}</b><span>累计收入(80%)</span></div>
    </div>

    <%-- 我的资料 + 快捷入口 --%>
    <div style="display:grid; grid-template-columns:1fr 1fr; gap:18px; margin-bottom:20px;">
        <div class="panel" style="margin-bottom:0;">
            <div class="section-head">
                <h2>我的陪玩资料</h2>
                <c:if test="${not empty myProfile}">
                    <a class="more" href="${pageContext.request.contextPath}/playmate/profile">查看 / 编辑资料 →</a>
                </c:if>
            </div>
            <c:choose>
                <c:when test="${not empty myProfile}">
                    <div style="display:flex; gap:16px; align-items:center;">
                        <div style="width:64px;height:64px;border-radius:16px;background:linear-gradient(135deg,#7c5cff,#22d3ee);display:flex;align-items:center;justify-content:center;font-size:26px;font-weight:bold;">
                            ${fn:substring(loginUser.nickname, 0, 1)}
                        </div>
                        <div>
                            <div style="font-size:17px; color:#fff; font-weight:bold;">${loginUser.nickname}</div>
                            <div style="color:#9aa7c4; font-size:13px; margin-top:4px;">
                                ${myProfile.gameName} · ${myProfile.area}
                            </div>
                            <div style="margin-top:6px;">
                                <span class="badge badge-star">⭐ ${myProfile.avgScore}</span>
                                <span class="badge badge-info">¥${myProfile.price}/小时</span>
                                <c:choose>
                                    <c:when test="${myProfile.status == 1}"><span class="badge badge-ok">已上架</span></c:when>
                                    <c:when test="${myProfile.status == 0}"><span class="badge badge-warn">待审核</span></c:when>
                                    <c:otherwise><span class="badge badge-gray">已驳回</span></c:otherwise>
                                </c:choose>
                            </div>
                        </div>
                    </div>
                    <p style="color:#8f9ab5; font-size:13px; margin-top:14px; line-height:1.7;">${myProfile.intro}</p>
                </c:when>
                <c:otherwise>
                    <p style="color:#aeb9d4; font-size:14px; margin-bottom:14px;">你还没有提交陪玩师资料，入驻后即可在陪玩大厅接单赚钱。</p>
                    <a class="btn" href="${pageContext.request.contextPath}/playmate/apply">立即申请入驻</a>
                </c:otherwise>
            </c:choose>
        </div>

        <div class="panel" style="margin-bottom:0;">
            <div class="section-head"><h2>快捷操作</h2></div>
            <div class="steps" style="grid-template-columns:repeat(2,1fr);">
                <a class="step" href="${pageContext.request.contextPath}/order/list">
                    <span class="num">01</span><p>我的全部订单</p>
                </a>
                <a class="step" href="${pageContext.request.contextPath}/playmate/list">
                    <span class="num">02</span><p>查看陪玩大厅</p>
                </a>
                <a class="step" href="${pageContext.request.contextPath}/playmate/apply">
                    <span class="num">03</span><p>申请/更新资料</p>
                </a>
                <a class="step" href="${pageContext.request.contextPath}/home">
                    <span class="num">04</span><p>刷新工作台</p>
                </a>
            </div>
        </div>
    </div>

    <%-- 待处理订单 --%>
    <div class="panel">
        <div class="section-head">
            <h2>待处理订单 <small>最近 ${waitAccept + inService} 笔需跟进</small></h2>
            <a class="more" href="${pageContext.request.contextPath}/order/list">全部订单 →</a>
        </div>

        <c:forEach var="o" items="${myOrders}">
            <div class="order-card">
                <div class="order-top">
                    <div class="game-ico">🎮</div>
                    <div>
                        <div class="title">${o.userNickname} 的预约 · ${o.gameName}</div>
                        <div class="no">订单号 ${o.orderNo}</div>
                    </div>
                    <c:choose>
                        <c:when test="${o.status == 0}"><span class="badge badge-warn">待接单</span></c:when>
                        <c:when test="${o.status == 1}"><span class="badge badge-info">已接单</span></c:when>
                        <c:when test="${o.status == 2}"><span class="badge badge-purple">进行中</span></c:when>
                        <c:when test="${o.status == 3}"><span class="badge badge-star">待评价</span></c:when>
                        <c:when test="${o.status == 4}"><span class="badge badge-ok">已完成</span></c:when>
                        <c:otherwise><span class="badge badge-gray">已取消</span></c:otherwise>
                    </c:choose>
                </div>
                <div class="order-info">
                    <span>预约 <b><fmt:formatDate value="${o.appointTime}" pattern="MM-dd HH:mm"/></b></span>
                    <span>时长 <b>${o.hours} 小时</b></span>
                    <span>订单金额 <b class="money">¥${o.totalMoney}</b></span>
                    <span>我的收入 <b style="color:#55efc4;">¥<fmt:formatNumber value="${o.totalMoney * 0.8}" pattern="0.00"/></b></span>
                </div>
                <c:if test="${not empty o.remark}">
                    <div style="color:#8f9ab5; font-size:13px; margin-bottom:12px;">备注：${o.remark}</div>
                </c:if>
                <div class="order-foot">
                    <span class="time">下单时间 <fmt:formatDate value="${o.orderTime}" pattern="yyyy-MM-dd HH:mm"/></span>
                    <c:if test="${o.status == 0}">
                        <form method="post" action="${pageContext.request.contextPath}/order/action">
                            <input type="hidden" name="op" value="accept">
                            <input type="hidden" name="id" value="${o.id}">
                            <button class="btn btn-sm btn-success" type="submit">接单</button>
                        </form>
                    </c:if>
                    <c:if test="${o.status == 1}">
                        <form method="post" action="${pageContext.request.contextPath}/order/action">
                            <input type="hidden" name="op" value="start">
                            <input type="hidden" name="id" value="${o.id}">
                            <button class="btn btn-sm" type="submit">开始服务</button>
                        </form>
                    </c:if>
                    <c:if test="${o.status == 2}">
                        <form method="post" action="${pageContext.request.contextPath}/order/action">
                            <input type="hidden" name="op" value="finish">
                            <input type="hidden" name="id" value="${o.id}">
                            <button class="btn btn-sm btn-success" type="submit">完成服务</button>
                        </form>
                    </c:if>
                </div>
            </div>
        </c:forEach>

        <c:if test="${empty myOrders}">
            <div style="text-align:center; padding:40px 0;">
                <div style="font-size:44px; margin-bottom:12px;">🎧</div>
                <p style="color:#8f9ab5; margin-bottom:16px;">还没有接到订单，上架资料并保持在线，客户很快就会找上门！</p>
            </div>
        </c:if>
    </div>
</div>
<div class="footer">接单工作台 · 陪玩订单系统</div>
</body>
</html>
