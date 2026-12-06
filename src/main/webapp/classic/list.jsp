<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<% if (!Boolean.TRUE.equals(request.getAttribute("classicForward"))) { response.sendError(404); return; } %>
<!DOCTYPE html><html lang="zh-CN"><head><meta charset="UTF-8"><title>经典 Java Web 演示</title><meta name="viewport" content="width=device-width,initial-scale=1"></head><body>
<c:url var="base" value="/classic/observations"/>
<h1>经典 Java Web · 个人观察练习</h1><p>独立教学数据，不计入正式业务统计。</p>
<p>session：当前用户 <c:out value="${sessionScope.LOGIN_USER.realName}"/>；application：累计访问 <c:out value="${applicationScope.classicVisitCount}"/> 次；request：本页 <c:out value="${requestScope.records.size()}"/> 条记录。</p>
<p role="status"><c:out value="${message}"/></p>
<form method="get" action="${base}"><label>关键词 <input name="q" maxlength="100" value="<c:out value='${q}'/>"></label><button>查询</button></form>
<form method="post" action="${base}"><input type="hidden" name="csrf" value="${sessionScope.classicCsrf}"><input type="hidden" name="action" value="preference"><input type="hidden" name="q" value="<c:out value='${q}'/>"><label>每页 <select name="size"><option value="10" ${size == 10 ? 'selected' : ''}>10</option><option value="20" ${size == 20 ? 'selected' : ''}>20</option></select></label><button>保存 Cookie 偏好</button></form>
<c:url var="add" value="/classic/observations"><c:param name="action" value="edit"/><c:param name="q" value="${q}"/><c:param name="page" value="${page}"/></c:url><p><a href="<c:out value='${add}'/>">新增观察记录</a></p>
<form id="archiveForm" method="post" action="${base}"><input type="hidden" name="csrf" value="${sessionScope.classicCsrf}"><input type="hidden" name="action" value="archive"><input type="hidden" name="q" value="<c:out value='${q}'/>"><input type="hidden" name="page" value="${page}">
<table border="1" cellpadding="7"><thead><tr><th><input type="checkbox" id="all" aria-label="全选本页"></th><th>ID</th><th>暂定物种</th><th>观察说明</th><th>操作</th></tr></thead><tbody>
<c:forEach var="r" items="${records}"><c:url var="edit" value="/classic/observations"><c:param name="action" value="edit"/><c:param name="id" value="${r.id}"/><c:param name="q" value="${q}"/><c:param name="page" value="${page}"/></c:url><tr><td><input type="checkbox" name="ids" value="${r.id}" aria-label="选择记录 ${r.id}"></td><td>${r.id}</td><td><c:out value="${r.speciesName}"/></td><td><c:out value="${r.note}"/></td><td><a href="<c:out value='${edit}'/>">编辑</a> <button type="button" class="single" data-id="${r.id}">归档</button></td></tr></c:forEach>
<c:if test="${empty records}"><tr><td colspan="5">暂无记录</td></tr></c:if></tbody></table>
<p>已选 <span id="selectedCount">0</span> 项 <button id="batch" disabled>批量归档</button></p></form>
<p>共 ${total} 条，第 ${page}/${pages} 页。切页或筛选后清空选择。</p>
<c:if test="${page > 1}"><c:url var="prev" value="/classic/observations"><c:param name="q" value="${q}"/><c:param name="page" value="${page-1}"/></c:url><a href="<c:out value='${prev}'/>">上一页</a></c:if>
<c:if test="${page < pages}"><c:url var="next" value="/classic/observations"><c:param name="q" value="${q}"/><c:param name="page" value="${page+1}"/></c:url> <a href="<c:out value='${next}'/>">下一页</a></c:if>
<script>
const boxes=Array.from(document.querySelectorAll('input[name=ids]')), all=document.getElementById('all'), batch=document.getElementById('batch');
function refresh(){const n=boxes.filter(b=>b.checked).length;document.getElementById('selectedCount').textContent=n;batch.disabled=n===0;all.checked=boxes.length>0&&n===boxes.length;all.indeterminate=n>0&&n<boxes.length;all.disabled=boxes.length===0;}
all.onchange=()=>{boxes.forEach(b=>b.checked=all.checked);refresh();};boxes.forEach(b=>b.onchange=refresh);refresh();
document.querySelectorAll('.single').forEach(b=>b.onclick=()=>{boxes.forEach(x=>x.checked=x.value===b.dataset.id);refresh();document.getElementById('archiveForm').requestSubmit(batch);});
document.getElementById('archiveForm').onsubmit=()=>confirm('确认归档 '+boxes.filter(b=>b.checked).length+' 条教学观察记录？归档后不在默认列表显示。');
</script></body></html>
