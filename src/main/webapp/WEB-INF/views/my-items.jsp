<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageTitle" value="我的物品 · 校园易租"/>
<c:set var="navActive" value="my"/>
<%@ include file="common/head.jspf" %>

<div class="panel-head" style="margin-bottom:16px;">
    <div>
        <h1 style="margin:0; font-size:21px;">我的物品</h1>
        <p class="muted tiny" style="margin:2px 0 0;">管理上下架、锁定自己要用到的日期。</p>
    </div>
    <a class="btn btn-primary" href="${ctx}/publish">＋ 发布物品</a>
</div>

<c:if test="${empty items}">
    <div class="card empty">
        <div class="ico">—</div>
        <h3>你还没有发布任何物品</h3>
        <p class="tiny">闲着也是闲着，挂出来还能赚点零花钱。</p>
        <a class="btn btn-primary" href="${ctx}/publish" style="margin-top:14px;">去发布第一件</a>
    </div>
</c:if>

<c:forEach items="${items}" var="it">
    <div class="card panel" style="margin-bottom:14px;">
        <div style="display:flex; gap:16px; align-items:flex-start; flex-wrap:wrap;">
            <c:choose>
                <c:when test="${it.hasPhoto}">
                    <img class="mini-thumb" src="${ctx}/item/photo?id=${it.coverPhotoId}&s=thumb" alt="">
                </c:when>
                <c:otherwise>
                    <div class="mini-thumb monogram-cover"><span class="monogram">${it.initial}</span></div>
                </c:otherwise>
            </c:choose>
            <div style="flex:1; min-width:220px;">
                <div style="display:flex; align-items:center; gap:8px; flex-wrap:wrap;">
                    <a href="${ctx}/item?id=${it.id}" style="font-weight:700; font-size:15px;">
                        <c:out value="${it.title}"/>
                    </a>
                    <span class="badge ${it.statusCss}">${it.statusText}</span>
                </div>
                <div class="tiny muted" style="margin-top:4px;">
                    ${it.category} · ${it.priceText}/天 · 押金 ${it.depositText} · 已租 ${it.rentCount} 次 · 评分 ${it.ratingText}
                </div>
                <div class="tiny muted" style="margin-top:2px;">
                    配件 ${it.accessoryCount} 件 · 最短 ${it.minDays} 天 · 最多提前 ${it.advanceDays} 天预约
                </div>
            </div>
            <div style="display:flex; gap:8px;">
                <a class="btn btn-sm" href="${ctx}/item?id=${it.id}">预览</a>
                <c:if test="${it.onShelf or it.status == 'OFF_SHELF'}">
                    <a class="btn btn-sm" href="${ctx}/publish?id=${it.id}">编辑</a>
                </c:if>
                <form method="post" action="${ctx}/item/toggle" style="margin:0;">
                    <input type="hidden" name="id" value="${it.id}">
                    <button class="btn btn-sm ${it.onShelf ? 'btn-danger' : ''}" type="submit">
                        ${it.onShelf ? '下架' : '重新上架'}
                    </button>
                </form>
                <c:choose>
                    <c:when test="${activeOrders[it.id] > 0}">
                        <button class="btn btn-sm" type="button" disabled title="还有进行中的订单，完成或取消后才能删除">删除</button>
                    </c:when>
                    <c:otherwise>
                        <form method="post" action="${ctx}/item/delete" style="margin:0;"
                              onsubmit="return confirm('确定删除这件物品吗？删除后不会出现在广场和「我的物品」；已完成的历史订单仍保留。');">
                            <input type="hidden" name="id" value="${it.id}">
                            <button class="btn btn-sm" type="submit" style="color:#b3261e; border-color:rgba(179,38,30,.45);">删除</button>
                        </form>
                    </c:otherwise>
                </c:choose>
            </div>
        </div>

        <c:set var="ret" value="${returns[it.id]}"/>
        <c:if test="${ret.hasPrice}">
            <div class="payback">
                <div class="payback-top">
                    <span class="payback-label">回本进度</span>
                    <b class="payback-pct">${ret.percent}%</b>
                    <span class="tiny muted">已回本 ${ret.earnedText} / ${ret.basisLabel} ${ret.purchaseText}<c:if test="${ret.inferred}">（未填买入价，按估值）</c:if></span>
                </div>
                <div class="payback-bar"><i style="width:${ret.percent}%;"></i></div>
                <div class="payback-meta tiny">
                    <span>出租 ${ret.rentedDays} 天</span>
                    <span>出租率 ${ret.occupancyPercent}%</span>
                    <span>月均净收入 ${ret.monthlyNetText}</span>
                    <c:choose>
                        <c:when test="${ret.payback}"><b class="payback-done">已回本</b></c:when>
                        <c:when test="${ret.etaReliable}">
                            <b class="payback-eta">预计 ${ret.etaText} 回本（约 ${ret.monthsLeft} 个月）</b>
                        </c:when>
                        <c:when test="${not empty ret.monthsLeft}"><b class="muted">按当前出租记录，回本周期还很长（超过 5 年）</b></c:when>
                        <c:otherwise><b class="muted">还没产生收入，先租出去一次</b></c:otherwise>
                    </c:choose>
                </div>
            </div>
        </c:if>

        <div style="margin-top:14px; padding-top:14px; border-top:1px dashed var(--line);">
            <div style="font-size:13px; font-weight:650; margin-bottom:8px;">不可租日期（自己要用）</div>
            <form method="post" action="${ctx}/item/block" style="display:flex; gap:8px; flex-wrap:wrap; align-items:center;">
                <input type="hidden" name="id" value="${it.id}">
                <input type="date" name="start" required style="max-width:150px;">
                <span class="muted tiny">至</span>
                <input type="date" name="end" required style="max-width:150px;">
                <input type="text" name="note" placeholder="备注（例如：自己周末用）" style="max-width:220px;">
                <button class="btn btn-sm" type="submit">锁定</button>
            </form>

            <c:set var="bs" value="${blocks[it.id]}"/>
            <c:if test="${not empty bs}">
                <div style="display:flex; gap:8px; flex-wrap:wrap; margin-top:10px;">
                    <c:forEach items="${bs}" var="b">
                        <form method="post" action="${ctx}/item/unblock" style="margin:0;">
                            <input type="hidden" name="id" value="${it.id}">
                            <input type="hidden" name="blockId" value="${b.id}">
                            <button class="btn btn-sm" type="submit"
                                    style="background:#f7f8fc; font-weight:500; font-size:12px;"
                                    title="点击解除锁定">
                                ${b.start} ~ ${b.end}
                                <c:if test="${not empty b.note}">· <c:out value="${b.note}"/></c:if> ×
                            </button>
                        </form>
                    </c:forEach>
                </div>
            </c:if>
        </div>
    </div>
</c:forEach>

<%@ include file="common/foot.jspf" %>
