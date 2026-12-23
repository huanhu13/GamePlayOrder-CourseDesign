<%-- 公共顶部导航（按角色显示不同菜单） --%>
<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<div class="nav">
    <a class="brand" href="${pageContext.request.contextPath}/home">陪玩订单系统</a>

    <%-- 首页入口按角色命名 --%>
    <c:choose>
        <c:when test="${loginUser.role == 2}">
            <a href="${pageContext.request.contextPath}/home">管理后台</a>
            <a href="${pageContext.request.contextPath}/admin/playmate">陪玩师审核</a>
            <a href="${pageContext.request.contextPath}/admin/settlement">结算记录</a>
            <a href="${pageContext.request.contextPath}/order/list">全部订单</a>
        </c:when>
        <c:when test="${loginUser.role == 1}">
            <a href="${pageContext.request.contextPath}/home">接单工作台</a>
            <a href="${pageContext.request.contextPath}/order/list">我的订单</a>
            <a href="${pageContext.request.contextPath}/playmate/list">陪玩大厅</a>
            <a href="${pageContext.request.contextPath}/playmate/profile">我的资料</a>
        </c:when>
        <c:otherwise>
            <a href="${pageContext.request.contextPath}/home">首页</a>
            <a href="${pageContext.request.contextPath}/playmate/list">陪玩大厅</a>
            <c:if test="${not empty loginUser}">
                <a href="${pageContext.request.contextPath}/order/list">我的订单</a>
                <a href="${pageContext.request.contextPath}/playmate/apply">申请陪玩师</a>
            </c:if>
        </c:otherwise>
    </c:choose>

    <div class="right">
        <c:choose>
            <c:when test="${not empty loginUser}">
                <span>您好，${loginUser.nickname}
                    <c:if test="${loginUser.role == 1}"><span class="badge badge-purple">陪玩师</span></c:if>
                    <c:if test="${loginUser.role == 2}"><span class="badge badge-info">管理员</span></c:if>
                </span>
                <a href="${pageContext.request.contextPath}/logout">退出</a>
            </c:when>
            <c:otherwise>
                <a href="${pageContext.request.contextPath}/login.jsp">登录</a>
                <a class="btn btn-sm" href="${pageContext.request.contextPath}/register">免费注册</a>
            </c:otherwise>
        </c:choose>
    </div>
</div>
