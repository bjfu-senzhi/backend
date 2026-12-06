<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<% if (!Boolean.TRUE.equals(request.getAttribute("classicForward"))) { response.sendError(404); return; } %>
<!DOCTYPE html><html lang="zh-CN"><head><meta charset="UTF-8"><title>编辑观察记录</title></head><body>
<c:url var="base" value="/classic/observations"/>
<h1>${observation.id == 0 ? '新增' : '编辑'}观察记录</h1>
<p>JavaBean 通过 request 作用域传递；POST 提交后由 JDBC 写入数据库。</p>
<form method="post" action="${base}"><input type="hidden" name="csrf" value="${sessionScope.classicCsrf}"><input type="hidden" name="action" value="save"><input type="hidden" name="id" value="${observation.id}"><input type="hidden" name="q" value="<c:out value='${q}'/>"><input type="hidden" name="page" value="${page}">
<p><label>暂定物种 <input required maxlength="100" name="speciesName" value="<c:out value='${observation.speciesName}'/>"></label></p><p><label>观察说明 <textarea name="note" maxlength="500" rows="5" cols="40"><c:out value="${observation.note}"/></textarea></label></p><button type="submit">保存</button></form>
<c:url var="back" value="/classic/observations"><c:param name="q" value="${q}"/><c:param name="page" value="${page}"/></c:url><p><a href="<c:out value='${back}'/>">返回列表</a></p></body></html>
