<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>
<%@ page import="java.io.*"%>
<!DOCTYPE html>
<html>

<head>
<meta charset="UTF-8">
<link rel="stylesheet" href="Sugoroku.css">
<title>超双六</title>
<style type="text/css">
h1{
	color: red;
}

.gamebord{
	font-family: monospace;
}
</style>
</head>

<body>
<h1>超双六</h1>


<% if (Boolean.TRUE.equals(request.getAttribute("atGoal"))) { %>
<p>ゴール！</p>
<% } else { %>
<form action="<%= response.encodeURL("SugorokuServlet") %>" method="POST">
<button type="submit" name="action" value="roll">サイコロを振る</button>
</form>
<% } %>
<form action="<%= response.encodeURL("SugorokuServlet") %>" method="POST">
<button type="submit" name="action" value="restart">リスタート</button>
</form>


<div class= "gamebord">
 <%= request.getAttribute("foo") %><br>
スロロロロロロロロロロロロロロロロロロロゴ<br>
</div>




</body>
</html>
