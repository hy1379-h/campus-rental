<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageTitle" value="${item.title} · 校园易租"/>
<c:set var="navActive" value="items"/>
<%@ include file="common/head.jspf" %>

<div class="detail-grid">

    <div>
        <c:set var="has3d" value="${item.hasModel3d}"/>
        <c:set var="modelBadge" value="${item.modelReady ? '实拍重建 · 3D' : (item.modelGenerating ? '3D · 生成中' : '3D · 示意')}"/>
        <c:set var="modelFoot" value="${item.modelReady ? '由上传的实拍照片重建 · ≥4 个视角优先多视角 AI 重建（Hunyuan3D-2mv），失败自动回退轮廓重建；<4 张走单图重建；细节以实拍照片为准' : (item.modelGenerating ? '正在用上传的实拍照片重建 3D 模型，完成后本页自动刷新' : '按品类生成的 3D 示意模型，细节以实拍照片为准')}"/>
        <div class="card media-card">
            <c:if test="${has3d}">
                <div class="media-tabs" id="mediaTabs">
                    <button type="button" class="media-tab active" data-tab="photo">实拍照片 <span>${item.photoCount}</span></button>
                    <button type="button" class="media-tab" data-tab="model">3D 预览<c:if test="${item.modelGenerating}"> <span>生成中…</span></c:if></button>
                </div>
                <div class="media-pane" id="paneModel" hidden>
                    <c:choose>
                        <c:when test="${item.modelGenerating}">
                            <div class="stage3d model-generating" data-badge="${modelBadge}">
                                <div class="model-wait">
                                    <div class="ring"></div>
                                    <b>正在用实拍图重建 3D 模型…</b>
                                    <span>按 ①正面 ②背面 ③左侧 ④右侧（+⑤顶部 ⑥底面）上传：≥4 张优先多视角 AI 重建（约 2–3 分钟；首次加载模型稍慢），失败自动回退轮廓重建；&lt;4 张走单图重建（可能 1–3 分钟）<br>完成后本页会自动刷新，无需手动操作</span>
                                </div>
                            </div>
                        </c:when>
                        <c:otherwise>
                            <div class="stage3d" id="stage3d" data-badge="${modelBadge}"
                                 data-title="<c:out value='${item.title}'/>"
                                 data-category="<c:out value='${item.category}'/>"
                                 <c:if test="${item.modelReady}">data-model-url="${ctx}/item/model3d?id=${item.id}"</c:if>></div>
                        </c:otherwise>
                    </c:choose>
                    <div class="stage3d-bar">
                        <span class="stage3d-hint">${item.modelGenerating ? '生成完成后页面会自动刷新' : '拖动旋转 · 滚轮缩放'}</span>
                        <c:if test="${!item.modelGenerating}">
                            <div class="stage3d-controls">
                                <button type="button" id="m3dAuto">暂停旋转</button>
                                <button type="button" id="m3dReset">重置视角</button>
                            </div>
                        </c:if>
                    </div>
                    <div class="stage3d-foot">${modelFoot}</div>
                </div>
            </c:if>

            <div class="media-pane" id="panePhoto">
                <c:choose>
                    <c:when test="${not empty itemPhotos}">
                        <div class="viewer" id="viewer">
                            <div class="viewer-stage">
                                <c:forEach items="${itemPhotos}" var="p" varStatus="st">
                                    <c:set var="ang" value=""/>
                                    <c:choose>
                                        <c:when test="${p.sortNo == 0}"><c:set var="ang" value="① 正面"/></c:when>
                                        <c:when test="${p.sortNo == 1}"><c:set var="ang" value="② 背面"/></c:when>
                                        <c:when test="${p.sortNo == 2}"><c:set var="ang" value="③ 左侧"/></c:when>
                                        <c:when test="${p.sortNo == 3}"><c:set var="ang" value="④ 右侧"/></c:when>
                                        <c:when test="${p.sortNo == 4}"><c:set var="ang" value="⑤ 顶部"/></c:when>
                                        <c:when test="${p.sortNo == 5}"><c:set var="ang" value="⑥ 底面"/></c:when>
                                        <c:when test="${p.sortNo == 6}"><c:set var="ang" value="⑦ 细节 1"/></c:when>
                                        <c:when test="${p.sortNo == 7}"><c:set var="ang" value="⑧ 细节 2"/></c:when>
                                        <c:otherwise><c:set var="ang" value="实拍图"/></c:otherwise>
                                    </c:choose>
                                    <img class="viewer-frame ${st.first ? 'on' : ''}" data-i="${st.index}"
                                         data-angle="${item.modelDemo ? '' : ang}"
                                         src="${ctx}/item/photo?id=${p.id}" alt="实拍图 ${st.index + 1}">
                                </c:forEach>
                                <span class="viewer-angle" id="viewerAngle" hidden></span>
                                <c:if test="${itemPhotos.size() > 1}">
                                    <div class="viewer-hint">← 拖动旋转，查看各角度 →</div>
                                    <button type="button" class="viewer-nav prev" data-dir="-1">‹</button>
                                    <button type="button" class="viewer-nav next" data-dir="1">›</button>
                                </c:if>
                            </div>
                            <div class="viewer-dots">
                                <c:forEach items="${itemPhotos}" var="p" varStatus="st">
                                    <span class="dot ${st.first ? 'on' : ''}" data-i="${st.index}"></span>
                                </c:forEach>
                            </div>
                            <div class="viewer-foot">
                                已上传 ${itemPhotos.size()} 个角度实拍 · 双击大图或点缩略图放大查看
                            </div>
                        </div>
                        <div class="thumb-row">
                            <c:forEach items="${itemPhotos}" var="p" varStatus="st">
                                <c:set var="ang" value=""/>
                                <c:choose>
                                    <c:when test="${p.sortNo == 0}"><c:set var="ang" value="① 正面"/></c:when>
                                    <c:when test="${p.sortNo == 1}"><c:set var="ang" value="② 背面"/></c:when>
                                    <c:when test="${p.sortNo == 2}"><c:set var="ang" value="③ 左侧"/></c:when>
                                    <c:when test="${p.sortNo == 3}"><c:set var="ang" value="④ 右侧"/></c:when>
                                    <c:when test="${p.sortNo == 4}"><c:set var="ang" value="⑤ 顶部"/></c:when>
                                    <c:when test="${p.sortNo == 5}"><c:set var="ang" value="⑥ 底面"/></c:when>
                                    <c:when test="${p.sortNo == 6}"><c:set var="ang" value="⑦ 细节 1"/></c:when>
                                    <c:when test="${p.sortNo == 7}"><c:set var="ang" value="⑧ 细节 2"/></c:when>
                                    <c:otherwise><c:set var="ang" value="实拍图"/></c:otherwise>
                                </c:choose>
                                <a href="${ctx}/item/photo?id=${p.id}" class="thumb-link" data-i="${st.index}"
                                   title="点开看大图（当前窗口）" aria-label="放大查看实拍图 ${st.index + 1}">
                                    <img class="thumb" src="${ctx}/item/photo?id=${p.id}&s=thumb" alt="实拍图 ${st.index + 1}">
                                    <c:if test="${!item.modelDemo}"><span class="thumb-tag">${ang}</span></c:if>
                                </a>
                            </c:forEach>
                        </div>
                        <c:if test="${!item.modelDemo}">
                        <div class="angle-status" aria-label="已上传角度">
                            <c:forEach begin="0" end="7" var="slot">
                                <c:set var="filled" value="false"/>
                                <c:forEach items="${itemPhotos}" var="pp">
                                    <c:if test="${pp.sortNo == slot}"><c:set var="filled" value="true"/></c:if>
                                </c:forEach>
                                <c:choose>
                                    <c:when test="${slot == 0}"><c:set var="slotLabel" value="① 正面"/></c:when>
                                    <c:when test="${slot == 1}"><c:set var="slotLabel" value="② 背面"/></c:when>
                                    <c:when test="${slot == 2}"><c:set var="slotLabel" value="③ 左侧"/></c:when>
                                    <c:when test="${slot == 3}"><c:set var="slotLabel" value="④ 右侧"/></c:when>
                                    <c:when test="${slot == 4}"><c:set var="slotLabel" value="⑤ 顶部"/></c:when>
                                    <c:when test="${slot == 5}"><c:set var="slotLabel" value="⑥ 底面"/></c:when>
                                    <c:when test="${slot == 6}"><c:set var="slotLabel" value="⑦ 细节 1"/></c:when>
                                    <c:otherwise><c:set var="slotLabel" value="⑧ 细节 2"/></c:otherwise>
                                </c:choose>
                                <span class="angle-pill ${filled ? 'ok' : (slot lt 4 ? 'miss' : 'opt')}">${slotLabel}${filled ? ' ✓' : ' 未传'}</span>
                            </c:forEach>
                        </div>
                        <div class="tiny muted" style="margin-top:6px; padding:0 2px;">
                            多视角 3D 需要 ①正面、②背面、③左侧、④右侧 四张齐全；⑤顶部、⑥底面用于补全/贴图，⑦⑧ 可选。
                        </div>
                        </c:if>
                    </c:when>
                    <c:otherwise>
                        <div class="gallery monogram-cover"><span class="monogram">${item.initial}</span></div>
                    </c:otherwise>
                </c:choose>
            </div>
            <div class="item-head">
                <h1><c:out value="${item.title}"/></h1>
                <div class="meta">
                    <span class="badge ${item.statusCss}">${item.statusText}</span>
                    <span><c:out value="${item.category}"/></span>
                    <span>·</span>
                    <span>评分 ${item.ratingText}</span>
                    <span>·</span>
                    <span>已租 ${item.rentCount} 次</span>
                </div>
            </div>
            <div class="owner-box">
                <div class="avatar"><c:out value="${item.ownerName.substring(0,1)}"/></div>
                <div>
                    <div style="font-weight:650;"><c:out value="${item.ownerName}"/></div>
                    <div class="tiny muted">主人信用 ${item.ownerCredit} 分 · 校园实名认证</div>
                </div>
            </div>
            <c:if test="${isOwner}">
                <div style="padding:0 22px 16px;">
                    <form method="post" action="${ctx}/item/photo" enctype="multipart/form-data"
                          style="display:flex; gap:8px; align-items:center; flex-wrap:wrap;">
                        <input type="hidden" name="id" value="${item.id}">
                        <input type="file" name="file" accept="image/*" required style="max-width:250px; font-size:12px;">
                        <button class="btn btn-sm" type="submit">上传实拍图</button>
                        <span class="tiny muted">已上传 ${item.photoCount} 张；补传会按 ①→⑧ 自动放进第一个空角度，单张≤5MB</span>
                    </form>
                </div>
            </c:if>
        </div>

        <c:if test="${isOwner && !has3d}">
            <div class="model-cta">
                <div>
                    <b>${item.modelFailed ? '上次 3D 重建没有成功' : '为这件物品生成 3D 展示（可选）'}</b>
                    <span class="hint">
                        <c:choose>
                            <c:when test="${item.modelFailed}">可能是照片主体不够清晰、视角之间差异太大，或本机推理服务暂不可用；按 正面/背面/左侧/右侧 的顺序上传更清楚的照片后重试。</c:when>
                            <c:otherwise>按 ①正面 ②背面 ③左侧 ④右侧（可选 ⑤顶部 ⑥底面）上传至少 4 张，优先用多视角 AI 重建 3D（约 2–3 分钟；失败自动回退轮廓重建）；少于 4 张用第 1 张单图重建。不生成也不影响物品展示。</c:otherwise>
                        </c:choose>
                    </span>
                </div>
                <c:choose>
                    <c:when test="${not empty itemPhotos}">
                        <form method="post" action="${ctx}/item/model3d/generate">
                            <input type="hidden" name="id" value="${item.id}">
                            <button class="btn btn-sm" type="submit">${item.modelFailed ? '重新生成 3D' : '生成 3D 展示'}</button>
                        </form>
                    </c:when>
                    <c:otherwise><span class="tiny muted">先上传实拍照片</span></c:otherwise>
                </c:choose>
            </div>
        </c:if>

        <div class="card panel" style="margin-top:16px;">
            <div class="panel-head"><h2>物品说明</h2></div>
            <p class="muted" style="margin:0; white-space:pre-wrap;"><c:out value="${item.description}"/></p>
        </div>

        <c:if test="${item.hasFlaws}">
            <div class="card panel flaws-card" style="margin-top:16px;">
                <div class="panel-head">
                    <h2>主人主动说明的瑕疵</h2>
                    <span class="sub">主动披露，不算扣分项</span>
                </div>
                <p style="margin:0; white-space:pre-wrap;"><c:out value="${item.flawsNote}"/></p>
                <div class="tiny muted" style="margin-top:10px; border-top:1px dashed var(--line); padding-top:10px;">
                    主动写清楚瑕疵的主人，比只写好话的更可信；这些瑕疵已在实拍图里留档，取件时可对照确认。
                </div>
            </div>
        </c:if>

        <div class="card panel" style="margin-top:16px;">
            <div class="panel-head">
                <h2>档期日历</h2>
                <span class="sub">未来 30 天，红色为已租出</span>
            </div>
            <div class="cal-head">
                <span>一</span><span>二</span><span>三</span><span>四</span><span>五</span><span>六</span><span>日</span>
            </div>
            <div class="cal">
                <c:forEach begin="1" end="${offset}"><div></div></c:forEach>
                <c:forEach items="${days}" var="d">
                    <div class="cell ${d.state} ${d.today ? 'today' : ''}" title="${d.date}">${d.day}</div>
                </c:forEach>
            </div>
            <div class="cal-legend">
                <span><i style="background:#e6f7f0;"></i>可租</span>
                <span><i style="background:#fdeceb;"></i>已租出</span>
                <span><i style="background:#eceef5;"></i>主人自用</span>
            </div>
        </div>

        <div class="card panel" style="margin-top:16px;">
            <div class="panel-head">
                <h2>配件清单</h2>
                <span class="sub">取件时逐项勾选确认，缺件按标价赔偿</span>
            </div>
            <c:choose>
                <c:when test="${empty accessories}">
                    <div class="muted tiny">该物品没有登记配件。</div>
                </c:when>
                <c:otherwise>
                    <div class="accessory-list">
                        <c:forEach items="${accessories}" var="acc">
                            <div class="accessory">
                                <b><c:out value="${acc.name}"/></b>
                                <span>缺件赔 ${acc.penaltyText}</span>
                            </div>
                        </c:forEach>
                    </div>
                </c:otherwise>
            </c:choose>
        </div>

        <div class="card panel" style="margin-top:16px;">
            <div class="panel-head">
                <h2>评价</h2>
                <span class="sub">${item.ratingCount} 条</span>
            </div>
            <c:choose>
                <c:when test="${empty reviews}">
                    <div class="muted tiny">还没有人评价过这件物品。</div>
                </c:when>
                <c:otherwise>
                    <c:forEach items="${reviews}" var="rv">
                        <div style="padding:10px 0; border-bottom:1px solid #f2f3f9;">
                            <div style="display:flex; justify-content:space-between;">
                                <b style="font-size:13px;">${rv.fromName}</b>
                                <span class="tiny muted">${rv.createdAt}</span>
                            </div>
                            <div style="color:#f59e0b; font-size:12px;">
                                <c:forEach begin="1" end="5" var="i">
                                    <c:choose><c:when test="${i <= rv.rating}">★</c:when><c:otherwise>☆</c:otherwise></c:choose>
                                </c:forEach>
                            </div>
                            <div class="tiny" style="color:var(--ink-2);"><c:out value="${rv.comment}"/></div>
                        </div>
                    </c:forEach>
                </c:otherwise>
            </c:choose>
        </div>
    </div>

    <aside class="card booking">
        <div class="price-line">
            <b>${item.priceText}</b><span>/ 天</span>
        </div>
        <div class="tiny muted" style="margin-bottom:14px;">
            押金 ${item.depositText} · 最短租 ${item.minDays} 天 · 最长 ${item.maxDays} 天
        </div>

        <c:choose>
            <c:when test="${isOwner}">
                <div class="flash flash-warn" style="margin:0;">这是你发布的物品，不能租给自己。</div>
                <a class="btn btn-block" style="margin-top:12px;" href="${ctx}/my-items">去管理我的物品</a>
            </c:when>
            <c:otherwise>
                <form method="post" action="${ctx}/order/create">
                    <input type="hidden" name="itemId" value="${item.id}">
                    <label class="field">
                        <span>起租日期</span>
                        <input type="date" name="start" id="start" min="${today}" max="${maxDate}" required>
                    </label>
                    <label class="field">
                        <span>归还日期</span>
                        <input type="date" name="end" id="end" min="${today}" max="${maxDate}" required>
                    </label>

                    <div class="fee"><span>租金</span><span id="rentFee">按天计算</span></div>
                    <div class="fee"><span>押金</span><span id="depositFee">${payableText}</span></div>
                    <c:if test="${creditUse > 0}">
                        <div class="fee"><span>授信抵扣</span><span>-${creditUseText}</span></div>
                    </c:if>
                    <div class="fee total"><span>合计</span><b id="totalFee">—</b></div>

                    <c:if test="${item.hasPurchasePrice}">
                        <div class="rvsb" id="rvsb">
                            <div class="rvsb-head">
                                租 vs 买
                                <span class="tiny muted">按你打算用几天算</span>
                            </div>
                            <div class="rvsb-input">
                                <input type="number" id="useDays" value="${item.minDays}" min="1" max="365">
                                <span class="tiny muted">天</span>
                            </div>
                            <div class="rvsb-row"><span>租着用</span><b id="rentCost">—</b></div>
                            <div class="rvsb-row"><span>买下来<c:if test="${item.purchaseInferred}"> <span class="tiny muted">（按估值）</span></c:if></span><b>${item.purchaseText}</b></div>
                            <div class="rvsb-conclusion" id="rvsbConclusion">—</div>
                            <div class="tiny muted" style="margin-top:6px;">
                                租买平衡点：${breakEvenDays} 天（超过这个天数，买才划算）
                            </div>
                            <c:if test="${spentCents > 0}">
                                <div class="rvsb-spent">
                                    你在这件东西上已付 <b>${spentText}</b>
                                    <c:if test="${item.hasPurchasePrice}">（相当于买价的 ${spentPercent}%）</c:if>
                                </div>
                            </c:if>
                        </div>
                    </c:if>

                    <button class="btn btn-primary btn-block" type="submit" style="margin-top:14px;">
                        提交租借申请
                    </button>
                    <div class="note">
                        <c:choose>
                            <c:when test="${creditUse > 0}">你的授信可抵扣 ${creditUseText}，剩余 ${payableText} 提交后冻结。</c:when>
                            <c:otherwise>提交后押金会先冻结，验收通过后自动退还。</c:otherwise>
                        </c:choose>
                        下单即锁档期，主人确认后即可面交取件；取件时需逐项确认配件。
                    </div>
                </form>
            </c:otherwise>
        </c:choose>
    </aside>
</div>

<script>
    var PRICE = ${item.pricePerDayCents};
    var DEPOSIT = ${payableDeposit};
    var MIN_DAYS = ${item.minDays};

    function yuan(cents) {
        return '¥' + (cents % 100 === 0 ? (cents / 100).toLocaleString() : (cents / 100).toFixed(2));
    }

    function calc() {
        var s = document.getElementById('start');
        var e = document.getElementById('end');
        if (!s || !e || !s.value || !e.value) { return; }
        var d1 = new Date(s.value), d2 = new Date(e.value);
        var days = Math.round((d2 - d1) / 86400000) + 1;
        if (days < 1) { days = 1; }
        var rent = PRICE * days;
        document.getElementById('rentFee').textContent = yuan(rent) + ' · ' + days + ' 天';
        document.getElementById('depositFee').textContent = DEPOSIT === 0 ? '免押金' : yuan(DEPOSIT);
        document.getElementById('totalFee').textContent = yuan(rent + DEPOSIT);
    }

    if (document.getElementById('start')) {
        document.getElementById('start').addEventListener('change', calc);
        document.getElementById('end').addEventListener('change', calc);
    }

    (function () {
        var viewer = document.getElementById('viewer');
        if (!viewer) { return; }
        var frames = viewer.querySelectorAll('.viewer-frame');
        var dots = viewer.querySelectorAll('.viewer-dot');
        var total = frames.length;
        var current = 0;
        var startX = null;
        var dragging = false;
        var angleEl = document.getElementById('viewerAngle');

        function show(index) {
            current = ((index % total) + total) % total;
            for (var i = 0; i < total; i++) {
                frames[i].className = 'viewer-frame' + (i === current ? ' on' : '');
                if (dots[i]) { dots[i].className = 'dot' + (i === current ? ' on' : ''); }
            }
            if (angleEl) {
                var ang = frames[current].getAttribute('data-angle') || '';
                angleEl.textContent = ang;
                angleEl.hidden = !ang;
            }
        }

        viewer.addEventListener('mousedown', function (e) {
            dragging = true;
            startX = e.clientX;
            e.preventDefault();
        });
        window.addEventListener('mousemove', function (e) {
            if (!dragging || startX === null) { return; }
            var dx = e.clientX - startX;
            if (Math.abs(dx) > 16) {
                show(current + (dx > 0 ? -1 : 1));
                startX = e.clientX;
            }
        });
        window.addEventListener('mouseup', function () { dragging = false; startX = null; });

        viewer.addEventListener('touchstart', function (e) {
            startX = e.touches[0].clientX;
        }, { passive: true });
        viewer.addEventListener('touchmove', function (e) {
            if (startX === null) { return; }
            var dx = e.touches[0].clientX - startX;
            if (Math.abs(dx) > 16) {
                show(current + (dx > 0 ? -1 : 1));
                startX = e.touches[0].clientX;
            }
        }, { passive: true });
        viewer.addEventListener('touchend', function () { startX = null; });

        var navs = viewer.querySelectorAll('.viewer-nav');
        for (var n = 0; n < navs.length; n++) {
            (function (btn) {
                btn.addEventListener('click', function (e) {
                    e.preventDefault();
                    show(current + parseInt(btn.getAttribute('data-dir'), 10));
                });
            })(navs[n]);
        }
        for (var d = 0; d < dots.length; d++) {
            (function (dot) {
                dot.addEventListener('click', function () {
                    show(parseInt(dot.getAttribute('data-i'), 10));
                });
            })(dots[d]);
        }
        show(0);
    })();

    (function () {
        var box = document.getElementById('rvsb');
        if (!box) { return; }
        var price = ${item.pricePerDayCents};
        var buyPrice = ${item.purchaseCents};
        var minDays = ${item.minDays};
        var input = document.getElementById('useDays');

        function money(cents) {
            return '¥' + (cents % 100 === 0 ? (cents / 100).toLocaleString() : (cents / 100).toFixed(2));
        }

        function calc() {
            var days = Math.max(minDays, parseInt(input.value, 10) || minDays);
            var rent = price * days;
            var diff = buyPrice - rent;
            document.getElementById('rentCost').textContent = money(rent) + ' · ' + days + ' 天';
            var c = document.getElementById('rvsbConclusion');
            if (diff > 0) {
                c.className = 'rvsb-conclusion ok';
                c.textContent = '租更划算，省 ' + money(diff);
            } else if (diff < 0) {
                c.className = 'rvsb-conclusion buy';
                c.textContent = '用得久，买更划算（多花 ' + money(-diff) + '）';
            } else {
                c.className = 'rvsb-conclusion';
                c.textContent = '租和买刚好打平';
            }
        }
        input.addEventListener('input', calc);
        calc();
    })();

    (function () {
        var itemId = ${item.id};
        var started = Date.now();
        var sent = false;
        function report() {
            if (sent) { return; }
            var seconds = Math.round((Date.now() - started) / 1000);
            if (seconds < 3) { return; }
            sent = true;
            try {
                var data = new URLSearchParams();
                data.append('itemId', itemId);
                data.append('dwell', seconds);
                navigator.sendBeacon('${ctx}/track/dwell', data);
            } catch (e) { }
        }
        document.addEventListener('visibilitychange', function () {
            if (document.hidden) { report(); }
        });
        window.addEventListener('pagehide', report);
    })();
</script>

<script>
    (function () {
        var tabs = document.querySelectorAll('.media-tab');
        var panes = { model: document.getElementById('paneModel'), photo: document.getElementById('panePhoto') };
        if (!tabs.length) { return; }
        for (var i = 0; i < tabs.length; i++) {
            tabs[i].addEventListener('click', function () {
                for (var j = 0; j < tabs.length; j++) {
                    tabs[j].classList.remove('active');
                }
                this.classList.add('active');
                var key = this.getAttribute('data-tab');
                for (var k in panes) {
                    if (panes[k]) { panes[k].hidden = (k !== key); }
                }
                if (key === 'model' && window.crLoad3d) {
                    window.crLoad3d(function () { if (window.cr3dResize) { window.cr3dResize(); } });
                }
                if (window.cr3dResize) { window.cr3dResize(); }
            });
        }
        window.crShowPhotoTab = function () {
            for (var j = 0; j < tabs.length; j++) {
                tabs[j].classList.toggle('active', tabs[j].getAttribute('data-tab') === 'photo');
            }
            if (panes.model) { panes.model.hidden = true; }
            if (panes.photo) { panes.photo.hidden = false; }
        };
    })();
</script>

<c:if test="${not empty itemPhotos}">
<div class="lightbox" id="lightbox" role="dialog" aria-modal="true" aria-label="查看实拍照片" aria-hidden="true">
    <button type="button" class="lightbox-close" id="lbClose" aria-label="关闭">×</button>
    <button type="button" class="lightbox-nav prev" id="lbPrev" aria-label="上一张">‹</button>
    <figure class="lightbox-figure">
        <img class="lightbox-img" id="lightboxImg" alt="实拍大图">
        <figcaption class="lightbox-meta">
            <span id="lightboxCount"></span>
            <span class="lightbox-tip">← → 切换 · Esc 关闭</span>
        </figcaption>
    </figure>
    <button type="button" class="lightbox-nav next" id="lbNext" aria-label="下一张">›</button>
</div>
<script>
    (function () {
        var box = document.getElementById('lightbox');
        var img = document.getElementById('lightboxImg');
        var count = document.getElementById('lightboxCount');
        var closeBtn = document.getElementById('lbClose');
        var prevBtn = document.getElementById('lbPrev');
        var nextBtn = document.getElementById('lbNext');
        if (!box || !img) { return; }
        var frames = document.querySelectorAll('#viewer .viewer-frame');
        var photos = [];
        for (var i = 0; i < frames.length; i++) { photos.push(frames[i].getAttribute('src')); }
        if (!photos.length) { return; }
        var current = 0;
        var lastFocus = null;
        function pad(n) { return n < 10 ? '0' + n : '' + n; }
        function show(index) {
            current = ((index % photos.length) + photos.length) % photos.length;
            img.src = photos[current];
            count.textContent = pad(current + 1) + ' / ' + pad(photos.length);
        }
        function open(index, trigger) {
            lastFocus = trigger || document.activeElement;
            show(index);
            box.classList.add('on');
            box.setAttribute('aria-hidden', 'false');
            document.body.classList.add('lightbox-open');
            if (window.cr3dPause) { window.cr3dPause(true); }
            closeBtn.focus();
        }
        function close() {
            box.classList.remove('on');
            box.setAttribute('aria-hidden', 'true');
            document.body.classList.remove('lightbox-open');
            if (window.cr3dPause) { window.cr3dPause(false); }
            if (lastFocus && lastFocus.focus) { try { lastFocus.focus(); } catch (e) { } }
        }
        function currentViewerIndex() {
            var on = document.querySelector('#viewer .viewer-frame.on');
            return on ? parseInt(on.getAttribute('data-i'), 10) || 0 : 0;
        }
        var links = document.querySelectorAll('.thumb-row .thumb-link');
        for (var l = 0; l < links.length; l++) {
            (function (a, idx) {
                a.addEventListener('click', function (e) {
                    e.preventDefault();
                    open(idx, a);
                });
            })(links[l], l);
        }
        var viewer = document.getElementById('viewer');
        if (viewer) {
            viewer.addEventListener('dblclick', function (e) {
                if (e.target && e.target.closest && e.target.closest('.viewer-nav')) { return; }
                open(currentViewerIndex(), viewer);
            });
        }
        closeBtn.addEventListener('click', close);
        prevBtn.addEventListener('click', function () { show(current - 1); });
        nextBtn.addEventListener('click', function () { show(current + 1); });
        box.addEventListener('click', function (e) {
            if (e.target === box) { close(); }
        });
        document.addEventListener('keydown', function (e) {
            if (!box.classList.contains('on')) { return; }
            if (e.key === 'Escape') { close(); }
            else if (e.key === 'ArrowLeft') { show(current - 1); }
            else if (e.key === 'ArrowRight') { show(current + 1); }
        });
    })();
</script>
</c:if>

<c:if test="${has3d && !item.modelGenerating}">
<script>
    (function () {
        // 3D 只在用户点「3D 预览」时才加载（three.js + GLB），首屏先看实拍照片，更轻更快
        var loaded = false, loading = false, queue = [];
        var BASE = '${ctx}';
        var FILES = [BASE + '/assets/three.min.js'<c:if test="${item.modelReady}">, BASE + '/assets/GLTFLoader.js'</c:if>, BASE + '/assets/item3d.js'];
        function done() {
            loaded = true;
            loading = false;
            var q = queue;
            queue = [];
            for (var i = 0; i < q.length; i++) { try { q[i](); } catch (e) { } }
        }
        function failLoad() {
            loading = false;
            var stage = document.getElementById('stage3d');
            if (stage) { stage.innerHTML = '<div class="model-loading">3D 加载失败，已切到实拍照片。</div>'; }
            if (window.crShowPhotoTab) { window.crShowPhotoTab(); }
        }
        window.crLoad3d = function (cb) {
            if (cb) { queue.push(cb); }
            if (loaded) { done(); return; }
            if (loading) { return; }
            loading = true;
            var stage = document.getElementById('stage3d');
            if (stage && !stage.querySelector('canvas')) {
                stage.innerHTML = '<div class="model-loading">正在加载 3D 模型…</div>';
            }
            var idx = 0;
            function next() {
                if (idx >= FILES.length) { done(); return; }
                var s = document.createElement('script');
                s.src = FILES[idx++];
                s.async = false;
                s.onload = next;
                s.onerror = failLoad;
                document.body.appendChild(s);
            }
            next();
        };
    })();
</script>
</c:if>
<c:if test="${item.modelGenerating}">
<script>
    (function poll() {
        setTimeout(function () {
            fetch('${ctx}/item/model3d/status?id=${item.id}', { cache: 'no-store' })
                .then(function (r) { return r.json(); })
                .then(function (d) {
                    if (d && d.status === 'GENERATING') { poll(); }
                    else { window.location.reload(); }
                })
                .catch(function () { poll(); });
        }, 2500);
    })();
</script>
</c:if>

<%@ include file="common/foot.jspf" %>
