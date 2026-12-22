<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageTitle" value="信用中心 · 校园易租"/>
<c:set var="navActive" value="credit"/>
<%@ include file="common/head.jspf" %>

<div class="panel-head" style="margin-bottom:16px;">
    <div>
        <h1 style="margin:0; font-size:21px;">信用中心</h1>
        <p class="muted tiny" style="margin:2px 0 0;">信用分决定授信档位，档位决定下单时能少冻多少保证金。</p>
    </div>
</div>

<div class="card panel">
    <div class="credit-hero">
        <div class="gauge" style="background: conic-gradient(var(--brand) 0deg, var(--brand) ${user.creditScore * 3.6}deg, #eceefb ${user.creditScore * 3.6}deg 360deg);">
            <b>${user.creditScore}</b>
            <span>信用分</span>
        </div>
        <div style="flex:1;">
            <div style="display:flex; align-items:center; gap:10px; flex-wrap:wrap;">
                <span style="font-size:18px; font-weight:750;">${user.realName}</span>
                <span class="badge ${user.creditScore >= 95 ? 'st-ok' : (user.creditScore >= 60 ? 'st-warn' : 'st-danger')}">${user.creditLevel}</span>
                <span class="badge st-primary">${tier.label} ${tier.code}</span>
                <span class="tiny muted">学号 ${user.studentNo}</span>
            </div>
            <div style="margin-top:10px; display:flex; gap:26px; flex-wrap:wrap;">
                <div>
                    <div class="tiny muted">下单门槛</div>
                    <div style="font-weight:650; font-size:14px;">
                        ${user.creditScore >= minCredit ? '已满足' : '未满足'}（需 ${minCredit} 分）
                    </div>
                </div>
                <div>
                    <div class="tiny muted">授信总额度</div>
                    <div style="font-weight:650; font-size:14px;">${tier.totalLimitText}</div>
                </div>
                <div>
                    <div class="tiny muted">已占用 / 剩余</div>
                    <div style="font-weight:650; font-size:14px;">
                        ${creditInfo.usedText} / ${creditInfo.remainingText}
                    </div>
                </div>
            </div>
        </div>
    </div>
    <div class="tiny" style="margin-top:14px; border-top:1px dashed var(--line); padding-top:12px; color:var(--ink-2);">
        <b>当前状态：</b>${creditInfo.reason}
        <span class="muted">｜ ${creditInfo.nextHint}</span>
        <div class="muted" style="margin-top:6px;">
            授信额度用于下单时抵扣保证金：单笔最多抵扣 ${tier.perOrderCapText}，剩余部分照常冻结现金。
            订单结束自动释放；发生理赔违约会扣分并进入冷却期。
        </div>
    </div>
</div>

<div class="card panel" style="margin-top:16px;">
    <div class="panel-head"><h2>授信档位</h2><span class="sub">新用户初始 70 分，没有授信；靠履约一档档往上走</span></div>
    <table class="table">
        <tr><th>档位</th><th class="num">总额度</th><th class="num">单笔上限</th><th>条件</th></tr>
        <c:forEach items="${tiers}" var="t">
            <tr style="${t.code == tier.code ? 'background:var(--brand-soft);' : ''}">
                <td>
                    <b>${t.code}</b>
                    <span class="tiny muted" style="margin-left:6px;">${t.label}</span>
                </td>
                <td class="num mono">${t.totalLimitText}</td>
                <td class="num mono">${t.perOrderCapText}</td>
                <td class="tiny muted">${t.conditionText}</td>
            </tr>
        </c:forEach>
    </table>
    <div class="tiny muted" style="margin-top:12px;">
        另外三条硬规则：<b>有未结纠纷 / 未结追偿时授信暂停</b>；<b>180 天内发生过理赔违约进入冷却期</b>；
        <b>授信只影响新订单，已冻结的订单不追溯</b>。
    </div>
</div>

<div class="detail-grid" style="margin-top:16px;">
    <div class="card panel">
        <div class="panel-head"><h2>信用变更流水</h2><span class="sub">每一次加减分都可追溯</span></div>
        <c:choose>
            <c:when test="${empty events}">
                <div class="muted tiny">还没有信用变更记录，完成第一单就会产生。</div>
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
        <div class="panel-head"><h2>加减分规则</h2></div>
        <div class="rules">
            <div class="rule"><span>按时归还并验收通过</span><b style="color:var(--ok);">+2</b></div>
            <div class="rule"><span>确认后又在取件前取消（爽约）</span><b style="color:var(--danger);">-10</b></div>
            <div class="rule"><span>租借超期</span><b style="color:var(--danger);">-5</b></div>
            <div class="rule"><span>损坏物品且理赔成立</span><b style="color:var(--danger);">-15</b></div>
            <div class="rule"><span>丢失物品且理赔成立</span><b style="color:var(--danger);">-25</b></div>
            <div class="rule"><span>物品与描述不符，申诉成立</span><b style="color:var(--danger);">-10</b></div>
            <div class="rule"><span>通过校园实名认证</span><b style="color:var(--ok);">+5</b></div>
        </div>
        <div class="note tiny muted" style="margin-top:14px; border-top:1px dashed var(--line); padding-top:12px;">
            信用分上限 100 分、下限 0 分。低于 ${minCredit} 分无法下单。
        </div>
    </div>
</div>

<%@ include file="common/foot.jspf" %>
