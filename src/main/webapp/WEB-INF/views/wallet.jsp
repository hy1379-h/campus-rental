<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageTitle" value="保证金账户 · 校园易租"/>
<c:set var="navActive" value="wallet"/>
<%@ include file="common/head.jspf" %>

<div class="panel-head" style="margin-bottom:16px;">
    <div>
        <h1 style="margin:0; font-size:21px;">保证金账户</h1>
        <p class="muted tiny" style="margin:2px 0 0;">
            充一次，多单复用。下单时按物品要求冻结一部分，订单结束自动解冻；纠纷赔付从冻结里扣。
        </p>
    </div>
</div>

<div class="detail-grid">
    <div>
        <div class="card panel">
            <div style="display:flex; gap:34px; flex-wrap:wrap; align-items:flex-end;">
                <div>
                    <div class="tiny muted">账户总额</div>
                    <div style="font-size:34px; font-weight:750; letter-spacing:-1px;">${account.balanceText}</div>
                </div>
                <div>
                    <div class="tiny muted">可用余额</div>
                    <div style="font-size:20px; font-weight:700; color:var(--ok);">${account.availableText}</div>
                </div>
                <div>
                    <div class="tiny muted">冻结中</div>
                    <div style="font-size:20px; font-weight:700; color:var(--warn);">${account.frozenText}</div>
                </div>
                <div>
                    <div class="tiny muted">授信额度（剩余）</div>
                    <div style="font-size:20px; font-weight:700; color:var(--brand);">${creditInfo.remainingText}</div>
                    <div class="tiny muted">${tier.label} · 总额 ${tier.totalLimitText} · 已占用 ${creditInfo.usedText}</div>
                </div>
                <div>
                    <div class="tiny muted">累计入账 / 支出</div>
                    <div class="tiny" style="font-weight:600;">${account.totalInText} / ${account.totalOutText}</div>
                </div>
            </div>
            <div class="tiny muted" style="margin-top:14px; border-top:1px dashed var(--line); padding-top:12px;">
                平台不代收资金：充值和提现都走线下转账，系统只做登记与对账。
                <b>冻结中的金额在订单结束前不可提现</b>；可用余额随时可提。
            </div>
        </div>

        <div class="card panel" style="margin-top:16px;">
            <div class="panel-head">
                <h2>账户流水</h2>
                <div style="display:flex; gap:8px; align-items:center;">
                    <span class="sub">每一笔都可对账</span>
                    <a class="btn btn-sm" href="${ctx}/wallet/export">导出 CSV</a>
                </div>
            </div>
            <c:choose>
                <c:when test="${empty txns}">
                    <div class="muted tiny">还没有流水，先充值一笔试试。</div>
                </c:when>
                <c:otherwise>
                    <table class="table">
                        <tr><th>类型</th><th>金额</th><th>说明</th><th>时间</th></tr>
                        <c:forEach items="${txns}" var="t">
                            <tr>
                                <td><span class="badge ${t.typeCss}">${t.typeText}</span></td>
                                <td class="mono">${t.amountText}</td>
                                <td class="tiny muted">
                                    <c:choose>
                                        <c:when test="${not empty t.orderId}">
                                            <a href="${ctx}/order?id=${t.orderId}" style="color:var(--brand);">订单 #${t.orderId}</a>
                                            · <c:out value="${t.note}"/>
                                        </c:when>
                                        <c:otherwise><c:out value="${t.note}"/></c:otherwise>
                                    </c:choose>
                                </td>
                                <td class="tiny muted">${t.createdAt}</td>
                            </tr>
                        </c:forEach>
                    </table>
                </c:otherwise>
            </c:choose>
        </div>

        <c:if test="${not empty debts}">
            <div class="card panel" style="margin-top:16px; border-color:#f7d2cf;">
                <div class="panel-head"><h2 style="color:var(--danger);">待补缴追偿</h2></div>
                <table class="table">
                    <tr><th>订单</th><th>金额</th><th>状态</th></tr>
                    <c:forEach items="${debts}" var="b">
                        <tr>
                            <td class="tiny mono">${b.orderNo}</td>
                            <td class="mono" style="font-weight:700; color:var(--danger);">${b.amountText}</td>
                            <td><span class="badge ${b.statusCss}">${b.statusText}</span></td>
                        </tr>
                    </c:forEach>
                </table>
                <div class="tiny muted" style="margin-top:8px;">在对应订单页可以点「我已补缴」。</div>
            </div>
        </c:if>
    </div>

    <aside>
        <div class="card panel">
            <div class="panel-head"><h2>充值</h2><span class="sub">线下转账后登记</span></div>
            <form method="post" action="${ctx}/wallet/topup">
                <label class="field">
                    <span>充值金额（元）</span>
                    <input type="number" name="amount" min="0.01" step="0.01" required placeholder="500">
                </label>
                <label class="field">
                    <span>支付方式</span>
                    <select name="method">
                        <option value="WECHAT">微信转账</option>
                        <option value="ALIPAY">支付宝</option>
                        <option value="CASH">当面交付</option>
                    </select>
                </label>
                <label class="field">
                    <span>转账单号 <span class="hint">选填</span></span>
                    <input type="text" name="txn" maxlength="40" placeholder="例如 4200001234567890">
                </label>
                <button class="btn btn-primary btn-block" type="submit">登记充值</button>
            </form>
        </div>

        <div class="card panel" style="margin-top:16px;">
            <div class="panel-head"><h2>提现</h2><span class="sub">只能提可用余额</span></div>
            <form method="post" action="${ctx}/wallet/withdraw">
                <label class="field">
                    <span>提现金额（元）</span>
                    <input type="number" name="amount" min="0.01" step="0.01" required
                           placeholder="最多可提 ${account.availableText}">
                </label>
                <label class="field">
                    <span>退回方式</span>
                    <select name="method">
                        <option value="WECHAT">微信转账</option>
                        <option value="ALIPAY">支付宝</option>
                    </select>
                </label>
                <button class="btn btn-block" type="submit">申请提现</button>
            </form>
            <c:if test="${account.locked}">
                <div class="tiny" style="margin-top:10px; color:var(--warn);">
                    当前有 ${account.frozenText} 被订单冻结，这部分暂时提不出来。
                </div>
            </c:if>
        </div>

        <div class="card panel" style="margin-top:16px;">
            <div class="panel-head"><h2>规则</h2></div>
            <div class="rules">
                <div class="rule"><span>下单冻结</span><b>按物品设置的保证金</b></div>
                <div class="rule"><span>授信抵扣</span><b>${tier.label} · 单笔最多 ${tier.perOrderCapText}</b></div>
                <div class="rule"><span>保证金上限</span><b>min(估值 60%, 日租 30 倍)</b></div>
                <div class="rule"><span>授信暂停</span><b>有未结纠纷 / 追偿时</b></div>
                <div class="rule"><span>订单完成 / 取消</span><b style="color:var(--ok);">自动解冻</b></div>
                <div class="rule"><span>纠纷赔付</span><b style="color:var(--danger);">从冻结中扣除</b></div>
            </div>
        </div>
    </aside>
</div>

<%@ include file="common/foot.jspf" %>
