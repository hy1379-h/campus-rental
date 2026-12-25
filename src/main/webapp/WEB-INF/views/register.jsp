<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>注册 · 校园易租</title>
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
            <div class="auth-eyebrow" style="color:var(--muted);">SIGN UP</div>
            <h2>注册</h2>
            <p class="auth-sub">填写学生信息创建账号，注册后自动登录。</p>

            <c:if test="${not empty error}">
                <div class="flash flash-error">${error}</div>
            </c:if>

            <form method="post" action="${ctx}/register">
                <label class="field">
                    <span>用户名 <span class="hint">3–20 位小写字母、数字或下划线</span></span>
                    <input type="text" name="username" maxlength="20" required autofocus
                           value="<c:out value='${form.username}'/>" placeholder="例如 zhangsan">
                </label>
                <label class="field">
                    <span>真实姓名</span>
                    <input type="text" name="realName" maxlength="20" required
                           value="<c:out value='${form.realName}'/>" placeholder="例如 张三">
                </label>
                <label class="field">
                    <span>学号 <span class="hint">13 位数字，例如 2023110100001</span></span>
                    <input type="text" name="studentNo" maxlength="13" inputmode="numeric" pattern="\d{13}" required
                           value="<c:out value='${form.studentNo}'/>" placeholder="2023110100001">
                </label>
                <label class="field">
                    <span>密码 <span class="hint">6–32 位</span></span>
                    <input type="password" name="password" minlength="6" maxlength="32" required placeholder="设置登录密码">
                </label>
                <label class="field">
                    <span>确认密码</span>
                    <input type="password" name="confirmPassword" minlength="6" maxlength="32" required placeholder="再输入一次密码">
                </label>
                <button class="btn btn-primary btn-block auth-submit" type="submit">注册并登录</button>
            </form>
            <div class="auth-switch">已有账号？<a href="${ctx}/login">返回登录</a></div>
        </div>
        <div class="auth-panel-foot">本地课程项目 · 数据全部本地生成，不涉及真实资金</div>
    </section>
</div>
</body>
</html>
