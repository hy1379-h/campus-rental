<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageTitle" value="我的租借 · 校园易租"/>
<c:set var="navActive" value="orders"/>
<%@ include file="common/head.jspf" %>

<div class="panel-head" style="margin-bottom:16px;">
    <div>
        <h1 style="margin:0; font-size:21px;">我的租借</h1>
        <p class="muted tiny" style="margin:2px 0 0;">下单后档期会被锁住，主人确认后即可面交取件。</p>
    </div>
</div>

<div class="filters" style="margin-top:0;">
    <a class="chip ${tab == 'renter' ? 'active' : ''}" href="${ctx}/orders?tab=renter">我租的 · ${renterCount}</a>
    <a class="chip ${tab == 'owner' ? 'active' : ''}" href="${ctx}/orders?tab=owner">我出租的 · ${ownerCount}</a>
</div>

<c:set var="list" value="${tab == 'owner' ? asOwner : asRenter}"/>

<c:if test="${empty list}">
    <div class="card empty">
        <div class="ico">—</div>
        <h3>${tab == 'owner' ? '还没有人租你的东西' : '你还没有租过东西'}</h3>
        <p class="tiny">${tab == 'owner' ? '去把闲置发布出来，等第一位租客。' : '去物品广场看看，毕业照的相机、答辩的正装都能租。'}</p>
        <c:set var="emptyLink" value="${tab == 'owner' ? '/publish' : '/items'}"/>
        <a class="btn btn-primary" href="${ctx}${emptyLink}" style="margin-top:14px;">
            ${tab == 'owner' ? '发布物品' : '去逛逛'}
        </a>
    </div>
</c:if>

<c:forEach items="${list}" var="o">
    <a class="card panel" href="${ctx}/order?id=${o.id}"
       style="display:block; margin-bottom:12px; transition:.15s;"
       onmouseover="this.style.boxShadow='var(--shadow)'" onmouseout="this.style.boxShadow='var(--shadow-sm)'">
        <div style="display:flex; gap:14px; align-items:center; flex-wrap:wrap;">
            <c:choose>
                <c:when test="${o.hasItemPhoto}">
                    <img class="order-thumb" src="${ctx}/item/photo?id=${o.itemCoverPhotoId}&s=thumb"
                         alt="<c:out value='${o.itemTitle}'/>">
                </c:when>
                <c:otherwise>
                    <div class="order-thumb monogram-cover"><span class="monogram">${o.itemTitle.substring(0,1)}</span></div>
                </c:otherwise>
            </c:choose>
            <div style="flex:1; min-width:240px;">
                <div style="display:flex; align-items:center; gap:8px; flex-wrap:wrap;">
                    <span style="font-weight:700; font-size:14.5px;"><c:out value="${o.itemTitle}"/></span>
                    <span class="badge ${o.statusCss}">${o.statusText}</span>
                </div>
                <div class="tiny muted" style="margin-top:3px;">
                    ${o.rangeText} · ${o.days} 天 · 单号 ${o.orderNo}
                </div>
                <div class="tiny muted" style="margin-top:1px;">
                    <c:choose>
                        <c:when test="${tab == 'owner'}">租客 ${o.renterName}（信用 ${o.renterCredit}）</c:when>
                        <c:otherwise>主人 ${o.ownerName}</c:otherwise>
                    </c:choose>
                </div>
            </div>
            <div style="text-align:right;">
                <div style="font-weight:750; font-size:16px;">${o.rentText}</div>
                <div class="tiny muted">押金 ${o.depositText}</div>
            </div>
            <span class="btn btn-sm">详情 →</span>
        </div>
    </a>
</c:forEach>

<%@ include file="common/foot.jspf" %>
