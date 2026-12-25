<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageTitle" value="个人资料 · 校园易租"/>
<c:set var="navActive" value="profile"/>
<%@ include file="common/head.jspf" %>

<div style="max-width:820px; margin:0 auto;">
    <div style="margin-bottom:16px;">
        <h1 style="margin:0 0 4px; font-size:21px;">个人资料</h1>
        <p class="muted tiny" style="margin:0;">管理你的账号信息与登录密码。</p>
    </div>

    <div class="card panel" style="margin-bottom:14px; display:flex; gap:16px; align-items:center; flex-wrap:wrap;">
        <div class="avatar" style="width:46px; height:46px; font-size:18px;">${profile.initial}</div>
        <div style="flex:1; min-width:220px;">
            <div style="font-weight:700; font-size:16px;"><c:out value="${profile.realName}"/> <span class="badge ${profile.admin ? 'st-danger' : 'st-ok'}">${profile.admin ? '管理员' : '学生'}</span></div>
            <div class="tiny muted" style="margin-top:3px;">
                用户名 <b>${profile.username}</b> · 学号 ${profile.studentNo} · 信用 ${profile.creditScore}（${profile.creditLevel}）
            </div>
            <div class="tiny muted" style="margin-top:2px;">注册于 ${profile.createdAt}</div>
        </div>
    </div>

    <form class="card panel" method="post" action="${ctx}/profile" style="margin-bottom:14px;">
        <div class="panel-head" style="margin-bottom:12px;">
            <h2 style="margin:0; font-size:16px;">基本资料</h2>
            <span class="tiny muted">登录用户名 ${profile.username} 不可修改</span>
        </div>
        <div class="form-grid">
            <label class="field">
                <span>真实姓名</span>
                <input type="text" name="realName" maxlength="20" required value="<c:out value='${profile.realName}'/>">
            </label>
            <label class="field">
                <span>学号 <span class="hint">13 位数字</span></span>
                <input type="text" name="studentNo" maxlength="13" inputmode="numeric" pattern="\d{13}" required value="${profile.studentNo}">
            </label>
        </div>
        <div style="display:flex; justify-content:flex-end; margin-top:8px;">
            <button class="btn btn-primary" type="submit">保存个人资料</button>
        </div>
    </form>

    <form class="card panel" method="post" action="${ctx}/profile/password">
        <div class="panel-head" style="margin-bottom:12px;">
            <h2 style="margin:0; font-size:16px;">修改密码</h2>
            <span class="tiny muted">修改成功后下次登录使用新密码</span>
        </div>
        <label class="field">
            <span>当前密码</span>
            <input type="password" name="currentPassword" required autocomplete="current-password" placeholder="输入当前登录密码">
        </label>
        <div class="form-grid">
            <label class="field">
                <span>新密码 <span class="hint">6–32 位</span></span>
                <input type="password" name="newPassword" minlength="6" maxlength="32" required autocomplete="new-password" placeholder="设置新密码">
            </label>
            <label class="field">
                <span>确认新密码</span>
                <input type="password" name="confirmPassword" minlength="6" maxlength="32" required autocomplete="new-password" placeholder="再次输入新密码">
            </label>
        </div>
        <div style="display:flex; justify-content:flex-end; margin-top:8px;">
            <button class="btn btn-primary" type="submit">更新密码</button>
        </div>
    </form>
</div>

<%@ include file="common/foot.jspf" %>
