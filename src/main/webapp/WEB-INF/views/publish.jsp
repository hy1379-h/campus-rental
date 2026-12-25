<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageTitle" value="${editing ? '编辑物品 · 校园易租' : '发布物品 · 校园易租'}"/>
<c:set var="navActive" value="my"/>
<%@ include file="common/head.jspf" %>

<div style="max-width:820px; margin:0 auto;">
    <div style="margin-bottom:16px;">
        <h1 style="margin:0 0 4px; font-size:21px;">${editing ? '编辑物品' : '发布一件闲置'}</h1>
        <p class="muted tiny" style="margin:0;">${editing ? '修改基础资料；未更换的照片与已有 3D 记录会保留，也可以按角度替换照片。' : '填得越细，租客越放心，也越不容易在交接时扯皮。'}</p>
    </div>

    <c:if test="${not empty error}">
        <div class="flash flash-error">${error}</div>
    </c:if>

    <form class="card panel" method="post" action="${ctx}/publish" enctype="multipart/form-data">
        <c:if test="${editing}">
            <input type="hidden" name="id" value="${editItem.id}">
        </c:if>

        <label class="field">
            <span>物品名称</span>
            <input type="text" name="title" maxlength="60" required
                   value="<c:out value='${f.title}'/>" placeholder="例如：索尼 A7M3 微单 + 24-70 镜头">
        </label>

        <div class="form-grid">
            <label class="field">
                <span>品类</span>
                <select name="category" required>
                    <c:forEach items="${categories}" var="cat">
                        <option value="${cat}" ${f.category == cat ? 'selected' : ''}>${cat}</option>
                    </c:forEach>
                </select>
            </label>
            <label class="field">
                <span>日租金（元）<span class="hint">按天计</span></span>
                <input type="number" name="price" min="0.01" step="0.01" required
                       value="${f.price}" placeholder="80">
            </label>
            <label class="field">
                <span>保证金（元）<span class="hint">下单时从租客账户冻结，≤ min(估值 60%, 日租 30 倍)</span></span>
                <input type="number" name="deposit" min="0" step="0.01"
                       value="${f.deposit}" placeholder="2000">
            </label>
            <label class="field">
                <span>物品估值（元）<span class="hint">丢失时按「估值 × 折旧系数」赔付，必填</span></span>
                <input type="number" name="value" min="0.01" step="0.01"
                       value="${f.value}" placeholder="12000">
            </label>
            <label class="field">
                <span>买入价（元）<span class="hint">选填，不填则按估值计算回本进度</span></span>
                <input type="number" name="purchase" min="0" step="0.01"
                       value="${f.purchase}" placeholder="12000">
            </label>
            <label class="field">
                <span>购买日期 <span class="hint">选填，用于算出租率</span></span>
                <input type="date" name="purchasedAt" value="${f.purchasedAt}">
            </label>
            <label class="field">
                <span>年维护成本（元）<span class="hint">选填，扣除后才算净收入</span></span>
                <input type="number" name="maintain" min="0" step="0.01"
                       value="${f.maintain}" placeholder="0">
            </label>
            <label class="field">
                <span>最多提前几天预约</span>
                <input type="number" name="advanceDays" min="1" max="180"
                       value="${empty f.advanceDays ? 30 : f.advanceDays}">
            </label>
            <label class="field">
                <span>最短租期（天）</span>
                <input type="number" name="minDays" min="1" value="${empty f.minDays ? 1 : f.minDays}">
            </label>
            <label class="field">
                <span>最长租期（天）</span>
                <input type="number" name="maxDays" min="1" value="${empty f.maxDays ? 30 : f.maxDays}">
            </label>
        </div>

        <label class="field">
            <span>物品说明 <span class="hint">成色、注意事项、能做什么</span></span>
            <textarea name="description" maxlength="500"
                      placeholder="毕业照、社团活动拍摄都能用。机身有轻微使用痕迹，功能完好，配两块电池。"><c:out value="${f.description}"/></textarea>
        </label>

        <label class="field">
            <span>配件清单 <span class="hint">每行一个，格式：名称|缺件赔偿金额（元）</span></span>
            <textarea name="accessories" style="min-height:110px; font-family:ui-monospace,Consolas,monospace; font-size:12.5px;"
                      placeholder="机身|3000&#10;镜头|4000&#10;电池 ×2|200"><c:out value="${f.accessories}"/></textarea>
        </label>

        <label class="field">
            <span>已知瑕疵 <span class="hint">选填，但写清楚更容易租出去</span></span>
            <textarea name="flaws" maxlength="300" style="min-height:80px;"
                      placeholder="机身右侧有一道细划痕，不影响使用；镜头卡口有轻微磨损，实拍图里能看到。"><c:out value="${f.flaws}"/></textarea>
            <div class="tiny muted" style="margin-top:6px;">
                主动写清楚瑕疵，租客反而更敢下单——这条会单独显示在详情页，并在取件时对照确认。
            </div>
        </label>

        <div class="field photo-field">
            <span>实拍照片 <span class="hint">按角度上传，每个角度只需选一张；至少上传 ①正面，最多 8 张</span></span>
            <c:if test="${editing}">
                <div class="tiny muted" style="margin:4px 0 0;">编辑时：带「已上传」标记的角度会保留原照片；重新选择照片即替换该角度，未重新选择的角度不变。</div>
            </c:if>
            <c:set var="ex0" value="${existingPhotos['0']}"/><c:set var="exSrc0" value=""/><c:if test="${not empty ex0}"><c:set var="exSrc0" value="${ctx}/item/photo?id=${ex0.id}&s=thumb"/></c:if>
            <c:set var="ex1" value="${existingPhotos['1']}"/><c:set var="exSrc1" value=""/><c:if test="${not empty ex1}"><c:set var="exSrc1" value="${ctx}/item/photo?id=${ex1.id}&s=thumb"/></c:if>
            <c:set var="ex2" value="${existingPhotos['2']}"/><c:set var="exSrc2" value=""/><c:if test="${not empty ex2}"><c:set var="exSrc2" value="${ctx}/item/photo?id=${ex2.id}&s=thumb"/></c:if>
            <c:set var="ex3" value="${existingPhotos['3']}"/><c:set var="exSrc3" value=""/><c:if test="${not empty ex3}"><c:set var="exSrc3" value="${ctx}/item/photo?id=${ex3.id}&s=thumb"/></c:if>
            <c:set var="ex4" value="${existingPhotos['4']}"/><c:set var="exSrc4" value=""/><c:if test="${not empty ex4}"><c:set var="exSrc4" value="${ctx}/item/photo?id=${ex4.id}&s=thumb"/></c:if>
            <c:set var="ex5" value="${existingPhotos['5']}"/><c:set var="exSrc5" value=""/><c:if test="${not empty ex5}"><c:set var="exSrc5" value="${ctx}/item/photo?id=${ex5.id}&s=thumb"/></c:if>
            <c:set var="ex6" value="${existingPhotos['6']}"/><c:set var="exSrc6" value=""/><c:if test="${not empty ex6}"><c:set var="exSrc6" value="${ctx}/item/photo?id=${ex6.id}&s=thumb"/></c:if>
            <c:set var="ex7" value="${existingPhotos['7']}"/><c:set var="exSrc7" value=""/><c:if test="${not empty ex7}"><c:set var="exSrc7" value="${ctx}/item/photo?id=${ex7.id}&s=thumb"/></c:if>
            <div class="slot-grid" id="slotGrid">
                <div class="slot-card${not empty ex0 ? ' selected existing' : ''}" data-slot="0" data-label="① 正面" data-existing="${not empty ex0 ? '1' : ''}" data-existing-src="${exSrc0}">
                    <input class="slot-input" type="file" id="photo_front" name="photo_front" accept="image/*" aria-required="true">
                    <label class="slot-pick" for="photo_front">
                        <span class="slot-thumb">
                            <img class="slot-preview" alt="正面预览" src="${exSrc0}">
                            <span class="slot-placeholder"><b>＋</b><em>选择照片</em></span>
                            <span class="slot-status">${not empty ex0 ? '已上传' : '未选'}</span>
                        </span>
                        <span class="slot-label"><b>① 正面</b><em class="slot-flag must">必填</em></span>
                        <span class="slot-sub">3D 主视角 · 正对镜头</span>
                    </label>
                    <button type="button" class="slot-clear" hidden>移除</button>
                </div>
                <div class="slot-card${not empty ex1 ? ' selected existing' : ''}" data-slot="1" data-label="② 背面" data-existing="${not empty ex1 ? '1' : ''}" data-existing-src="${exSrc1}">
                    <input class="slot-input" type="file" id="photo_back" name="photo_back" accept="image/*">
                    <label class="slot-pick" for="photo_back">
                        <span class="slot-thumb">
                            <img class="slot-preview" alt="背面预览" src="${exSrc1}">
                            <span class="slot-placeholder"><b>＋</b><em>选择照片</em></span>
                            <span class="slot-status">${not empty ex1 ? '已上传' : '未选'}</span>
                        </span>
                        <span class="slot-label"><b>② 背面</b><em class="slot-flag must">多视角必需</em></span>
                        <span class="slot-sub">背对镜头 · 与正面相反</span>
                    </label>
                    <button type="button" class="slot-clear" hidden>移除</button>
                </div>
                <div class="slot-card${not empty ex2 ? ' selected existing' : ''}" data-slot="2" data-label="③ 左侧" data-existing="${not empty ex2 ? '1' : ''}" data-existing-src="${exSrc2}">
                    <input class="slot-input" type="file" id="photo_left" name="photo_left" accept="image/*">
                    <label class="slot-pick" for="photo_left">
                        <span class="slot-thumb">
                            <img class="slot-preview" alt="左侧预览" src="${exSrc2}">
                            <span class="slot-placeholder"><b>＋</b><em>选择照片</em></span>
                            <span class="slot-status">${not empty ex2 ? '已上传' : '未选'}</span>
                        </span>
                        <span class="slot-label"><b>③ 左侧</b><em class="slot-flag must">多视角必需</em></span>
                        <span class="slot-sub">物品左侧正对镜头</span>
                    </label>
                    <button type="button" class="slot-clear" hidden>移除</button>
                </div>
                <div class="slot-card${not empty ex3 ? ' selected existing' : ''}" data-slot="3" data-label="④ 右侧" data-existing="${not empty ex3 ? '1' : ''}" data-existing-src="${exSrc3}">
                    <input class="slot-input" type="file" id="photo_right" name="photo_right" accept="image/*">
                    <label class="slot-pick" for="photo_right">
                        <span class="slot-thumb">
                            <img class="slot-preview" alt="右侧预览" src="${exSrc3}">
                            <span class="slot-placeholder"><b>＋</b><em>选择照片</em></span>
                            <span class="slot-status">${not empty ex3 ? '已上传' : '未选'}</span>
                        </span>
                        <span class="slot-label"><b>④ 右侧</b><em class="slot-flag must">多视角必需</em></span>
                        <span class="slot-sub">物品右侧正对镜头</span>
                    </label>
                    <button type="button" class="slot-clear" hidden>移除</button>
                </div>
                <div class="slot-card${not empty ex4 ? ' selected existing' : ''}" data-slot="4" data-label="⑤ 顶部" data-existing="${not empty ex4 ? '1' : ''}" data-existing-src="${exSrc4}">
                    <input class="slot-input" type="file" id="photo_top" name="photo_top" accept="image/*">
                    <label class="slot-pick" for="photo_top">
                        <span class="slot-thumb">
                            <img class="slot-preview" alt="顶部预览" src="${exSrc4}">
                            <span class="slot-placeholder"><b>＋</b><em>选择照片</em></span>
                            <span class="slot-status">${not empty ex4 ? '已上传' : '未选'}</span>
                        </span>
                        <span class="slot-label"><b>⑤ 顶部</b><em class="slot-flag opt">可选</em></span>
                        <span class="slot-sub">从正上方拍 · 补全顶部/贴图</span>
                    </label>
                    <button type="button" class="slot-clear" hidden>移除</button>
                </div>
                <div class="slot-card${not empty ex5 ? ' selected existing' : ''}" data-slot="5" data-label="⑥ 底面" data-existing="${not empty ex5 ? '1' : ''}" data-existing-src="${exSrc5}">
                    <input class="slot-input" type="file" id="photo_bottom" name="photo_bottom" accept="image/*">
                    <label class="slot-pick" for="photo_bottom">
                        <span class="slot-thumb">
                            <img class="slot-preview" alt="底面预览" src="${exSrc5}">
                            <span class="slot-placeholder"><b>＋</b><em>选择照片</em></span>
                            <span class="slot-status">${not empty ex5 ? '已上传' : '未选'}</span>
                        </span>
                        <span class="slot-label"><b>⑥ 底面</b><em class="slot-flag opt">可选</em></span>
                        <span class="slot-sub">从正下方拍 · 横竖拍均可，自动识别</span>
                    </label>
                    <button type="button" class="slot-clear" hidden>移除</button>
                </div>
                <div class="slot-card${not empty ex6 ? ' selected existing' : ''}" data-slot="6" data-label="⑦ 细节特写 1" data-existing="${not empty ex6 ? '1' : ''}" data-existing-src="${exSrc6}">
                    <input class="slot-input" type="file" id="photo_detail1" name="photo_detail1" accept="image/*">
                    <label class="slot-pick" for="photo_detail1">
                        <span class="slot-thumb">
                            <img class="slot-preview" alt="细节预览 1" src="${exSrc6}">
                            <span class="slot-placeholder"><b>＋</b><em>选择照片</em></span>
                            <span class="slot-status">${not empty ex6 ? '已上传' : '未选'}</span>
                        </span>
                        <span class="slot-label"><b>⑦ 细节特写 1</b><em class="slot-flag opt">可选</em></span>
                        <span class="slot-sub">划痕/接口/配件等 · 仅展示</span>
                    </label>
                    <button type="button" class="slot-clear" hidden>移除</button>
                </div>
                <div class="slot-card${not empty ex7 ? ' selected existing' : ''}" data-slot="7" data-label="⑧ 细节特写 2" data-existing="${not empty ex7 ? '1' : ''}" data-existing-src="${exSrc7}">
                    <input class="slot-input" type="file" id="photo_detail2" name="photo_detail2" accept="image/*">
                    <label class="slot-pick" for="photo_detail2">
                        <span class="slot-thumb">
                            <img class="slot-preview" alt="细节预览 2" src="${exSrc7}">
                            <span class="slot-placeholder"><b>＋</b><em>选择照片</em></span>
                            <span class="slot-status">${not empty ex7 ? '已上传' : '未选'}</span>
                        </span>
                        <span class="slot-label"><b>⑧ 细节特写 2</b><em class="slot-flag opt">可选</em></span>
                        <span class="slot-sub">可放瑕疵特写 · 仅展示</span>
                    </label>
                    <button type="button" class="slot-clear" hidden>移除</button>
                </div>
            </div>
            <div class="photo-progress" id="photoProgress">
                <div class="pp-head">
                    <b>已选 <span id="photoCount">0</span> / 8 张</b>
                    <span class="pp-need" id="photoNeed">请先从 ①正面 开始选择</span>
                </div>
                <div class="pp-chips" id="photoChips"></div>
                <div class="pp-hint" id="photoHint">多视角 3D 需要 ①正面、②背面、③左侧、④右侧 四个角度齐全；⑤顶部、⑥底面用于补全；⑦⑧ 可选。</div>
            </div>
            <div class="tiny muted" style="margin-top:8px; line-height:1.7;">
                拍摄要求：同一个物品，正对前/后/左/右/上/下，主体完整、居中、尽量占满画面；底面横拍竖拍都可以，程序会自动识别方向。
                单张不超过 5MB，支持 jpg / png / webp，会自动压缩并生成缩略图。
            </div>
        </div>

        <label class="model-opt">
            <input type="checkbox" name="generate3d" value="1" ${want3d ? 'checked' : ''}>
            <span class="model-opt-body">
                <b>${editing ? '保存后重新生成 3D' : '发布后生成 3D 展示'}</b>
                <span class="model-opt-tag">可选</span>
                <span class="hint">${editing ? '编辑时默认保留已有 3D 模型；勾选后会按当前全部照片重新生成（约 2–3 分钟）。' : '用 ①正面 ②背面 ③左侧 ④右侧 四个角度做多视角 3D 重建（+⑤顶部 ⑥底面 补全/贴图）；四个必需角度不齐时退回「正面单图」重建。多视角优先用 Hunyuan3D-2mv 神经重建（约 2–3 分钟，首次加载模型稍慢；失败自动回退轮廓重建），单图回退约 1–3 分钟；不勾选则只展示实拍照片，发布后也可以再补生成。'}</span>
            </span>
        </label>

        <div style="display:flex; gap:10px; justify-content:flex-end; margin-top:8px;">
            <c:choose>
                <c:when test="${editing}"><a class="btn" href="${ctx}/item?id=${editItem.id}">取消</a></c:when>
                <c:otherwise><a class="btn" href="${ctx}/my-items">取消</a></c:otherwise>
            </c:choose>
            <button class="btn btn-primary" type="submit">${editing ? '保存修改' : '发布并上架'}</button>
        </div>
    </form>
</div>

<script>
    (function () {
        var form = document.querySelector('form[enctype="multipart/form-data"]');
        if (!form) { return; }
        var cards = Array.prototype.slice.call(form.querySelectorAll('.slot-card'));
        var core = [0, 1, 2, 3];
        var chk = form.querySelector('input[name="generate3d"]');
        var countEl = document.getElementById('photoCount');
        var needEl = document.getElementById('photoNeed');
        var hintEl = document.getElementById('photoHint');
        var chipsEl = document.getElementById('photoChips');
        var MAX = 5 * 1024 * 1024;
        var labels = cards.map(function (c) { return c.getAttribute('data-label') || ''; });
        var isEdit = ${editing ? 'true' : 'false'};
        function hasExisting(card) { return card.getAttribute('data-existing') === '1'; }

        var chips = [];
        if (chipsEl) {
            labels.forEach(function (lab, i) {
                var s = document.createElement('span');
                s.className = 'pp-chip';
                s.textContent = lab;
                chipsEl.appendChild(s);
                chips.push(s);
            });
        }
        function selectedSlots() {
            var out = [];
            cards.forEach(function (c, i) {
                var input = c.querySelector('.slot-input');
                if ((input && input.files && input.files.length) || hasExisting(c)) { out.push(i); }
            });
            return out;
        }
        function missingCore(sel) {
            return core.filter(function (i) { return sel.indexOf(i) < 0; });
        }
        function labelsOf(list) { return list.map(function (i) { return labels[i]; }).join('、'); }

        function update() {
            var sel = selectedSlots();
            var missing = missingCore(sel);
            var frontOk = sel.indexOf(0) >= 0;
            if (countEl) { countEl.textContent = String(sel.length); }
            if (chipsEl) {
                for (var i = 0; i < chips.length; i++) {
                    chips[i].className = 'pp-chip ' + (sel.indexOf(i) >= 0 ? 'ok' : (core.indexOf(i) >= 0 ? 'miss' : 'opt'));
                }
            }
            if (needEl) {
                if (!frontOk) {
                    needEl.textContent = '还缺 ①正面（必填）';
                    needEl.className = 'pp-need warn';
                } else if (missing.length) {
                    needEl.textContent = '多视角还缺 ' + labelsOf(missing);
                    needEl.className = 'pp-need warn';
                } else {
                    needEl.textContent = '①→④ 多视角角度齐全 ✓';
                    needEl.className = 'pp-need ok';
                }
            }
            if (hintEl) {
                var want = chk && chk.checked;
                if (!want) {
                    hintEl.className = 'pp-hint';
                    hintEl.textContent = isEdit
                        ? '未勾选 3D：保存后保留已有 3D 模型（如有），只展示实拍照片；需要更新模型时请勾选并保存。'
                        : '未勾选 3D：只展示实拍照片；前四个角度齐全时，发布后仍可补生成 3D。';
                } else if (!frontOk) {
                    hintEl.className = 'pp-hint warn';
                    hintEl.innerHTML = '<b>先上传 ①正面</b>：它是必填项，也是单图 3D 的主图。' +
                        (missing.length > 1 ? '多视角还缺 ' + labelsOf(missing.filter(function (i) { return i !== 0; })) + '。' : '');
                } else if (missing.length) {
                    hintEl.className = 'pp-hint warn';
                    hintEl.innerHTML = '<b>当前为单图模式</b>：多视角还缺 ' + labelsOf(missing) +
                        '。继续发布会用 ①正面 做单图重建（约 1–3 分钟，细节较粗）；补齐前四个角度即可自动走多视角 AI 重建。';
                } else if (sel.length >= 6) {
                    hintEl.className = 'pp-hint ok';
                    hintEl.innerHTML = '<b>6 个角度齐全</b>：将走多视角 AI 重建（Hunyuan3D-2mv，约 2–3 分钟）；⑤顶部、⑥底面会补全形状与贴图，⑦⑧ 仅用于展示。';
                } else {
                    hintEl.className = 'pp-hint ok';
                    hintEl.innerHTML = '<b>多视角条件已满足</b>：①→④ 齐全，将走多视角 AI 重建（Hunyuan3D-2mv，约 2–3 分钟）；补上 ⑤顶部、⑥底面会让顶部/底部贴图更完整。';
                }
            }
        }

        cards.forEach(function (card, idx) {
            var input = card.querySelector('.slot-input');
            var preview = card.querySelector('.slot-preview');
            var status = card.querySelector('.slot-status');
            var clearBtn = card.querySelector('.slot-clear');
            if (!input) { return; }
            input.addEventListener('change', function () {
                var f = input.files && input.files[0];
                if (!f) { return; }
                if (!/\.(jpe?g|png|webp)$/i.test(f.name)) {
                    alert('只支持 jpg / png / webp 格式的照片，请重新选择。');
                    input.value = '';
                    return;
                }
                if (f.size > MAX) {
                    alert('「' + labels[idx] + '」这张照片超过 5MB，请压缩后再选。');
                    input.value = '';
                    return;
                }
                if (card._url) { try { URL.revokeObjectURL(card._url); } catch (e) { } }
                card._url = URL.createObjectURL(f);
                preview.src = card._url;
                card.classList.add('selected');
                if (status) { status.textContent = hasExisting(card) ? '替换 ✓' : '已选 ✓'; }
                if (clearBtn) { clearBtn.hidden = false; }
                update();
            });
            if (clearBtn) {
                clearBtn.addEventListener('click', function (e) {
                    e.preventDefault();
                    e.stopPropagation();
                    input.value = '';
                    if (card._url) { try { URL.revokeObjectURL(card._url); } catch (err) { } card._url = null; }
                    if (hasExisting(card)) {
                        preview.src = card.getAttribute('data-existing-src');
                        card.classList.add('selected');
                        if (status) { status.textContent = '已上传'; }
                    } else {
                        preview.removeAttribute('src');
                        card.classList.remove('selected');
                        if (status) { status.textContent = '未选'; }
                    }
                    clearBtn.hidden = true;
                    update();
                });
            }
        });
        if (chk) { chk.addEventListener('change', update); }

        form.addEventListener('submit', function (e) {
            var sel = selectedSlots();
            if (sel.indexOf(0) < 0) {
                e.preventDefault();
                alert('请先上传「① 正面」照片。\n它是最重要的一张：没有它无法' + (isEdit ? '保存' : '发布') + '，也无法生成 3D。');
                var frontCard = cards[0];
                if (frontCard && frontCard.scrollIntoView) { frontCard.scrollIntoView({ behavior: 'smooth', block: 'center' }); }
                var frontInput = frontCard && frontCard.querySelector('.slot-input');
                if (frontInput) { frontInput.focus(); }
                return;
            }
            var total = 0;
            cards.forEach(function (card) {
                var inp = card.querySelector('.slot-input');
                if (inp && inp.files && inp.files[0]) { total += inp.files[0].size; }
            });
            if (total > 45 * 1024 * 1024) {
                e.preventDefault();
                alert('照片总大小超过 45MB，请减少数量或压缩后再上传。');
                return;
            }
            var missing = missingCore(sel);
            if (chk && chk.checked && missing.length) {
                var ok = confirm('多视角 3D 还缺少：' + labelsOf(missing) + '。\n\n继续' + (isEdit ? '保存' : '发布') + '将只用「① 正面」做单图重建（约 1–3 分钟，细节会比多视角版本差）。\n如果现在补传缺失角度，就能自动生成多视角 AI 3D。\n\n确定继续' + (isEdit ? '保存' : '发布') + '吗？');
                if (!ok) { e.preventDefault(); }
            }
        });
        update();
    })();
</script>

<%@ include file="common/foot.jspf" %>
