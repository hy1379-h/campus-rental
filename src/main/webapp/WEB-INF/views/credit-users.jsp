<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageTitle" value="信用中心 · 校园易租"/>
<c:set var="navActive" value="credit"/>
<%@ include file="common/head.jspf" %>

<div class="panel-head" style="margin-bottom:16px;">
    <div>
        <h1 style="margin:0; font-size:21px;">信用中心</h1>
        <p class="muted tiny" style="margin:2px 0 0;">
            管理员视角：按姓名、拼音首字母或学号找人，也能换个排序方式看谁信用最好、谁订单最多。
        </p>
    </div>
</div>

<div class="card panel">
    <div class="panel-head" style="margin-bottom:12px;">
        <h2>全部用户</h2>
        <span class="sub">当前显示 ${users.size()} 人 / 共 ${total} 人</span>
    </div>

    <form method="get" action="${ctx}/credit" class="filters" style="margin:0 0 12px;">
        <div class="filter-search" style="flex:1;">
            <input type="text" name="q" value="${keyword}" placeholder="输入姓名、学号或账号，例如「张」或 2023110100001">
            <c:if test="${not empty letter}">
                <input type="hidden" name="letter" value="${letter}">
            </c:if>
            <select name="sort" style="max-width:170px; flex:0 0 170px;">
                <option value="credit" ${sort == 'credit' ? 'selected' : ''}>按信用分</option>
                <option value="name" ${sort == 'name' ? 'selected' : ''}>按姓名首字母</option>
                <option value="newest" ${sort == 'newest' ? 'selected' : ''}>按注册时间</option>
                <option value="orders" ${sort == 'orders' ? 'selected' : ''}>按订单数</option>
                <option value="active" ${sort == 'active' ? 'selected' : ''}>按进行中订单</option>
            </select>
            <button class="btn btn-primary" type="submit">搜索 / 排序</button>
        </div>
    </form>

    <div class="letter-bar">
        <c:url var="allUrl" value="/credit">
            <c:param name="sort" value="${sort}"/>
            <c:if test="${not empty keyword}"><c:param name="q" value="${keyword}"/></c:if>
        </c:url>
        <a class="letter ${empty letter ? 'active' : ''}" href="${allUrl}">全部</a>
        <c:forEach items="${letters}" var="L">
            <c:url var="letterUrl" value="/credit">
                <c:param name="letter" value="${L}"/>
                <c:param name="sort" value="${sort}"/>
                <c:if test="${not empty keyword}"><c:param name="q" value="${keyword}"/></c:if>
            </c:url>
            <c:set var="cnt" value="${letterCounts[L]}"/>
            <c:choose>
                <c:when test="${cnt > 0}">
                    <a class="letter ${letter == L ? 'active' : ''}" href="${letterUrl}">${L}<small>${cnt}</small></a>
                </c:when>
                <c:otherwise>
                    <span class="letter disabled">${L}</span>
                </c:otherwise>
            </c:choose>
        </c:forEach>
    </div>

    <c:if test="${empty users}">
        <div class="empty" style="padding:36px;">
            <div class="ico">—</div>
            <h3>没有匹配的用户</h3>
            <p class="tiny">换个关键字，或者点「全部」重来。</p>
        </div>
    </c:if>

    <c:if test="${not empty users}">
        <table class="table" style="margin-top:6px;">
            <tr>
                <th>姓名</th><th>学号</th><th>信用分</th>
                <th class="num">可用保证金</th><th class="num">冻结中</th>
                <th class="num">租入</th><th class="num">出租</th><th class="num">进行中</th>
                <th>注册</th><th></th>
            </tr>
            <c:forEach items="${users}" var="u">
                <tr>
                    <td>
                        <span class="initial-badge">${u.initial}</span>
                        <a href="${ctx}/credit?uid=${u.id}" style="font-weight:650; color:var(--brand);">
                            <c:out value="${u.realName}"/>
                        </a>
                        <div class="tiny muted" style="margin-left:26px;">${u.username}</div>
                    </td>
                    <td class="tiny muted">${u.studentNo}</td>
                    <td>
                        <span style="font-weight:700;">${u.creditScore}</span>
                        <span class="badge ${u.levelCss}" style="margin-left:6px;">${u.level}</span>
                    </td>
                    <td class="num mono tiny">${u.availableText}</td>
                    <td class="num mono tiny" style="color:${u.frozenText == '¥0' ? 'inherit' : 'var(--warn)'};">
                        ${u.frozenText}
                    </td>
                    <td class="num tiny">${u.rentCount}</td>
                    <td class="num tiny">${u.lendCount}</td>
                    <td class="num tiny">${u.activeCount}</td>
                    <td class="tiny muted">${u.createdDate}</td>
                    <td style="text-align:right;">
                        <a class="btn btn-sm" href="${ctx}/credit?uid=${u.id}">查看详情</a>
                    </td>
                </tr>
            </c:forEach>
        </table>
    </c:if>
</div>

<%@ include file="common/foot.jspf" %>
