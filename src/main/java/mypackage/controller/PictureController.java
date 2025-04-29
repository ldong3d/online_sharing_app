package mypackage.controller;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;

import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.ServletException;

import javax.naming.InitialContext;
import javax.naming.Context;

import javax.sql.DataSource;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

import java.sql.Connection;
import java.sql.Statement;
import java.sql.ResultSet;
import java.sql.Blob;
import java.sql.SQLException;
import java.sql.PreparedStatement;

import java.awt.image.BufferedImage;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import javax.imageio.ImageIO;
import java.awt.RenderingHints;
import javax.media.jai.RenderedOp;
import javax.media.jai.operator.SubsampleAverageDescriptor;
import com.sun.media.jai.codec.SeekableStream;

import java.awt.RenderingHints;
import java.awt.image.renderable.ParameterBlock;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;

import javax.media.jai.JAI;
import javax.media.jai.OpImage;
import javax.media.jai.RenderedOp;





/**
 *
 * @author Carol Smith
 */

@Controller
public class PictureController {
    /**      * The JAI.create action name for handling a stream.      */    
    private static final String JAI_STREAM_ACTION = "stream";      
    /**      * The JAI.create action name for handling a resizing using a subsample averaging technique.      */
    private static final String JAI_SUBSAMPLE_AVERAGE_ACTION = "SubsampleAverage";       
    /**      * The JAI.create encoding format name for JPEG.      */
    private static final String JAI_ENCODE_FORMAT_JPEG = "JPEG";       
    /**      * The JAI.create action name for encoding image data.      */
    private static final String JAI_ENCODE_ACTION = "encode";       
    /**      * The http content type/mime-type for JPEG images.      */
    private static final String JPEG_CONTENT_TYPE = "image/jpeg";       
    private int mMaxWidth = 800;
    private int mMaxWidthThumbnail = 150;
    private static final int DEFAULT_BUFFER_SIZE = 10240;
    private static InitialContext initialContext;
    private static Context envContext;
    private static DataSource ds;
    

    @RequestMapping(value="/getpicture.do", method=RequestMethod.GET)
    public void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        response.setCharacterEncoding("UTF-8");
        response.setContentType("image/jpeg"); 

      
       Connection con=null;
       Statement statement=null;
       ResultSet rs;
    //   ResultSet rs1;
    //   ResultSet rs2;
       String folderPath = request.getParameter("folderpath");
       if(folderPath==null||folderPath.equals("")) folderPath="home";
       String user=request.getRemoteUser();
       String picName=request.getParameter("pic");
       String picSize=request.getParameter("size");
       byte[] buffer = new byte[DEFAULT_BUFFER_SIZE];
       
        if(picName!=null&&(!picName.equals(""))){
        	
            try{
            	initialContext = new InitialContext();
                envContext = (Context)initialContext.lookup("java:/comp/env");
                ds = (DataSource)envContext.lookup("jdbc/MyWEBDB");
            	con = ds.getConnection();
                statement = con.createStatement();
         
      //   statement = con.createStatement(ResultSet.TYPE_FORWARD_ONLY,ResultSet.CONCUR_READ_ONLY);
      //   statement.setFetchSize(Integer.MIN_VALUE);
         BufferedInputStream input = null;
         BufferedOutputStream output=null;
         rs=statement.executeQuery("select file_"+picSize+" from user_file where user_name=\""
                 +user+"\" and folder_path=\""+folderPath+"\"and file_name=\""
                 +picName+"\"");
         if(rs!=null&&rs.next()&&rs.getBlob("file_"+picSize)!=null){
       
             try{
             InputStream blobInputStream=rs.getBlob("file_"+picSize).getBinaryStream();
           //  response.setHeader("Content-length",rs.getBlob("file_small").length()+"");
             input = new BufferedInputStream(blobInputStream, DEFAULT_BUFFER_SIZE);
             output=new BufferedOutputStream(response.getOutputStream(),DEFAULT_BUFFER_SIZE);
              for (int length = 0; (length = input.read(buffer)) > 0;) {
                 output.write(buffer, 0, length);
                 }
             output.flush();
             }catch(Exception e){}
         }
    
         else {
            rs.close();
             rs=statement.executeQuery("select file from user_file where user_name=\""
                +user+"\" and folder_path=\""+folderPath+"\"and file_name=\""
                 +picName+"\"");
             if(rs!=null&&rs.next()){
             try{
             InputStream blobInputStream=rs.getBlob("file").getBinaryStream();
            SeekableStream seekableImageStream = SeekableStream.wrapInputStream(blobInputStream, true);
            RenderedOp originalImage = JAI.create(JAI_STREAM_ACTION, seekableImageStream);
            ((OpImage) originalImage.getRendering()).setTileCache(null);
            int origImageWidth = originalImage.getWidth();
            int origImageHeight= originalImage.getHeight();
            double ratio=(double)origImageWidth/(double)origImageHeight;
            double imageWidth=(double)origImageWidth;
             double imageHeight=(double)origImageHeight;
             double scale = 1.0;
             if(ratio>1.0)
             {
                 if(picSize.equals("small")) imageWidth=150.0;
                 if(picSize.equals("big")) imageWidth=800.0;
                     //      imageHeight=112.0;
                 scale = imageWidth/(double)origImageWidth;
                 } else {
           //       imageWidth=84;
                 if(picSize.equals("small")) imageHeight=112.0;
                 if(picSize.equals("big")) imageHeight=800.0;
                 scale = imageHeight/(double)origImageHeight;
                   }
            // now resize the image
            if(scale>1.0) scale=1.0;
            ParameterBlock paramBlock = new ParameterBlock();
            paramBlock.addSource(originalImage); // The source image
            paramBlock.add(scale); // The xScale
            paramBlock.add(scale); // The yScale
            paramBlock.add(0.0); // The x translation
            paramBlock.add(0.0); // The y translation
            RenderingHints qualityHints = new RenderingHints(RenderingHints.KEY_RENDERING,
                  RenderingHints.VALUE_RENDER_QUALITY);
            RenderedOp resizedImage = JAI.create(JAI_SUBSAMPLE_AVERAGE_ACTION, paramBlock, qualityHints);
            // lastly, write the newly-resized image to an output stream, in a specific encoding
            ByteArrayOutputStream encoderOutputStream = new ByteArrayOutputStream();
            JAI.create(JAI_ENCODE_ACTION, resizedImage, encoderOutputStream, JAI_ENCODE_FORMAT_JPEG, null);     
            // Export to Byte Array
            byte[] resizedImageByteArray = encoderOutputStream.toByteArray();
            
            response.setHeader("Content-length",resizedImageByteArray.length+"");
            response.getOutputStream().write(resizedImageByteArray);
            response.getOutputStream().flush();
            rs.close();
            String query = "UPDATE user_file SET file_"+picSize+" = ? WHERE user_name=\""
                +user+"\" and folder_path=\""+folderPath+"\"and file_name=\""
                 +picName+"\"";
            PreparedStatement pstmt = con.prepareStatement(query);
           pstmt.setBinaryStream(1,new ByteArrayInputStream(resizedImageByteArray),resizedImageByteArray.length);
           pstmt.execute();
           pstmt.close();
            }catch(Exception e){}
             }
             
             }
             rs.close();
             System.gc();
             statement.close();
             statement=null;
             try{if(!con.isClosed())
             con.close();
             con=null;}
           catch(SQLException e){}
            }
            catch(Exception e){}
            finally{
            	if(statement!=null){
            		try{statement.close();}
            		catch(Exception e){}
            		statement=null;}
            	if(con!=null){
            		try{con.close();}
            		catch(Exception e){}
            		con=null;}
            	
            }
            
        }
    }

}
