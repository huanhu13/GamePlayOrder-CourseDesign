<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html>
<head>
    <title>申请成为陪玩师 - 陪玩订单系统</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body class="page-bg" style="background-image:linear-gradient(rgba(11,15,28,.82),rgba(11,15,28,.92)),url('${pageContext.request.contextPath}/images/gaming-room.jpg');">
<%@ include file="/common/nav.jsp" %>
<div class="container">
    <div class="apply-wrap">

        <%-- 左侧：入驻权益（背景为整页背景图） --%>
        <div class="apply-banner">
            <div class="apply-banner-text">
                <span class="hero-tag">JOIN US · 陪玩师入驻</span>
                <h1>把热爱<br>变成<em>收益</em></h1>
                <p>零门槛入驻，边玩游戏边赚钱。审核通过即可上架陪玩大厅，订单收入平台仅抽成 20%。</p>
                <div class="apply-perks">
                    <div><span>💰</span><div><b>80% 高分成</b><small>订单收入大部分归你</small></div></div>
                    <div><span>⚡</span><div><b>即时接单</b><small>预约订单实时推送</small></div></div>
                    <div><span>🛡️</span><div><b>平台担保</b><small>服务完成自动结算</small></div></div>
                    <div><span>⭐</span><div><b>好评涨单</b><small>评分越高推荐越靠前</small></div></div>
                </div>
            </div>
        </div>

        <%-- 右侧：表单 / 状态 --%>
        <div class="apply-form">
            <c:if test="${not empty msg}">
                <div class="msg">${msg}</div>
            </c:if>

            <c:choose>
                <%-- 已提交过申请：展示审核状态卡 --%>
                <c:when test="${not empty myPlaymate}">
                    <h2>我的入驻状态</h2>
                    <p class="sub">你已提交陪玩师资料，以下是当前审核进度</p>
                    <div class="apply-status">
                        <div class="status-icon">
                            <c:choose>
                                <c:when test="${myPlaymate.status == 0}">⏳</c:when>
                                <c:when test="${myPlaymate.status == 1}">🎉</c:when>
                                <c:otherwise>📝</c:otherwise>
                            </c:choose>
                        </div>
                        <div class="status-title">
                            <c:choose>
                                <c:when test="${myPlaymate.status == 0}"><span class="badge badge-warn">待审核</span></c:when>
                                <c:when test="${myPlaymate.status == 1}"><span class="badge badge-ok">已通过 · 正式上架</span></c:when>
                                <c:otherwise><span class="badge badge-gray">已驳回</span></c:otherwise>
                            </c:choose>
                        </div>
                        <p class="status-desc">
                            <c:choose>
                                <c:when test="${myPlaymate.status == 0}">管理员正在审核你的资料，请耐心等待，通过后即可接单。</c:when>
                                <c:when test="${myPlaymate.status == 1}">恭喜入驻成功！已开放接单，去完善个人主页吸引更多老板吧。</c:when>
                                <c:otherwise>资料未通过审核，可前往个人主页修改后重新等待审核。</c:otherwise>
                            </c:choose>
                        </p>
                        <div class="apply-detail">
                            <div><span>擅长游戏</span><b>${myPlaymate.gameName}</b></div>
                            <div><span>大区/段位</span><b>${myPlaymate.area}</b></div>
                            <div><span>服务价格</span><b>¥${myPlaymate.price} /小时</b></div>
                        </div>
                        <c:if test="${myPlaymate.status == 1}">
                            <a class="btn btn-lg" style="width:100%; display:block; text-align:center; margin-top:18px;"
                               href="${pageContext.request.contextPath}/playmate/profile">查看 / 编辑个人主页</a>
                        </c:if>
                    </div>
                </c:when>

                <%-- 管理员无需申请 --%>
                <c:when test="${loginUser.role == 2}">
                    <h2>管理员账号</h2>
                    <p class="sub">管理员负责审核与运营，无需申请成为陪玩师。</p>
                    <a class="btn btn-lg" href="${pageContext.request.contextPath}/home">返回管理后台</a>
                </c:when>

                <%-- 填写入驻申请 --%>
                <c:otherwise>
                    <h2>申请成为陪玩师 🎮</h2>
                    <p class="sub">填写资料后由管理员审核，通过即上架大厅</p>
                    <form action="${pageContext.request.contextPath}/playmate/apply" method="post">
                        <div class="form-item">
                            <label>擅长游戏</label>
                            <input type="text" name="gameName" value="${gameName}" required placeholder="如：王者荣耀">
                        </div>
                        <div class="form-item">
                            <label>大区/段位</label>
                            <input type="text" name="area" value="${area}" required placeholder="如：微信区·王者50星">
                        </div>
                        <div class="form-item">
                            <label>价格(元/小时)</label>
                            <input type="number" name="price" step="0.01" min="0.01" max="9999" value="${price}" required placeholder="如：38">
                        </div>
                        <div class="form-item">
                            <label>个人简介</label>
                            <textarea name="intro" rows="4" placeholder="介绍一下你的风格、擅长位置和教学特色吧～（选填）">${intro}</textarea>
                        </div>
                        <div class="form-item">
                            <label></label>
                            <button type="submit" class="btn btn-lg">提交入驻申请</button>
                        </div>
                    </form>
                </c:otherwise>
            </c:choose>
        </div>
    </div>
</div>
<div class="footer">陪玩师入驻 · 陪玩订单系统</div>
</body>
</html>
