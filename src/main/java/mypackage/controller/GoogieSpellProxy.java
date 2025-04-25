package mypackage.controller;

import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.ServletException;
import java.io.IOException;
import java.io.PrintWriter;
import org.apache.commons.httpclient.HttpClient;
import org.apache.commons.httpclient.methods.PostMethod;
import org.apache.commons.httpclient.methods.StringRequestEntity;

public class GoogieSpellProxy extends HttpServlet {
    public static final String googleUrl="https://www.google.com/tbproxy/spell";
    @Override
    public void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException{
        String lang = request.getParameter("lang");
        String xmlText = request.getParameter("textstring");
        HttpClient client = new HttpClient();
        PostMethod post = new PostMethod(googleUrl);
        post.addParameter("lang", lang);
        post.setRequestEntity(new StringRequestEntity(xmlText,"text/xml","UTF-8"));
        post.setRequestHeader("Content-type", "text/xml; charset=UTF-8");
        String resp="";
        int statusCode=0;

    try{
    statusCode=client.executeMethod(post);
    resp = post.getResponseBodyAsString();

    } finally {
    post.releaseConnection();
    }
    response.setStatus(statusCode);
    PrintWriter out=response.getWriter();
    out.print(resp);
    out.flush();
    }

}
