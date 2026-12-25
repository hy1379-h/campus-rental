<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageTitle" value="操作日志 · 校园易租"/>
<c:set var="navActive" value="logs"/>
<%@ include file="common/head.jspf" %>

<div class="panel-head" style="margin-bottom:16px;">
    <div>
        <h1 style="margin:0; font-size:21px;">操作日志</h1>
        <p class="muted tiny" style="margin:2px 0 0;">记录登录/退出、资料与密码修改、物品增删改、订单流转、钱包与后台操作，共 ${total} 条。</p>
    </div>
    <div style="display:flex; gap:8px; flex-wrap:wrap;">
        <a class="btn btn-sm" href="${ctx}/admin/dashboard">← 返回后台</a>
        <a class="btn btn-sm btn-primary" href="${ctx}/admin/logs/export?${exportQuery}">导出 CSV</a>
    </div>
</div>

<form class="filters" method="get" action="${ctx}/admin/logs" style="margin-top:0; margin-bottom:12px;">
    <div class="filter-search" style="flex-wrap:wrap;">
        <input type="text" name="q" value="<c:out value='${q}'/>" placeholder="搜索操作人、详情或 IP" style="min-width:180px;">
        <select name="action" style="max-width:170px; flex:0 0 170px;">
            <option value="">全部操作</option>
            <c:forEach items="${actions}" var="a">
                <option value="${a.key}" ${action == a.key ? 'selected' : ''}>${a.value}</option>
            </c:forEach>
        </select>
        <input type="date" name="from" value="${from}" title="开始日期" style="max-width:145px; flex:0 0 145px;">
        <input type="date" name="to" value="${to}" title="结束日期" style="max-width:145px; flex:0 0 145px;">
        <button class="btn btn-primary" type="submit">筛选</button>
        <a class="btn" href="${ctx}/admin/logs">重置</a>
    </div>
</form>

<div class="card panel" style="overflow-x:auto;">
    <c:if test="${empty logs}">
        <div class="empty" style="padding:28px 10px;">
            <div class="ico">—</div>
            <h3>没有符合条件的操作记录</h3>
            <p class="tiny">换个操作类型或日期范围再试。</p>
        </div>
    </c:if>
    <c:if test="${not empty logs}">
        <table class="table">
            <tr>
                <th style="width:145px;">时间</th>
                <th style="width:125px;">操作人</th>
                <th style="width:130px;">操作</th>
                <th style="width:100px;">对象</th>
                <th>详情</th>
                <th style="width:110px;">IP</th>
            </tr>
            <c:forEach items="${logs}" var="l">
                <tr>
                    <td class="mono tiny" style="white-space:nowrap;">${l.createdAt}</td>
                    <td>
                        <c:choose>
                            <c:when test="${not empty l.actorName}">
                                <span style="font-weight:600;"><c:out value="${l.actorName}"/></span>
                                <div class="tiny muted">@${l.actorUsername}</div>
                            </c:when>
                            <c:otherwise><span class="muted tiny">未登录 / 匿名</span></c:otherwise>
                        </c:choose>
                    </td>
                    <td>
                        <span class="badge st-ok">${l.actionLabel}</span>
                        <div class="tiny muted mono" style="margin-top:2px;">${l.action}</div>
                    </td>
                    <td class="tiny muted">
                        <c:if test="${not empty l.targetType}">${l.targetType}<c:if test="${not empty l.targetId}"> #${l.targetId}</c:if></c:if>
                    </td>
                    <td style="line-height:1.55;"><c:out value="${l.detail}"/></td>
                    <td class="tiny muted mono">${l.ip}</td>
                </tr>
            </c:forEach>
        </table>
    </c:if>
</div>

<c:if test="${pages > 1}">
    <nav class="pager" aria-label="操作日志分页">
        <c:if test="${pageNo > 1}">
            <a class="btn btn-sm" href="${ctx}/admin/logs?${query}page=${pageNo - 1}">← 上一页</a>
        </c:if>
        <c:forEach begin="1" end="${pages}" var="p">
            <c:choose>
                <c:when test="${p == pageNo}"><span class="pager-num current" aria-current="page">${p}</span></c:when>
                <c:otherwise><a class="pager-num" href="${ctx}/admin/logs?${query}page=${p}">${p}</a></c:otherwise>
            </c:choose>
        </c:forEach>
        <c:if test="${pageNo < pages}">
            <a class="btn btn-sm" href="${ctx}/admin/logs?${query}page=${pageNo + 1}">下一页 →</a>
        </c:if>
        <span class="pager-info">第 ${pageNo} / ${pages} 页 · 共 ${total} 条</span>
    </nav>
</c:if>

<%@ include file="common/foot.jspf" %>
