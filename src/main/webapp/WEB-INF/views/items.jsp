<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageTitle" value="物品广场 · 校园易租"/>
<c:set var="navActive" value="items"/>
<%@ include file="common/head.jspf" %>

<section class="ledger-hero">
    <div class="ledger-copy">
        <div class="kicker">校园闲置 · 资产账本</div>
        <h1>先算清楚，<br>再决定租还是买。</h1>
        <p class="lede">买下来只会用几次的东西，挂出来租，它才是一笔会回本的资产。</p>

        <div class="mini-calc" id="miniCalc">
            <div class="mini-calc-title">快速算一笔</div>
            <div class="mini-calc-row">
                <label>日租 <i>¥</i><input id="mcRent" type="number" min="1" value="60"></label>
                <label>买入 <i>¥</i><input id="mcBuy" type="number" min="1" value="1800"></label>
                <label>打算用 <input id="mcDays" type="number" min="1" value="10"> 天</label>
            </div>
            <div class="mini-calc-out" id="mcOut">—</div>
        </div>
    </div>

    <aside class="ledger-side">
        <div class="board">
            <div class="board-head">
                <span>平台回本榜</span>
                <span class="board-sub">别人租出去的东西 · 非个人数据</span>
            </div>
            <c:forEach items="${paybackBoard}" var="r">
                <a class="board-row" href="${ctx}/item?id=${r.item.id}">
                    <div class="board-top">
                        <span class="board-name"><c:out value="${r.item.title}"/></span>
                        <span class="board-pct">${r.stats.percent}%</span>
                    </div>
                    <div class="board-bar"><i style="width:${r.stats.percent}%"></i></div>
                    <div class="board-meta">
                        已回本 ${r.stats.earnedText} / ${r.stats.basisLabel} ${r.stats.purchaseText}
                        <c:if test="${r.stats.etaReliable}"> · 预计 ${r.stats.etaText}</c:if>
                    </div>
                </a>
            </c:forEach>
            <c:if test="${empty paybackBoard}">
                <div class="board-empty">还没有物品产生租金收入。</div>
            </c:if>
            <div class="board-foot">
                <span>${totalOnShelf} 件在架</span>
                <span>${categories.size()} 个品类</span>
            </div>
        </div>
    </aside>
</section>

<div class="filters" style="margin-bottom:10px;">
    <a class="chip ${empty category ? 'active' : ''}" href="${ctx}/items">全部</a>
    <c:forEach items="${categories}" var="cat">
        <a class="chip ${category == cat ? 'active' : ''}" href="${ctx}/items?category=${cat}">${cat}</a>
    </c:forEach>
</div>

<form class="filters" method="get" action="${ctx}/items" style="margin-top:0;">
    <div class="filter-search">
        <input type="text" name="keyword" value="${keyword}" placeholder="搜索物品名称或描述，例如「相机」">
        <input type="date" name="from" value="${from}" title="起租日期" style="max-width:150px; flex:0 0 150px;">
        <input type="date" name="to" value="${to}" title="归还日期" style="max-width:150px; flex:0 0 150px;">
        <c:if test="${not empty category}">
            <input type="hidden" name="category" value="${category}">
        </c:if>
        <select name="sort" title="排序方式" style="max-width:150px; flex:0 0 150px;">
            <option value="hot" ${sort == 'hot' ? 'selected' : ''}>最受欢迎</option>
            <option value="newest" ${sort == 'newest' ? 'selected' : ''}>最新发布</option>
            <option value="price_asc" ${sort == 'price_asc' ? 'selected' : ''}>日租从低到高</option>
            <option value="price_desc" ${sort == 'price_desc' ? 'selected' : ''}>日租从高到低</option>
            <option value="deposit_asc" ${sort == 'deposit_asc' ? 'selected' : ''}>押金从低到高</option>
            <option value="rating" ${sort == 'rating' ? 'selected' : ''}>评分优先</option>
        </select>
        <button class="btn btn-primary" type="submit">筛选</button>
    </div>
</form>

<c:if test="${not empty recommendations}">
    <div class="rec-block">
        <div class="rec-head">
            <h2>为你推荐</h2>
            <span class="rec-sub">
                <c:choose>
                    <c:when test="${not empty profileCategory}">
                        根据你最近常看的「<c:out value="${profileCategory}"/>」和搜索记录
                    </c:when>
                    <c:otherwise>根据你最近的浏览和搜索</c:otherwise>
                </c:choose>
            </span>
        </div>
        <div class="rec-grid">
            <c:forEach items="${recommendations}" var="r">
                <a class="rec-card" href="${ctx}/item?id=${r.item.id}">
                    <div class="rec-cover">
                        <c:choose>
                            <c:when test="${r.item.hasPhoto}">
                                <img src="${ctx}/item/photo?id=${r.item.coverPhotoId}&s=thumb" alt="">
                            </c:when>
                            <c:otherwise>
                                <div class="rec-emoji monogram-cover"><span class="monogram">${r.item.initial}</span></div>
                            </c:otherwise>
                        </c:choose>
                        <span class="rec-reason"><c:out value="${r.reason}"/></span>
                    </div>
                    <div class="rec-body">
                        <div class="rec-title"><c:out value="${r.item.title}"/></div>
                        <div class="rec-meta">${r.item.priceText}<small>/天</small> · 押金 ${r.item.depositText}</div>
                    </div>
                </a>
            </c:forEach>
        </div>
    </div>
</c:if>

<c:if test="${empty items}">
    <div class="card empty">
        <div class="ico">—</div>
        <h3>没有找到符合条件的物品</h3>
        <p class="tiny">换个关键词，或者放宽日期条件再看一眼。</p>
    </div>
</c:if>

<div class="items-grid">
    <c:forEach items="${items}" var="it">
        <a class="item-card" href="${ctx}/item?id=${it.id}">
            <c:choose>
                <c:when test="${it.hasPhoto}">
                    <div class="cover cover-img">
                        <img src="${ctx}/item/photo?id=${it.coverPhotoId}&s=thumb" alt="<c:out value='${it.title}'/>">
                        <span class="deposit">${it.depositBadge}</span>
                    </div>
                </c:when>
                <c:otherwise>
                    <div class="cover monogram-cover"><span class="monogram">${it.initial}</span>
                        <span class="deposit">${it.depositBadge}</span>
                    </div>
                </c:otherwise>
            </c:choose>
            <div class="body">
                <div class="title"><c:out value="${it.title}"/></div>
                <div class="tags">
                    <span class="tag">${it.category}</span>
                    <span class="tag">最短 ${it.minDays} 天</span>
                    <c:if test="${it.accessoryCount > 0}">
                        <span class="tag">${it.accessoryCount} 件配件</span>
                    </c:if>
                </div>
                <div class="foot">
                    <div>
                        <div class="price">${it.priceText}<small>/天</small></div>
                        <div class="rating">评分 ${it.ratingText} · 已租 ${it.rentCount} 次</div>
                    </div>
                    <span class="btn btn-sm">看档期</span>
                </div>
            </div>
        </a>
    </c:forEach>
</div>

<c:if test="${pages > 1}">
    <nav class="pager" aria-label="物品列表分页">
        <c:if test="${pageNo > 1}">
            <a class="btn btn-sm" href="${ctx}/items?${query}page=${pageNo - 1}">← 上一页</a>
        </c:if>
        <c:forEach begin="1" end="${pages}" var="p">
            <c:choose>
                <c:when test="${p == pageNo}"><span class="pager-num current" aria-current="page">${p}</span></c:when>
                <c:otherwise><a class="pager-num" href="${ctx}/items?${query}page=${p}">${p}</a></c:otherwise>
            </c:choose>
        </c:forEach>
        <c:if test="${pageNo < pages}">
            <a class="btn btn-sm" href="${ctx}/items?${query}page=${pageNo + 1}">下一页 →</a>
        </c:if>
        <span class="pager-info">第 ${pageNo} / ${pages} 页 · 共 ${totalOnShelf} 件</span>
    </nav>
</c:if>

<script>
    (function () {
        var rent = document.getElementById('mcRent');
        var buy = document.getElementById('mcBuy');
        var days = document.getElementById('mcDays');
        var out = document.getElementById('mcOut');
        if (!rent || !out) { return; }

        function money(v) {
            return '¥' + (v % 1 === 0 ? v.toLocaleString() : v.toFixed(2));
        }

        function calc() {
            var r = Math.max(1, parseFloat(rent.value) || 1);
            var b = Math.max(1, parseFloat(buy.value) || 1);
            var d = Math.max(1, parseFloat(days.value) || 1);
            var rentCost = r * d;
            var diff = b - rentCost;
            var breakEven = Math.ceil(b / r);
            if (diff > 0) {
                out.className = 'mini-calc-out ok';
                out.innerHTML = '用 ' + d + ' 天：租 ' + money(rentCost) + '，买 ' + money(b)
                        + ' —— <b>租更划算，省 ' + money(diff) + '</b>（平衡点 ' + breakEven + ' 天）';
            } else {
                out.className = 'mini-calc-out buy';
                out.innerHTML = '用 ' + d + ' 天：租 ' + money(rentCost) + '，买 ' + money(b)
                        + ' —— <b>用得久，买更划算</b>（平衡点 ' + breakEven + ' 天）';
            }
        }

        [rent, buy, days].forEach(function (el) {
            el.addEventListener('input', calc);
        });
        calc();
    })();
</script>

<%@ include file="common/foot.jspf" %>
