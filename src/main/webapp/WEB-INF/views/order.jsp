<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageTitle" value="订单 ${order.orderNo} · 校园易租"/>
<c:set var="navActive" value="orders"/>
<%@ include file="common/head.jspf" %>

<c:set var="canHandover" value="${isOwner and order.pendingPickup}"/>
<c:set var="canPickupShot" value="${isRenter and order.pendingPickup}"/>
<c:set var="canReturnShot" value="${isRenter and (order.inUse or order.overdue)}"/>
<c:set var="canReceive" value="${isOwner and order.pendingAccept}"/>

<div class="panel-head" style="margin-bottom:16px;">
    <div style="display:flex; align-items:center; gap:12px; flex-wrap:wrap;">
        <h1 style="margin:0; font-size:20px;"><c:out value="${order.itemTitle}"/></h1>
        <span class="badge ${order.statusCss}">${order.statusText}</span>
        <span class="tiny muted">单号 ${order.orderNo}</span>
    </div>
    <div style="display:flex; gap:8px;">
        <a class="btn btn-sm" href="${ctx}/item?id=${order.itemId}">查看物品</a>
        <a class="btn btn-sm" href="${ctx}/orders">返回列表</a>
    </div>
</div>

<c:if test="${not empty openDispute}">
    <div class="flash flash-warn" style="align-items:flex-start;">
        
        <span>
            租客发起了「与描述不符」申诉：<b><c:out value="${openDispute.reason}"/></b><br>
            <span class="tiny">仲裁期间订单暂停流转。提交于 ${openDispute.createdAt}</span>
        </span>
    </div>
</c:if>

<div class="card panel" style="margin-bottom:16px;">
    <div class="panel-head">
        <h2>交接照片</h2>
        <span class="sub">出手 / 到手 / 交还 / 收回，双方各留一次 · 只可追加，不可删除</span>
    </div>
    <div class="photo-grid">

        <div class="ph-col">
            <div class="ph-head">出手照片<span>主人</span></div>
            <div class="ph-list">
                <c:forEach items="${handoverPhotos}" var="p">
                    <a href="${ctx}/photo?id=${p.id}" target="_blank">
                        <img class="ph-img" src="${ctx}/photo?id=${p.id}&s=thumb" alt="出手照片">
                    </a>
                </c:forEach>
                <c:if test="${empty handoverPhotos}"><div class="ph-empty">未上传</div></c:if>
            </div>
            <c:if test="${canHandover}">
                <form method="post" action="${ctx}/photo/upload" enctype="multipart/form-data" class="ph-form">
                    <input type="hidden" name="id" value="${order.id}">
                    <input type="hidden" name="stage" value="HANDOVER">
                    <input type="file" name="file" accept="image/*" required>
                    <button class="btn btn-sm btn-block" type="submit">上传出手照</button>
                </form>
            </c:if>
        </div>

        <div class="ph-col">
            <div class="ph-head">到手照片<span>租客</span></div>
            <div class="ph-list">
                <c:forEach items="${pickupPhotos}" var="p">
                    <a href="${ctx}/photo?id=${p.id}" target="_blank">
                        <img class="ph-img" src="${ctx}/photo?id=${p.id}&s=thumb" alt="到手照片">
                    </a>
                </c:forEach>
                <c:if test="${empty pickupPhotos}"><div class="ph-empty">未上传</div></c:if>
            </div>
            <c:if test="${canPickupShot}">
                <form method="post" action="${ctx}/photo/upload" enctype="multipart/form-data" class="ph-form">
                    <input type="hidden" name="id" value="${order.id}">
                    <input type="hidden" name="stage" value="PICKUP">
                    <input type="file" name="file" accept="image/*" required>
                    <button class="btn btn-sm btn-block" type="submit">上传到手照</button>
                </form>
            </c:if>
        </div>

        <div class="ph-col">
            <div class="ph-head">交还照片<span>租客</span></div>
            <div class="ph-list">
                <c:forEach items="${returnPhotos}" var="p">
                    <a href="${ctx}/photo?id=${p.id}" target="_blank">
                        <img class="ph-img" src="${ctx}/photo?id=${p.id}&s=thumb" alt="交还照片">
                    </a>
                </c:forEach>
                <c:if test="${empty returnPhotos}"><div class="ph-empty">未上传</div></c:if>
            </div>
            <c:if test="${canReturnShot}">
                <form method="post" action="${ctx}/photo/upload" enctype="multipart/form-data" class="ph-form">
                    <input type="hidden" name="id" value="${order.id}">
                    <input type="hidden" name="stage" value="RETURN">
                    <input type="file" name="file" accept="image/*" required>
                    <button class="btn btn-sm btn-block" type="submit">上传交还照</button>
                </form>
            </c:if>
        </div>

        <div class="ph-col">
            <div class="ph-head">收回照片<span>主人</span></div>
            <div class="ph-list">
                <c:forEach items="${receivePhotos}" var="p">
                    <a href="${ctx}/photo?id=${p.id}" target="_blank">
                        <img class="ph-img" src="${ctx}/photo?id=${p.id}&s=thumb" alt="收回照片">
                    </a>
                </c:forEach>
                <c:if test="${empty receivePhotos}"><div class="ph-empty">未上传</div></c:if>
            </div>
            <c:if test="${canReceive}">
                <form method="post" action="${ctx}/photo/upload" enctype="multipart/form-data" class="ph-form">
                    <input type="hidden" name="id" value="${order.id}">
                    <input type="hidden" name="stage" value="RECEIVE">
                    <input type="file" name="file" accept="image/*" required>
                    <button class="btn btn-sm btn-block" type="submit">上传收回照</button>
                </form>
            </c:if>
        </div>
    </div>

    <div class="tiny muted" style="margin-top:12px;">
        每张照片都记录了上传人、系统时间和 SHA-256 摘要；取件、归还、验收都必须先有对应照片才能进行。
    </div>
</div>

<div class="detail-grid">

    <div>
        <div class="card panel">
            <div class="panel-head"><h2>状态时间线</h2><span class="sub">每一步都留痕</span></div>
            <div class="timeline">
                <c:forEach items="${logs}" var="l">
                    <div class="tl-item done">
                        <div class="tl-title">${l.toStatusText}</div>
                        <div class="tl-note"><c:out value="${l.note}"/> · ${l.actorName}</div>
                        <div class="tl-time">${l.createdAt}</div>
                    </div>
                </c:forEach>
            </div>
        </div>

        <div class="card panel" style="margin-top:16px;">
            <div class="panel-head">
                <h2>本单保证金流水</h2>
                <span class="sub">当前冻结 <b style="color:var(--brand);">${depositBalanceText}</b></span>
            </div>
            <c:choose>
                <c:when test="${empty deposits}">
                    <div class="muted tiny">本单为免押订单，没有冻结保证金。</div>
                </c:when>
                <c:otherwise>
                    <table class="table">
                        <tr><th>类型</th><th>金额</th><th>说明</th><th>时间</th></tr>
                        <c:forEach items="${deposits}" var="d">
                            <tr>
                                <td><span class="badge ${d.typeCss}">${d.typeText}</span></td>
                                <td class="mono">${d.amountText}</td>
                                <td class="tiny muted"><c:out value="${d.note}"/></td>
                                <td class="tiny muted">${d.createdAt}</td>
                            </tr>
                        </c:forEach>
                    </table>
                </c:otherwise>
            </c:choose>
        </div>

        <c:if test="${not empty order.handoverJson}">
            <div class="card panel" style="margin-top:16px;">
                <div class="panel-head"><h2>配件交接</h2><span class="sub">取件时确认的配件</span></div>
                <div class="accessory" style="display:inline-flex;">
                    <c:out value="${order.handoverJson}"/>
                </div>
            </div>
        </c:if>

        <c:if test="${not empty disputes}">
            <div class="card panel" style="margin-top:16px;">
                <div class="panel-head"><h2>「与描述不符」申诉</h2></div>
                <table class="table">
                    <tr><th>状态</th><th>申诉理由</th><th>凭证</th><th>处理结果</th></tr>
                    <c:forEach items="${disputes}" var="d">
                        <tr>
                            <td><span class="badge ${d.statusCss}">${d.statusText}</span></td>
                            <td class="tiny"><c:out value="${d.reason}"/></td>
                            <td class="tiny muted"><c:out value="${d.evidence}"/></td>
                            <td class="tiny muted"><c:out value="${d.resolution}"/></td>
                        </tr>
                    </c:forEach>
                </table>
            </div>
        </c:if>

        <c:if test="${not empty claims}">
            <div class="card panel" style="margin-top:16px;">
                <div class="panel-head"><h2>理赔记录</h2><span class="sub">损坏按冻结额扣，丢失按折旧价赔</span></div>
                <table class="table">
                    <tr><th>类型</th><th>主张金额</th><th>说明</th><th>状态</th><th>实扣</th></tr>
                    <c:forEach items="${claims}" var="c">
                        <tr>
                            <td><span class="badge ${c.typeCss}">${c.typeText}</span></td>
                            <td class="mono">${c.amountText}</td>
                            <td class="tiny"><c:out value="${c.reason}"/></td>
                            <td><span class="badge ${c.statusCss}">${c.statusText}</span></td>
                            <td class="mono tiny">${c.recoveredText}</td>
                        </tr>
                    </c:forEach>
                </table>
            </div>
        </c:if>

        <c:if test="${not empty debts}">
            <div class="card panel" style="margin-top:16px; border-color:#f7d2cf;">
                <div class="panel-head">
                    <h2 style="color:var(--danger);">追偿记录</h2>
                    <span class="sub">赔偿超过冻结保证金的部分</span>
                </div>
                <table class="table">
                    <tr><th>金额</th><th>说明</th><th>状态</th><th>操作</th></tr>
                    <c:forEach items="${debts}" var="b">
                        <tr>
                            <td class="mono" style="font-weight:700; color:var(--danger);">${b.amountText}</td>
                            <td class="tiny muted"><c:out value="${b.note}"/></td>
                            <td><span class="badge ${b.statusCss}">${b.statusText}</span></td>
                            <td>
                                <c:if test="${b.open and isRenter}">
                                    <form method="post" action="${ctx}/order/debt" style="display:flex; gap:6px; margin:0;">
                                        <input type="hidden" name="id" value="${order.id}">
                                        <input type="hidden" name="debtId" value="${b.id}">
                                        <input type="text" name="txn" placeholder="补缴单号" style="width:130px; padding:5px 8px; font-size:12px;">
                                        <button class="btn btn-sm btn-danger" type="submit">我已补缴</button>
                                    </form>
                                </c:if>
                            </td>
                        </tr>
                    </c:forEach>
                </table>
            </div>
        </c:if>

        <c:if test="${canReview}">
            <div class="card panel" style="margin-top:16px;">
                <div class="panel-head"><h2>评价${reviewAs}</h2><span class="sub">双向评价会展示给其他人</span></div>
                <form method="post" action="${ctx}/order/review">
                    <input type="hidden" name="id" value="${order.id}">
                    <div style="display:flex; gap:10px; align-items:flex-end;">
                        <label class="field" style="width:130px; margin-bottom:0;">
                            <span>评分</span>
                            <select name="rating">
                                <option value="5">5 星 · 非常好</option>
                                <option value="4">4 星 · 不错</option>
                                <option value="3">3 星 · 一般</option>
                                <option value="2">2 星 · 较差</option>
                                <option value="1">1 星 · 很差</option>
                            </select>
                        </label>
                        <label class="field" style="flex:1; margin-bottom:0;">
                            <span>评价内容</span>
                            <input type="text" name="comment" maxlength="200" placeholder="说说你的体验">
                        </label>
                        <button class="btn btn-primary" type="submit">提交评价</button>
                    </div>
                </form>
            </div>
        </c:if>
    </div>

    <aside>
        <div class="card panel">
            <div class="panel-head"><h2>订单信息</h2></div>
            <div class="fee"><span>租期</span><span>${order.rangeText}</span></div>
            <div class="fee"><span>天数</span><span>${order.days} 天</span></div>
            <div class="fee"><span>租金</span><span>${order.rentText}</span></div>
            <div class="fee"><span>本单冻结保证金</span>
                <span>${order.depositFrozen == 0 ? '¥0（授信全额抵扣）' : order.depositText}</span>
            </div>
            <c:if test="${order.creditUsedCents > 0}">
                <div class="fee"><span>授信抵扣</span><span>${order.creditUsedText}</span></div>
            </c:if>
            <div class="fee total"><span>合计</span><b>${order.totalText}</b></div>

            <div style="margin-top:12px; padding-top:12px; border-top:1px dashed var(--line);">
                <div class="fee"><span>我的可用余额</span>
                    <span>${empty account ? '—' : account.availableText}</span>
                </div>
                <div class="fee"><span>我的冻结中</span>
                    <span>${empty account ? '—' : account.frozenText}</span>
                </div>
                <div class="fee"><span>租客</span><span>${order.renterName}（信用 ${order.renterCredit}）</span></div>
                <div class="fee"><span>主人</span><span>${order.ownerName}</span></div>
                <div class="fee"><span>物品估值</span><span>${item.valueText}</span></div>
                <div class="fee"><span>折旧后价值</span><span>${item.depreciatedText}</span></div>
            </div>
        </div>

        <div class="card panel" style="margin-top:16px;">
            <div class="panel-head"><h2>可执行操作</h2></div>

            <c:if test="${isRenter and order.pendingOwner}">
                <form method="post" action="${ctx}/order/action">
                    <input type="hidden" name="id" value="${order.id}">
                    <input type="hidden" name="action" value="cancel">
                    <button class="btn btn-block" type="submit">撤回租借申请</button>
                </form>
                <div class="tiny muted" style="margin-top:8px;">撤回后冻结的保证金会立即解冻。</div>
            </c:if>

            <c:if test="${isOwner and order.pendingOwner}">
                <form method="post" action="${ctx}/order/action" style="margin-bottom:10px;">
                    <input type="hidden" name="id" value="${order.id}">
                    <input type="hidden" name="action" value="confirm">
                    <button class="btn btn-primary btn-block" type="submit">确认出租</button>
                </form>
                <form method="post" action="${ctx}/order/action">
                    <input type="hidden" name="id" value="${order.id}">
                    <input type="hidden" name="action" value="reject">
                    <input type="text" name="reason" placeholder="拒绝原因（可选）" style="margin-bottom:8px;">
                    <button class="btn btn-block" type="submit">拒绝这次租借</button>
                </form>
            </c:if>

            <c:if test="${isRenter and order.pendingPickup}">
                <form method="post" action="${ctx}/order/action">
                    <input type="hidden" name="id" value="${order.id}">
                    <input type="hidden" name="action" value="pickup">
                    <div class="tiny muted" style="margin-bottom:8px;">逐项确认收到的配件：</div>
                    <c:forEach items="${accessories}" var="a">
                        <label style="display:flex; align-items:center; gap:8px; padding:6px 0; font-size:13px;">
                            <input type="checkbox" name="acc" value="${a.name}" checked style="width:auto;">
                            <c:out value="${a.name}"/>
                            <span class="tiny muted" style="margin-left:auto;">缺件赔 ${a.penaltyText}</span>
                        </label>
                    </c:forEach>
                    <button class="btn btn-primary btn-block" type="submit" style="margin-top:10px;">确认取件</button>
                </form>
                <div class="tiny" style="margin-top:8px; color:var(--warn);">
                    需先上传「到手照片」，并且主人已上传「出手照片」，才能确认取件。
                </div>
                <form method="post" action="${ctx}/order/action" style="margin-top:8px;">
                    <input type="hidden" name="id" value="${order.id}">
                    <input type="hidden" name="action" value="cancel">
                    <button class="btn btn-block btn-sm" type="submit"
                            onclick="return confirm('取件前取消会扣 10 信用分，确定吗？');">取件前取消</button>
                </form>
            </c:if>

            <c:if test="${isRenter and (order.inUse or order.overdue)}">
                <form method="post" action="${ctx}/order/action">
                    <input type="hidden" name="id" value="${order.id}">
                    <input type="hidden" name="action" value="return">
                    <button class="btn btn-primary btn-block" type="submit">我已归还，通知主人验收</button>
                </form>
                <div class="tiny" style="margin-top:8px; color:var(--warn);">归还前请先上传「交还照片」。</div>
            </c:if>

            <c:if test="${isOwner and order.pendingAccept}">
                <form method="post" action="${ctx}/order/action" style="margin-bottom:10px;">
                    <input type="hidden" name="id" value="${order.id}">
                    <input type="hidden" name="action" value="accept">
                    <button class="btn btn-primary btn-block" type="submit">验收通过，解冻保证金</button>
                </form>
                <div class="tiny" style="margin-top:-4px; margin-bottom:10px; color:var(--warn);">
                    验收前请先上传「收回照片」，这是解冻保证金和发起理赔的依据。
                </div>
                <details>
                    <summary class="tiny" style="cursor:pointer; color:var(--danger);">物品损坏或丢失？发起理赔</summary>
                    <form method="post" action="${ctx}/order/claim" style="margin-top:10px;">
                        <input type="hidden" name="id" value="${order.id}">
                        <label class="field">
                            <span>情况类型</span>
                            <select name="type">
                                <option value="DAMAGE">损坏（最多扣冻结额 ${order.depositFrozen == 0 ? '—' : order.depositText}）</option>
                                <option value="LOST">丢失（按折旧价 ${item.depreciatedText} 赔）</option>
                            </select>
                        </label>
                        <label class="field">
                            <span>主张赔偿（元）</span>
                            <input type="number" name="amount" min="0.01" step="0.01" required>
                        </label>
                        <label class="field">
                            <span>情况说明</span>
                            <input type="text" name="reason" required placeholder="例如：镜头有明显划痕 / 整机遗失">
                        </label>
                        <button class="btn btn-danger btn-block" type="submit">提交理赔，交管理员仲裁</button>
                    </form>
                </details>
            </c:if>

            <c:if test="${isRenter and (order.pendingPickup or order.inUse or order.overdue) and empty openDispute}">
                <details style="margin-top:12px;">
                    <summary class="tiny" style="cursor:pointer; color:var(--warn);">东西和描述不一样？发起申诉</summary>
                    <form method="post" action="${ctx}/order/dispute" style="margin-top:10px;">
                        <input type="hidden" name="id" value="${order.id}">
                        <label class="field">
                            <span>哪里不符</span>
                            <textarea name="reason" required placeholder="例如：描述说功能完好，实际镜头有霉斑，无法对焦。"></textarea>
                        </label>
                        <label class="field">
                            <span>凭证说明 <span class="hint">可配合到手照片</span></span>
                            <input type="text" name="evidence" placeholder="例如：到手照片第 2 张、现场录音 1 段">
                        </label>
                        <button class="btn btn-block" type="submit">提交申诉，等管理员仲裁</button>
                    </form>
                </details>
            </c:if>

            <c:if test="${order.completed or order.cancelled}">
                <div class="tiny muted">该订单已结束，没有待办操作。</div>
            </c:if>
            <c:if test="${order.claiming}">
                <div class="tiny muted">理赔中，等待管理员仲裁，保证金暂时冻结。</div>
            </c:if>
        </div>
    </aside>
</div>

<%@ include file="common/foot.jspf" %>
