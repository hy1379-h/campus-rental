<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="status" value="${requestScope['javax.servlet.error.status_code']}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <title>出错了 · 校园易租</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/app.css">
</head>
<body>
<div class="wrap" style="padding:90px 24px; text-align:center;">
    <div style="font-size:44px; color:var(--muted);">—</div>
    <h1 style="font-size:24px; margin:14px 0 6px;">
        ${status == 403 ? '没有权限' : (status == 404 ? '页面不见了' : '出了点问题')}
    </h1>
    <p class="muted">
        ${status == 403 ? '这个页面只有管理员能进。' : (status == 404 ? '你访问的地址不存在，或者物品已被下架。' : '系统开了个小差，请稍后再试。')}
    </p>
    <a class="btn btn-primary" href="${pageContext.request.contextPath}/items" style="margin-top:18px;">回到物品广场</a>
</div>
</body>
</html>
