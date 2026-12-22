<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageTitle" value="${target.realName} · 信用详情"/>
<c:set var="navActive" value="credit"/>
<%@ include file="common/head.jspf" %>

<div class="panel-head" style="margin-bottom:16px;">
    <div style="display:flex; align-items:center; gap:12px; flex-wrap:wrap;">
        <h1 style="margin:0; font-size:20px;"><c:out value="${target.realName}"/></h1>
        <span class="badge ${target.creditScore >= 95 ? 'st-ok' : (target.creditScore >= 60 ? 'st-warn' : 'st-danger')}">
            信用 ${target.creditScore} · ${target.creditLevel}
        </span>
        <span class="tiny muted">学号 ${target.studentNo} · 账号 ${target.username}</span>
    </div>
    <a class="btn btn-sm" href="${ctx}/credit">← 返回用户列表</a>
</div>

<div class="kpi-grid">
    <div class="card kpi">
        <div class="label">进行中订单</div>
        <div class="value">${activeCount}<small>单</small></div>
        <div class="delta">作为租客统计</div>
    </div>
    <div class="card kpi">
        <div class="label">已完成</div>
        <div class="value">${completedCount}<small>单</small></div>
        <div class="delta">累计租入 ${asRenter.size()} 单</div>
    </div>
    <div class="card kpi">
        <div class="label">超期中</div>
        <div class="value" style="color:${overdueCount > 0 ? 'var(--danger)' : 'inherit'};">${overdueCount}<small>单</small></div>
        <div class="delta">已取消 ${cancelledCount} 单</div>
    </div>
    <div class="card kpi">
        <div class="label">保证金</div>
        <div class="value">${account.balanceText}</div>
        <div class="delta">可用 ${account.availableText} · 冻结 ${account.frozenText}</div>
    </div>
</div>

<div class="detail-grid" style="margin-top:16px;">
    <div class="card panel">
        <div class="panel-head">
            <h2>信用变更流水</h2>
            <span class="sub">授信：${tier.label} · 已用 ${creditInfo.usedText} / ${tier.totalLimitText}</span>
        </div>
        <c:choose>
            <c:when test="${empty events}">
                <div class="muted tiny">该用户还没有信用变更记录。</div>
            </c:when>
            <c:otherwise>
                <table class="table">
                    <tr><th>变动</th><th>原因</th><th>关联订单</th><th>时间</th></tr>
                    <c:forEach items="${events}" var="e">
                        <tr>
                            <td class="mono" style="font-weight:700; color:${e.positive ? 'var(--ok)' : 'var(--danger)'};">
                                ${e.deltaText}
                            </td>
                            <td class="tiny"><c:out value="${e.reason}"/></td>
                            <td class="tiny muted">
                                <c:choose>
                                    <c:when test="${not empty e.refOrderId}">
                                        <a href="${ctx}/order?id=${e.refOrderId}" style="color:var(--brand);">#${e.refOrderId}</a>
                                    </c:when>
                                    <c:otherwise>—</c:otherwise>
                                </c:choose>
                            </td>
                            <td class="tiny muted">${e.createdAt}</td>
                        </tr>
                    </c:forEach>
                </table>
            </c:otherwise>
        </c:choose>
    </div>

    <div class="card panel">
        <div class="panel-head"><h2>信用权益</h2></div>
        <div class="rules">
            <div class="rule"><span>能否下单</span>
                <b style="color:${target.creditScore >= minCredit ? 'var(--ok)' : 'var(--danger)'};">
                    ${target.creditScore >= minCredit ? '可以' : '受限'}（需 ${minCredit} 分）
                </b>
            </div>
            <div class="rule"><span>授信状态</span>
                <b style="color:${creditInfo.blocked ? 'var(--danger)' : 'var(--ok)'};">
                    ${creditInfo.blocked ? '暂停' : '正常'}
                </b>
            </div>
            <div class="rule"><span>授信档位</span><b>${tier.label} ${tier.code}</b></div>
            <div class="rule"><span>授信额度</span><b>已用 ${creditInfo.usedText} / ${tier.totalLimitText}</b></div>
            <div class="rule"><span>单笔抵扣上限</span><b>${tier.perOrderCapText}</b></div>
            <div class="rule"><span>当前冻结</span><b>${account.frozenText}</b></div>
        </div>
        <div class="tiny muted" style="margin-top:14px; border-top:1px dashed var(--line); padding-top:12px;">
            <b>授信评估：</b>${creditInfo.reason}
            <div style="margin-top:4px;">${creditInfo.nextHint}</div>
            <div style="margin-top:6px;">
                授信额度用于下单时抵扣保证金：单笔最多抵扣 ${tier.perOrderCapText}，剩余部分照常冻结现金。
                订单结束自动释放；发生理赔违约会扣分并进入 180 天冷却期。
            </div>
        </div>
    </div>
</div>

<div class="card panel" style="margin-top:16px;">
    <div class="panel-head">
        <h2>作为租客的订单</h2>
        <span class="sub">${asRenter.size()} 单</span>
    </div>
    <c:choose>
        <c:when test="${empty asRenter}">
            <div class="muted tiny">还没有租过东西。</div>
        </c:when>
        <c:otherwise>
            <table class="table">
                <tr><th>物品</th><th>租期</th><th>金额</th><th>状态</th><th>单号</th><th></th></tr>
                <c:forEach items="${asRenter}" var="o">
                    <tr>
                        <td style="font-weight:600;"><c:out value="${o.itemTitle}"/></td>
                        <td class="tiny muted">${o.rangeText}</td>
                        <td class="mono tiny">${o.totalText}</td>
                        <td><span class="badge ${o.statusCss}">${o.statusText}</span></td>
                        <td class="tiny mono muted">${o.orderNo}</td>
                        <td style="text-align:right;">
                            <a class="btn btn-sm" href="${ctx}/order?id=${o.id}">查看</a>
                        </td>
                    </tr>
                </c:forEach>
            </table>
        </c:otherwise>
    </c:choose>
</div>

<div class="card panel" style="margin-top:16px;">
    <div class="panel-head">
        <h2>作为主人的订单</h2>
        <span class="sub">${asOwner.size()} 单</span>
    </div>
    <c:choose>
        <c:when test="${empty asOwner}">
            <div class="muted tiny">还没有出租记录。</div>
        </c:when>
        <c:otherwise>
            <table class="table">
                <tr><th>物品</th><th>租客</th><th>租期</th><th>金额</th><th>状态</th><th></th></tr>
                <c:forEach items="${asOwner}" var="o">
                    <tr>
                        <td style="font-weight:600;"><c:out value="${o.itemTitle}"/></td>
                        <td class="tiny">${o.renterName}</td>
                        <td class="tiny muted">${o.rangeText}</td>
                        <td class="mono tiny">${o.totalText}</td>
                        <td><span class="badge ${o.statusCss}">${o.statusText}</span></td>
                        <td style="text-align:right;">
                            <a class="btn btn-sm" href="${ctx}/order?id=${o.id}">查看</a>
                        </td>
                    </tr>
                </c:forEach>
            </table>
        </c:otherwise>
    </c:choose>
</div>

<%@ include file="common/foot.jspf" %>
