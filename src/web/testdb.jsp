<%@ taglib uri="http://java.sun.com/jstl/sql" prefix="sql" %>
<%@ taglib uri="http://java.sun.com/jstl/core" prefix="c" %>

<sql:query var="rs" dataSource="jdbc/MySQLDB">
select product_code,name,price from products
</sql:query>

<html>
  <head>
    <title>DB Test</title>
  </head>
  <body>

  <h2>Results</h2>
  <table>
<c:forEach var="row" items="${rs.rows}">
 <tr>
 	<td> <c:out value="Product ID: ${row.product_code}" /> </td>
  <td>  <c:out value="/Name: ${row.name}" /> </td>
  <td>  <c:out value="/Price: ${row.price}" /> </td>
</tr>
</c:forEach>
</table>

  </body>
</html>

