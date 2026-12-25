<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>登录 · 校园易租</title>
    <link rel="stylesheet" href="${ctx}/assets/app.css">
</head>
<body class="auth-body">

<div class="auth-shell">
    <section class="auth-visual">
        <div class="auth-brand">
            <span class="brand-mark">易</span>
            <span>校园易租<small>校园闲置 · 资产账本</small></span>
        </div>

        <div class="auth-statement">
            <div class="auth-eyebrow">CAMPUS RENTAL LEDGER</div>
            <h1>先算清楚，<br>再决定租还是买。</h1>
            <p>把闲置挂出来，把要用的租回来。<br>每一笔租金，都在回本的路上。</p>
        </div>

        <div class="auth-figures">
            <span><b>11</b> 件在架物品</span>
            <span><b>4</b> 个品类</span>
            <span><b>4</b> 个信用档位</span>
        </div>
        <div class="auth-credit">CampusRent 1.0 · 课程项目</div>
    </section>

    <section class="auth-panel">
        <div class="auth-inner">
            <div class="auth-eyebrow" style="color:var(--muted);">SIGN IN</div>
            <h2>登录</h2>
            <p class="auth-sub">用校园账号登录，开始租借或出租。</p>

            <c:if test="${not empty error}">
                <div class="flash flash-error">${error}</div>
            </c:if>

            <form method="post" action="${ctx}/login">
                <label class="field">
                    <span>账号</span>
                    <input type="text" name="username" value="${username}" placeholder="学号或用户名" autofocus>
                </label>
                <label class="field">
                    <span>口令</span>
                    <input type="password" name="password" placeholder="请输入密码">
                </label>
                <button class="btn btn-primary btn-block auth-submit" type="submit">登录</button>
            </form>
            <div class="auth-switch">还没有账号？<a href="${ctx}/register">注册一个学生账号</a></div>

        </div>
        <div class="auth-panel-foot">本地课程项目 · 数据全部本地生成，不涉及真实资金</div>
    </section>
</div>
</body>
</html>
