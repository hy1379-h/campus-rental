<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageTitle" value="纠纷仲裁 · 校园易租"/>
<c:set var="navActive" value="admin"/>
<%@ include file="common/head.jspf" %>

<div class="panel-head" style="margin-bottom:16px;">
    <div>
        <h1 style="margin:0; font-size:21px;">纠纷仲裁</h1>
        <p class="muted tiny" style="margin:2px 0 0;">两类纠纷：租客告「与描述不符」，主人告「损坏 / 丢失」。都要有单据才能动押金。</p>
    </div>
    <a class="btn btn-sm" href="${ctx}/admin/dashboard">← 返回看板</a>
</div>

<h2 class="section-title">一、与描述不符（租客发起，待仲裁 ${openDisputes} 条）</h2>

<c:if test="${empty disputes}">
    <div class="card empty" style="padding:34px;">
        <div class="ico">—</div>
        <div class="tiny">目前没有租客申诉。</div>
    </div>
</c:if>

<c:forEach items="${disputes}" var="d">
    <div class="card panel" style="margin-bottom:12px;">
        <div style="display:flex; justify-content:space-between; gap:14px; flex-wrap:wrap; align-items:flex-start;">
            <div style="flex:1; min-width:280px;">
                <div style="display:flex; align-items:center; gap:9px; flex-wrap:wrap;">
                    <span class="badge ${d.statusCss}">${d.statusText}</span>
                    <span style="font-weight:700;">单号 ${d.orderNo}</span>
                    <a href="${ctx}/order?id=${d.orderId}" class="tiny" style="color:var(--brand);">查看订单</a>
                </div>
                <div class="tiny muted" style="margin-top:5px;">
                    物品：<c:out value="${d.itemTitle}"/> · 申诉人：${d.renterName} · 提交于 ${d.createdAt}
                </div>
                <div style="margin-top:8px; font-size:13px;">
                    <b>申诉理由：</b><c:out value="${d.reason}"/>
                </div>
                <c:if test="${not empty d.evidence}">
                    <div class="tiny muted" style="margin-top:4px;">凭证说明：<c:out value="${d.evidence}"/></div>
                </c:if>

                <c:set var="pm" value="${photoMap[d.orderId]}"/>
                <div class="proof">
                    <div class="proof-col key">
                        <div class="proof-label">出手照 · 主人</div>
                        <div class="proof-imgs">
                            <c:forEach items="${pm['HANDOVER']}" var="p"><a href="${ctx}/photo?id=${p.id}" target="_blank"><img class="proof-img" src="${ctx}/photo?id=${p.id}&s=thumb" alt=""></a></c:forEach>
                            <c:if test="${empty pm['HANDOVER']}"><span class="proof-none">无</span></c:if>
                        </div>
                    </div>
                    <div class="proof-col key">
                        <div class="proof-label">到手照 · 租客</div>
                        <div class="proof-imgs">
                            <c:forEach items="${pm['PICKUP']}" var="p"><a href="${ctx}/photo?id=${p.id}" target="_blank"><img class="proof-img" src="${ctx}/photo?id=${p.id}&s=thumb" alt=""></a></c:forEach>
                            <c:if test="${empty pm['PICKUP']}"><span class="proof-none">无</span></c:if>
                        </div>
                    </div>
                    <div class="proof-col">
                        <div class="proof-label">交还照 · 租客</div>
                        <div class="proof-imgs">
                            <c:forEach items="${pm['RETURN']}" var="p"><a href="${ctx}/photo?id=${p.id}" target="_blank"><img class="proof-img" src="${ctx}/photo?id=${p.id}&s=thumb" alt=""></a></c:forEach>
                            <c:if test="${empty pm['RETURN']}"><span class="proof-none">无</span></c:if>
                        </div>
                    </div>
                    <div class="proof-col">
                        <div class="proof-label">收回照 · 主人</div>
                        <div class="proof-imgs">
                            <c:forEach items="${pm['RECEIVE']}" var="p"><a href="${ctx}/photo?id=${p.id}" target="_blank"><img class="proof-img" src="${ctx}/photo?id=${p.id}&s=thumb" alt=""></a></c:forEach>
                            <c:if test="${empty pm['RECEIVE']}"><span class="proof-none">无</span></c:if>
                        </div>
                    </div>
                </div>
                <c:if test="${not empty d.resolution}">
                    <div class="tiny" style="margin-top:6px; color:var(--ink-2);">处理结果：<c:out value="${d.resolution}"/></div>
                </c:if>
            </div>

            <c:if test="${d.open}">
                <form method="post" action="${ctx}/admin/dispute/resolve"
                      style="display:flex; gap:8px; align-items:flex-end; flex-wrap:wrap;">
                    <input type="hidden" name="disputeId" value="${d.id}">
                    <input type="hidden" name="back" value="/admin/claims">
                    <label class="field" style="margin:0; width:220px;">
                        <span>仲裁说明</span>
                        <input type="text" name="note" placeholder="例如：照片可证实裂纹，判定成立">
                    </label>
                    <button class="btn btn-danger btn-sm" type="submit" name="decision" value="uphold">申诉成立</button>
                    <button class="btn btn-sm" type="submit" name="decision" value="reject">驳回申诉</button>
                </form>
            </c:if>
        </div>
    </div>
</c:forEach>

<h2 class="section-title">二、物品损坏 / 丢失（主人发起，待处理 ${openClaims} 条）</h2>

<c:if test="${empty claims}">
    <div class="card empty" style="padding:34px;">
        <div class="ico">—</div>
        <div class="tiny">目前没有理赔单。</div>
    </div>
</c:if>

<c:forEach items="${claims}" var="c">
    <div class="card panel" style="margin-bottom:12px;">
        <div style="display:flex; justify-content:space-between; gap:14px; flex-wrap:wrap; align-items:flex-start;">
            <div style="flex:1; min-width:280px;">
                <div style="display:flex; align-items:center; gap:9px; flex-wrap:wrap;">
                    <span class="badge ${c.typeCss}">${c.typeText}</span>
                    <span class="badge ${c.statusCss}">${c.statusText}</span>
                    <span style="font-weight:700;">单号 ${c.orderNo}</span>
                    <a href="${ctx}/order?id=${c.orderId}" class="tiny" style="color:var(--brand);">查看订单</a>
                </div>
                <div class="tiny muted" style="margin-top:5px;">
                    物品：<c:out value="${c.itemTitle}"/> · 主张人：${c.claimantName} · 提交于 ${c.createdAt}
                </div>
                <div style="margin-top:8px; font-size:13px;">
                    主张赔偿 <b style="color:var(--danger); font-size:15px;">${c.amountText}</b>
                    <span class="muted tiny">—— <c:out value="${c.reason}"/></span>
                </div>
                <c:if test="${c.status != 'OPEN'}">
                    <div class="tiny muted" style="margin-top:6px;">
                        从押金实际扣除 ${c.recoveredText}
                        <c:if test="${not empty c.resolution}">；<c:out value="${c.resolution}"/></c:if>
                    </div>
                </c:if>

                <c:set var="pm" value="${photoMap[c.orderId]}"/>
                <div class="proof">
                    <div class="proof-col">
                        <div class="proof-label">出手照 · 主人</div>
                        <div class="proof-imgs">
                            <c:forEach items="${pm['HANDOVER']}" var="p"><a href="${ctx}/photo?id=${p.id}" target="_blank"><img class="proof-img" src="${ctx}/photo?id=${p.id}&s=thumb" alt=""></a></c:forEach>
                            <c:if test="${empty pm['HANDOVER']}"><span class="proof-none">无</span></c:if>
                        </div>
                    </div>
                    <div class="proof-col">
                        <div class="proof-label">到手照 · 租客</div>
                        <div class="proof-imgs">
                            <c:forEach items="${pm['PICKUP']}" var="p"><a href="${ctx}/photo?id=${p.id}" target="_blank"><img class="proof-img" src="${ctx}/photo?id=${p.id}&s=thumb" alt=""></a></c:forEach>
                            <c:if test="${empty pm['PICKUP']}"><span class="proof-none">无</span></c:if>
                        </div>
                    </div>
                    <div class="proof-col key">
                        <div class="proof-label">交还照 · 租客</div>
                        <div class="proof-imgs">
                            <c:forEach items="${pm['RETURN']}" var="p"><a href="${ctx}/photo?id=${p.id}" target="_blank"><img class="proof-img" src="${ctx}/photo?id=${p.id}&s=thumb" alt=""></a></c:forEach>
                            <c:if test="${empty pm['RETURN']}"><span class="proof-none">无</span></c:if>
                        </div>
                    </div>
                    <div class="proof-col key">
                        <div class="proof-label">收回照 · 主人</div>
                        <div class="proof-imgs">
                            <c:forEach items="${pm['RECEIVE']}" var="p"><a href="${ctx}/photo?id=${p.id}" target="_blank"><img class="proof-img" src="${ctx}/photo?id=${p.id}&s=thumb" alt=""></a></c:forEach>
                            <c:if test="${empty pm['RECEIVE']}"><span class="proof-none">无</span></c:if>
                        </div>
                    </div>
                </div>
            </div>

            <c:if test="${c.open}">
                <form method="post" action="${ctx}/admin/claim/resolve"
                      style="display:flex; gap:8px; align-items:flex-end; flex-wrap:wrap;">
                    <input type="hidden" name="claimId" value="${c.id}">
                    <input type="hidden" name="back" value="/admin/claims">
                    <label class="field" style="margin:0; width:220px;">
                        <span>仲裁说明</span>
                        <input type="text" name="note" placeholder="例如：按维修报价扣 200 元">
                    </label>
                    <button class="btn btn-danger btn-sm" type="submit" name="decision" value="approve">裁定赔付</button>
                    <button class="btn btn-sm" type="submit" name="decision" value="reject">驳回</button>
                </form>
            </c:if>
        </div>
    </div>
</c:forEach>

<h2 class="section-title">三、待补缴追偿（赔偿超过押金的部分）</h2>

<c:if test="${empty debts}">
    <div class="card empty" style="padding:30px;">
        <div class="ico">—</div>
        <div class="tiny">没有待补缴的欠款。</div>
    </div>
</c:if>

<c:if test="${not empty debts}">
    <div class="card panel">
        <table class="table">
            <tr><th>订单</th><th>欠款人</th><th>金额</th><th>说明</th><th>状态</th></tr>
            <c:forEach items="${debts}" var="b">
                <tr>
                    <td class="tiny mono">${b.orderNo}</td>
                    <td class="tiny">${b.userName}</td>
                    <td class="mono" style="font-weight:700; color:var(--danger);">${b.amountText}</td>
                    <td class="tiny muted"><c:out value="${b.note}"/></td>
                    <td><span class="badge ${b.statusCss}">${b.statusText}</span></td>
                </tr>
            </c:forEach>
        </table>
    </div>
</c:if>

<%@ include file="common/foot.jspf" %>
