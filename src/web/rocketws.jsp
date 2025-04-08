<%@ page
 contentType="application/x-java-jnlp-file"
 info="My JNLP"
%>

<%
 StringBuffer codebaseBuffer = new StringBuffer();
 codebaseBuffer.append(!request.isSecure() ? "http://" : "https://");
 codebaseBuffer.append(request.getServerName());
 if (request.getServerPort() != (!request.isSecure() ? 80 : 443))
 {
   codebaseBuffer.append(':');
   codebaseBuffer.append(request.getServerPort());
 }
 codebaseBuffer.append('/');
%>


<?xml version="1.0" encoding="utf-8"?>
<jnlp spec="1.0+" codebase="<%= codebaseBuffer.toString() %>" href="rocketws.jsp">
  <information>
    <title> Rocket Launcher </title>
    <vendor> Carol Smith </vendor>
    <description> A funny rocket launcher</description>
    <offline-allowed/>
   </information>
   <resources>
   <j2se version="1.6+"/>
   <jar href="Rocket3.jar"/>
   </resources>
   <application-desc main-class="DisplayRocket" />
   </jnlp>
   	