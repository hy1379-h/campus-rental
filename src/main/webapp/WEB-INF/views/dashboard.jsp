<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageTitle" value="后台看板 · 校园易租"/>
<c:set var="navActive" value="admin"/>
<%@ include file="common/head.jspf" %>

<div class="panel-head" style="margin-bottom:16px;">
    <div>
        <h1 style="margin:0; font-size:21px;">运营看板</h1>
        <p class="muted tiny" style="margin:2px 0 0;">物品供给、成交、押金在管、争议情况一屏看完。</p>
    </div>
    <div style="display:flex; gap:8px; flex-wrap:wrap;">
        <a class="btn btn-sm" href="${ctx}/admin/export">导出流水 CSV</a>
        <a class="btn btn-sm" href="${ctx}/admin/export?type=accounts">导出账户 CSV</a>
        <a class="btn btn-sm" href="${ctx}/admin/claims">理赔仲裁 →</a>
        <a class="btn btn-sm" href="${ctx}/admin/logs">操作日志 →</a>
    </div>
</div>

<div class="kpi-grid">
    <div class="card kpi">
        <div class="label">在架物品</div>
        <div class="value">${stats.onShelf}<small>/ ${stats.items} 件</small></div>
        <div class="delta">覆盖 ${stats.students} 位实名同学</div>
    </div>
    <div class="card kpi">
        <div class="label">订单总数</div>
        <div class="value">${stats.orders}<small>单</small></div>
        <div class="delta">进行中 ${stats.activeOrders} 单</div>
    </div>
    <div class="card kpi">
        <div class="label">累计成交额</div>
        <div class="value">${stats.gmvText}</div>
        <div class="delta">已完成 ${stats.completed} 单</div>
    </div>
    <div class="card kpi">
        <div class="label">保证金池</div>
        <div class="value">${stats.depositPoolText}</div>
        <div class="delta">其中冻结 ${stats.depositFrozenAllText}</div>
    </div>
    <div class="card kpi">
        <div class="label">争议率</div>
        <div class="value">${stats.disputeRate}<small>%</small></div>
        <div class="delta">共 ${stats.claims} 起理赔</div>
    </div>
    <div class="card kpi">
        <div class="label">待处理理赔</div>
        <div class="value" style="color:${stats.openClaims > 0 ? 'var(--danger)' : 'inherit'};">${stats.openClaims}<small>起</small></div>
        <div class="delta" style="color:${stats.overdue > 0 ? 'var(--danger)' : 'var(--ok)'};">超期订单 ${stats.overdue} 单</div>
    </div>
    <div class="card kpi">
        <div class="label">待处理申诉</div>
        <div class="value" style="color:${stats.openDisputes > 0 ? 'var(--danger)' : 'inherit'};">${stats.openDisputes}<small>条</small></div>
        <div class="delta">与描述不符 · 需仲裁</div>
    </div>
    <div class="card kpi">
        <div class="label">待追偿</div>
        <div class="value" style="color:${stats.openDebts > 0 ? 'var(--danger)' : 'inherit'};">${stats.debtAmountText}</div>
        <div class="delta">${stats.openDebts} 笔未补缴</div>
    </div>
</div>

<div class="detail-grid" style="margin-top:16px;">
    <div class="card panel">
        <div class="panel-head"><h2>最近订单</h2></div>
        <table class="table">
            <tr><th>物品</th><th>租客</th><th>租期</th><th>金额</th><th>状态</th></tr>
            <c:forEach items="${recentOrders}" var="o">
                <tr>
                    <td><a href="${ctx}/order?id=${o.id}" style="font-weight:600;"><c:out value="${o.itemTitle}"/></a></td>
                    <td class="tiny">${o.renterName}</td>
                    <td class="tiny muted">${o.rangeText}</td>
                    <td class="mono tiny">${o.rentText}</td>
                    <td><span class="badge ${o.statusCss}">${o.statusText}</span></td>
                </tr>
            </c:forEach>
        </table>
    </div>

    <div class="card panel">
        <div class="panel-head"><h2>品类分布</h2><span class="sub">按物品数</span></div>
        <c:forEach items="${categoryStats}" var="c">
            <div class="bar-row">
                <div class="name"><c:out value="${c.category}"/></div>
                <div class="track"><div class="fill" style="width:${c.count * 100 / stats.items}%;"></div></div>
                <div class="val">${c.count} 件</div>
            </div>
        </c:forEach>

        <div class="panel-head" style="margin-top:20px;"><h2>热门物品</h2><span class="sub">按成交额</span></div>
        <c:forEach items="${topItems}" var="t">
            <div style="display:flex; align-items:center; gap:10px; padding:7px 0; border-bottom:1px solid #f2f3f9;">
                <c:choose>
                    <c:when test="${t.photoId > 0}">
                        <img class="order-thumb" style="width:38px; height:38px;" src="${ctx}/item/photo?id=${t.photoId}&s=thumb" alt="">
                    </c:when>
                    <c:otherwise>
                        <div class="order-thumb monogram-cover" style="width:38px; height:38px;"><span class="monogram" style="font-size:17px;">${t.title.substring(0,1)}</span></div>
                    </c:otherwise>
                </c:choose>
                <div style="flex:1; min-width:0;">
                    <div style="font-size:12.5px; font-weight:600; white-space:nowrap; overflow:hidden; text-overflow:ellipsis;">
                        <c:out value="${t.title}"/>
                    </div>
                    <div class="tiny muted">${t.category} · 已租 ${t.rentCount} 次</div>
                </div>
                <div class="tiny mono" style="font-weight:650;">${t.income}</div>
            </div>
        </c:forEach>
    </div>
</div>

<c:if test="${not empty openDisputes}">
    <div class="card panel" style="margin-top:16px;">
        <div class="panel-head">
            <h2>待处理「与描述不符」申诉</h2>
            <span class="sub">租客发起，需管理员仲裁</span>
        </div>
        <table class="table">
            <tr><th>订单</th><th>物品</th><th>申诉人</th><th>理由</th><th>时间</th><th></th></tr>
            <c:forEach items="${openDisputes}" var="d">
                <tr>
                    <td class="tiny mono">${d.orderNo}</td>
                    <td class="tiny"><c:out value="${d.itemTitle}"/></td>
                    <td class="tiny">${d.renterName}</td>
                    <td class="tiny muted"><c:out value="${d.reason}"/></td>
                    <td class="tiny muted">${d.createdAt}</td>
                    <td><a class="btn btn-sm" href="${ctx}/admin/claims">去仲裁</a></td>
                </tr>
            </c:forEach>
        </table>
    </div>
</c:if>

<c:if test="${not empty openClaims}">
    <div class="card panel" style="margin-top:16px;">
        <div class="panel-head">
            <h2>待处理理赔</h2>
            <span class="sub">需要管理员仲裁</span>
        </div>
        <table class="table">
            <tr><th>订单</th><th>物品</th><th>主张金额</th><th>说明</th><th>时间</th><th></th></tr>
            <c:forEach items="${openClaims}" var="c">
                <tr>
                    <td class="tiny mono">${c.orderNo}</td>
                    <td class="tiny"><c:out value="${c.itemTitle}"/></td>
                    <td class="mono" style="font-weight:700; color:var(--danger);">${c.amountText}</td>
                    <td class="tiny muted"><c:out value="${c.reason}"/></td>
                    <td class="tiny muted">${c.createdAt}</td>
                    <td><a class="btn btn-sm" href="${ctx}/admin/claims">去处理</a></td>
                </tr>
            </c:forEach>
        </table>
    </div>
</c:if>

<%@ include file="common/foot.jspf" %>
