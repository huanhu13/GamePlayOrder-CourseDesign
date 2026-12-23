<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<!DOCTYPE html>
<html>
<head>
    <title>管理后台 - 陪玩订单系统</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>
<%@ include file="/common/nav.jsp" %>
<div class="container">

    <%-- 欢迎横幅 --%>
    <div class="banner" style="height:200px; background-image:url('${pageContext.request.contextPath}/images/esports-stage.jpg'); margin-bottom:20px;">
        <div class="banner-text" style="bottom:34px;">
            <span class="hero-tag">ADMIN CONSOLE</span>
            <h1 style="font-size:30px;">管理后台 <em>运营总览</em></h1>
            <p>审核入驻申请、跟踪全站订单与结算收益，一切尽在掌握</p>
        </div>
    </div>

    <c:if test="${not empty msg}">
        <div class="msg">${msg}</div>
    </c:if>

    <%-- 核心数据卡 --%>
    <div class="stats">
        <div class="stat"><b>${userCount}</b><span>注册用户</span></div>
        <div class="stat"><b>${playmateCount}</b><span>在架陪玩师</span></div>
        <div class="stat"><b>${pendingCount}</b><span>待审核申请</span></div>
        <div class="stat"><b>${orderCount}</b><span>全部订单</span></div>
        <div class="stat"><b>¥${totalTrade}</b><span>累计交易额</span></div>
        <div class="stat"><b>¥${platformIncome}</b><span>平台收益</span></div>
    </div>

    <%-- 快捷入口 --%>
    <div class="panel">
        <div class="section-head"><h2>快捷入口</h2></div>
        <div class="steps">
            <a class="step" href="${pageContext.request.contextPath}/admin/playmate">
                <span class="num">01</span><p>陪玩师审核 <c:if test="${pendingCount > 0}"><span class="badge badge-warn">${pendingCount} 待处理</span></c:if></p>
            </a>
            <a class="step" href="${pageContext.request.contextPath}/admin/settlement">
                <span class="num">02</span><p>结算记录</p>
            </a>
            <a class="step" href="${pageContext.request.contextPath}/order/list">
                <span class="num">03</span><p>全部订单</p>
            </a>
            <a class="step" href="${pageContext.request.contextPath}/playmate/list">
                <span class="num">04</span><p>陪玩大厅</p>
            </a>
        </div>
    </div>

    <%-- 待审核 + 最近订单 --%>
    <div style="display:grid; grid-template-columns:1fr 1fr; gap:18px;">
        <div class="panel" style="margin-bottom:0;">
            <div class="section-head">
                <h2>待审核申请 <small>${pendingCount} 条</small></h2>
                <a class="more" href="${pageContext.request.contextPath}/admin/playmate">全部 →</a>
            </div>
            <div class="rank-list">
                <c:forEach var="p" items="${pendingPlaymates}">
                    <div class="rank-item">
                        <div class="avatar" style="width:36px;height:36px;border-radius:50%;background:linear-gradient(135deg,#7c5cff,#22d3ee);display:flex;align-items:center;justify-content:center;color:#fff;font-weight:bold;flex-shrink:0;">
                            ${fn:substring(p.nickname, 0, 1)}
                        </div>
                        <div>
                            <div class="rank-name">${p.nickname} <span class="badge badge-warn">待审核</span></div>
                            <div class="rank-sub">${p.gameName} · ${p.area} · ¥${p.price}/h</div>
                        </div>
                        <div style="margin-left:auto; display:flex; gap:6px;">
                            <form method="post" action="${pageContext.request.contextPath}/admin/playmate">
                                <input type="hidden" name="op" value="pass">
                                <input type="hidden" name="id" value="${p.id}">
                                <button class="btn btn-sm btn-success" type="submit">通过</button>
                            </form>
                            <form method="post" action="${pageContext.request.contextPath}/admin/playmate">
                                <input type="hidden" name="op" value="reject">
                                <input type="hidden" name="id" value="${p.id}">
                                <button class="btn btn-sm btn-warning" type="submit">驳回</button>
                            </form>
                        </div>
                    </div>
                </c:forEach>
                <c:if test="${empty pendingPlaymates}">
                    <div style="color:#8f9ab5; text-align:center; padding:24px 0;">暂无待审核申请 ✓</div>
                </c:if>
            </div>
        </div>

        <div class="panel" style="margin-bottom:0;">
            <div class="section-head">
                <h2>最近订单</h2>
                <a class="more" href="${pageContext.request.contextPath}/order/list">全部 →</a>
            </div>
            <table>
                <tr><th>订单号</th><th>用户</th><th>陪玩师</th><th>状态</th><th>金额</th></tr>
                <c:forEach var="o" items="${recentOrders}">
                    <tr>
                        <td style="font-size:12px;">${o.orderNo}</td>
                        <td>${o.userNickname}</td>
                        <td>${o.playmateNickname}</td>
                        <td>
                            <c:choose>
                                <c:when test="${o.status == 0}"><span class="badge badge-warn">待接单</span></c:when>
                                <c:when test="${o.status == 1}"><span class="badge badge-info">已接单</span></c:when>
                                <c:when test="${o.status == 2}"><span class="badge badge-purple">进行中</span></c:when>
                                <c:when test="${o.status == 3}"><span class="badge badge-star">待评价</span></c:when>
                                <c:when test="${o.status == 4}"><span class="badge badge-ok">已完成</span></c:when>
                                <c:otherwise><span class="badge badge-gray">已取消</span></c:otherwise>
                            </c:choose>
                        </td>
                        <td style="color:#ffd166; font-weight:bold;">¥${o.totalMoney}</td>
                    </tr>
                </c:forEach>
                <c:if test="${empty recentOrders}">
                    <tr><td colspan="5">暂无订单</td></tr>
                </c:if>
            </table>
        </div>
    </div>
</div>
<div class="footer">管理后台 · 陪玩订单系统</div>
</body>
</html>
