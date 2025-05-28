package mypackage.controller;

import java.io.IOException;
import java.io.InputStream;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.ServletException;

import javax.naming.InitialContext;
import javax.naming.Context;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

import java.sql.Connection;
import java.sql.Statement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.PreparedStatement;
import java.awt.image.AffineTransformOp;
import java.awt.image.BufferedImage;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;

import javax.imageio.ImageIO;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;

/**
 *
 * @author Carol Smith
 */

@Controller
public class PictureController {
	/**
	 * * The JAI.create action name for handling a resizing using a subsample
	 * averaging technique.
	 */
	/** * The http content type/mime-type for JPEG images. */
	private static final String JPEG_CONTENT_TYPE = "image/jpeg";
	private int mMaxWidth = 800;
	private int mMaxWidthThumbnail = 150;
	private static final int DEFAULT_BUFFER_SIZE = 10240;

	@Autowired
	@Qualifier("webDataSource")
	private DataSource ds;

	@RequestMapping(value = "/getpicture.do", method = RequestMethod.GET)
	public void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		request.setCharacterEncoding("UTF-8");
		response.setCharacterEncoding("UTF-8");
		response.setContentType(JPEG_CONTENT_TYPE);

		Connection con = null;
		Statement statement = null;
		ResultSet rs;
		// ResultSet rs1;
		// ResultSet rs2;
		String folderPath = request.getParameter("folderpath");
		if (folderPath == null || folderPath.equals(""))
			folderPath = "home";
		String user = request.getRemoteUser();
		String picName = request.getParameter("pic");
		String picSize = request.getParameter("size");
		String isRotate = request.getParameter("rotate");
		byte[] buffer = new byte[DEFAULT_BUFFER_SIZE];
		int width = 0;
		int height = 0;
		if (picSize.equals("small")) {
			width = mMaxWidthThumbnail;
		} else {
			width = mMaxWidth;
		}

		if (picName != null && (!picName.equals(""))) {

			try {
				con = ds.getConnection();
				statement = con.createStatement();

				if (isRotate != null && isRotate.equals("true")) {

					rs = statement.executeQuery("select file_" + picSize + " from user_file where user_name=\"" + user
							+ "\" and folder_path=\"" + folderPath + "\"and file_name=\"" + picName + "\"");
					if (rs != null && rs.next() && rs.getBlob("file_" + picSize) != null) {
						try {
							InputStream blobInputStream = rs.getBlob("file_" + picSize).getBinaryStream();
							BufferedImage image = ImageIO.read(blobInputStream);

							int w = image.getWidth();
							int h = image.getHeight();

							// Define rotation angle (in radians)
							double angle = Math.toRadians(90); // Rotate 90 degrees clockwise

							// Create AffineTransform
							AffineTransform at = new AffineTransform();
							
							at.translate(h / 2, w / 2);
							at.rotate(angle,0, 0);
							at.translate(-w / 2, -h / 2);

							// Rotate around the center of the image
							//transform.rotate(angle, w/2.0, h/2.0);

							// Create AffineTransformOp
							AffineTransformOp op = new AffineTransformOp(at, AffineTransformOp.TYPE_BILINEAR);

							// Create a new BufferedImage for the rotated image
							BufferedImage rotatedImage = new BufferedImage(h, w, image.getType());

							// Apply the transformation
							op.filter(image, rotatedImage);

							ByteArrayOutputStream outputStream = new ByteArrayOutputStream();

							// Write the image to the OutputStream in JPEG format
							boolean success = ImageIO.write(rotatedImage, "jpg", outputStream);
							if (success) {
								// Get the image data as a byte array
								byte[] imageData = outputStream.toByteArray();

								// Export to Byte Array

								response.setHeader("Content-length", imageData.length + "");
								response.getOutputStream().write(imageData);
								response.getOutputStream().flush();
								rs.close();
								String query = "UPDATE user_file SET file_" + picSize + " = ? WHERE user_name=\"" + user
										+ "\" and folder_path=\"" + folderPath + "\"and file_name=\"" + picName + "\"";
								PreparedStatement pstmt = con.prepareStatement(query);
								pstmt.setBinaryStream(1, new ByteArrayInputStream(imageData), imageData.length);
								pstmt.execute();
								pstmt.close();
								
								/*
								 * //create thumbnail from rotated image
								 * 
								 * float ratio = (float)rotatedImage.getWidth()/(float)rotatedImage.getHeight();
								 * int thumbNail_w = mMaxWidthThumbnail; int thumbNail_h =
								 * (int)((float)thumbNail_w/ratio); BufferedImage thumbNailImage = new
								 * BufferedImage(thumbNail_w, thumbNail_h, rotatedImage.getType()); Graphics2D g
								 * = thumbNailImage.createGraphics();
								 * 
								 * g.drawImage(rotatedImage, 0, 0, thumbNail_w, thumbNail_h, null); g.dispose();
								 * 
								 * // Create a ByteArrayOutputStream to hold the image data
								 * ByteArrayOutputStream thumbNailOutputStream = new ByteArrayOutputStream();
								 * 
								 * // Write the image to the OutputStream in JPEG format boolean
								 * thumbNailSuccess = ImageIO.write(thumbNailImage, "jpg",
								 * thumbNailOutputStream);
								 * 
								 * if (thumbNailSuccess) { // Get the image data as a byte array byte[]
								 * thumbNailData = thumbNailOutputStream.toByteArray();
								 * 
								 * // Export to Byte Array
								 * 
								 * 
								 * String thumbNailQuery =
								 * "UPDATE user_file SET file_small = ? WHERE user_name=\"" + user +
								 * "\" and folder_path=\"" + folderPath + "\"and file_name=\"" + picName + "\"";
								 * PreparedStatement thumbNailpstmt = con.prepareStatement(thumbNailQuery);
								 * thumbNailpstmt.setBinaryStream(1, new ByteArrayInputStream(thumbNailData),
								 * thumbNailData.length); pstmt.execute(); pstmt.close(); }
								 */
							}

						} catch (Exception e) {

						}

					}

				} else {

					// statement =
					// con.createStatement(ResultSet.TYPE_FORWARD_ONLY,ResultSet.CONCUR_READ_ONLY);
					// statement.setFetchSize(Integer.MIN_VALUE);
					BufferedInputStream input = null;
					BufferedOutputStream output = null;
					rs = statement.executeQuery("select file_" + picSize + " from user_file where user_name=\"" + user
							+ "\" and folder_path=\"" + folderPath + "\"and file_name=\"" + picName + "\"");
					if (rs != null && rs.next() && rs.getBlob("file_" + picSize) != null) {

						try {
							InputStream blobInputStream = rs.getBlob("file_" + picSize).getBinaryStream();
							// response.setHeader("Content-length",rs.getBlob("file_small").length()+"");
							input = new BufferedInputStream(blobInputStream, DEFAULT_BUFFER_SIZE);
							output = new BufferedOutputStream(response.getOutputStream(), DEFAULT_BUFFER_SIZE);
							for (int length = 0; (length = input.read(buffer)) > 0;) {
								output.write(buffer, 0, length);
							}
							output.flush();
						} catch (Exception e) {
						}
					}

					else {
						rs.close();
						rs = statement.executeQuery("select file from user_file where user_name=\"" + user
								+ "\" and folder_path=\"" + folderPath + "\"and file_name=\"" + picName + "\"");
						if (rs != null && rs.next()) {
							try {
								InputStream blobInputStream = rs.getBlob("file").getBinaryStream();
								BufferedImage image = ImageIO.read(blobInputStream); // c
								float ratio = ((float) (image.getWidth())) / ((float) (image.getHeight()));
								height = Math.round(width / ratio);

								BufferedImage resizedImage = new BufferedImage(width, height, image.getType());
								Graphics2D g = resizedImage.createGraphics();

								g.drawImage(image, 0, 0, width, height, null);
								g.dispose();

								// Create a ByteArrayOutputStream to hold the image data
								ByteArrayOutputStream outputStream = new ByteArrayOutputStream();

								// Write the image to the OutputStream in JPEG format
								boolean success = ImageIO.write(resizedImage, "jpg", outputStream);

								if (success) {
									// Get the image data as a byte array
									byte[] imageData = outputStream.toByteArray();

									// Export to Byte Array

									response.setHeader("Content-length", imageData.length + "");
									response.getOutputStream().write(imageData);
									response.getOutputStream().flush();
									rs.close();
									String query = "UPDATE user_file SET file_" + picSize + " = ? WHERE user_name=\""
											+ user + "\" and folder_path=\"" + folderPath + "\"and file_name=\""
											+ picName + "\"";
									PreparedStatement pstmt = con.prepareStatement(query);
									pstmt.setBinaryStream(1, new ByteArrayInputStream(imageData), imageData.length);
									pstmt.execute();
									pstmt.close();
								}
							} catch (Exception e) {
							}
						}

					}
					rs.close();
					System.gc();
					statement.close();
					statement = null;
					try {
						if (!con.isClosed())
							con.close();
						con = null;
					} catch (SQLException e) {
					}
				}
			} catch (Exception e) {
			} finally {
				if (statement != null) {
					try {
						statement.close();
					} catch (Exception e) {
					}
					statement = null;
				}
				if (con != null) {
					try {
						con.close();
					} catch (Exception e) {
					}
					con = null;
				}

			}

		}
	}

}
