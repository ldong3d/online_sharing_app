package mypackage;

/**
 *
 * @author Carol Smith
 */
import java.io.*;
import java.net.*;
import java.util.regex.*;

public class WeatherInfo {
    private String weather1="";
    private String weather2="";
    private String weather3="";
    private String image1="";
    private String image2="";
    private String image3="";
    private String responseMessage="";
    public WeatherInfo(String urlString){
        try{
        responseMessage=request(urlString);
        extractWeather(responseMessage);
        }
        catch (Exception e){}
    }
    public String getWeather1(){
        return weather1;
    }

     public String getWeather2(){
        return weather2;
    }

      public String getWeather3(){
        return weather3;
    }
      public String getImage1(){
          return image1;
      }
      public String getImage2(){
          return image2;
      }
      public String getImage3(){
          return image3;
      }

    private String request(String urlString) throws Exception {
        URL url = new URL(urlString);
        HttpURLConnection con = (HttpURLConnection)url.openConnection();
        con.setRequestMethod("GET");
        con.setDoInput(true);

        StringBuffer sb = new StringBuffer();
        String inString;

        InputStream ins = con.getInputStream();
   	InputStreamReader reader=new InputStreamReader(ins);
   	BufferedReader br = new BufferedReader(reader);

        while((inString=br.readLine())!=null)
   	sb.append(inString);
        br.close();
        
        return sb.toString();
    }
  private void extractWeather(String urlString)throws Exception {
     
      StringBuffer sb = new StringBuffer();
      String pString1 = "<th class=\"twc-col-1\">";
      String pString2 = "</th>";
      sb.append(extract(pString1,pString2,responseMessage)+"   ");
      pString1 ="<td class=\"twc-col-1\">";
      pString2 ="</td>";
      sb.append(extract(pString1,pString2,responseMessage)+"   ");
      pString1="<td class=\"twc-col-1 twc-forecast-temperature\"><strong>";
      pString2="</strong></td>";
      sb.append(extract(pString1,pString2,responseMessage)+"   ");
    //  pString1="<td class=\"twc-col-1 twc-forecast-temperature-info\">Feels Like: <strong>";
    //  pString2="</strong></td>";
    //  sb.append("Feels Like: "+extract(pString1,pString2,responseMessage)+"   ");
      weather1 = sb.toString();
      sb = new StringBuffer();

      pString1="<td class=\"twc-col-2 twc-forecast-when\">";
      pString2="</td>";
      sb.append(extract(pString1,pString2,responseMessage)+"   ");
      pString1="<td class=\"twc-col-2\">";
      pString2="</td>";
      sb.append(extract(pString1,pString2,responseMessage)+"   ");
      pString1="<td class=\"twc-col-2 twc-forecast-temperature-info\">";
      pString2="</td>";
      sb.append(extract(pString1,pString2,responseMessage)+"   ");
      pString1="<td class=\"twc-col-2 twc-forecast-temperature\"><strong>";
      pString2="</strong></td>";
      sb.append(extract(pString1,pString2,responseMessage)+"   ");
      weather2 = sb.toString();
      sb = new StringBuffer();

      pString1="<td class=\"twc-col-3 twc-forecast-when\">";
      pString2="</td>";
      sb.append(extract(pString1,pString2,responseMessage)+"   ");
      pString1="<td class=\"twc-col-3\">";
      pString2="</td>";
      sb.append(extract(pString1,pString2,responseMessage)+"   ");
      pString1="<td class=\"twc-col-3 twc-forecast-temperature-info\">";
      pString2="</td>";
      sb.append(extract(pString1,pString2,responseMessage)+"   ");
      pString1="<td class=\"twc-col-3 twc-forecast-temperature\"><strong>";
      pString2="</strong></td>";
      sb.append(extract(pString1,pString2,responseMessage)+"   ");
      weather3 = sb.toString();
      sb = new StringBuffer();

      pString1="<td class=\"twc-col-1 twc-animated-icon\" rowspan=\"2\"><";
      pString2="></td>";
      sb.append("<"+extract(pString1,pString2,responseMessage)+">");
      image1=sb.toString();
      sb = new StringBuffer();

      pString1="<td class=\"twc-col-2 twc-forecast-icon\"><[^>]*?><";
      pString2="></a></td>";
      sb.append("<"+extract(pString1,pString2,responseMessage)+">");
      image2=sb.toString();
      sb = new StringBuffer();

      pString1="<td class=\"twc-col-3 twc-forecast-icon\"><[^>]*?><";
      pString2="></a></td>";
      sb.append("<"+extract(pString1,pString2,responseMessage)+">");
      image3=sb.toString();

     
       }
  private String extract(String p1,String p2,String message)throws Exception {
      Pattern p = Pattern.compile(p1+"[^<]*?"+p2);
      Matcher m = p.matcher(message);
      if(!m.find()) throw new Exception("cant extract weather info");
     return m.group().replaceAll(p1, "").replaceAll(p2, "");    
  }
}
