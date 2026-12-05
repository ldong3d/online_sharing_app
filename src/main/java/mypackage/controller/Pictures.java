package mypackage.controller;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import javax.imageio.ImageIO;

/** Resizing and rotating the JPEG pictures that /getpicture.do and /public/picture serve. */
final class Pictures {

	/** Thumbnails ("small") and the picture page ("big") are this many pixels wide. */
	static final int SMALL_WIDTH = 150;
	static final int BIG_WIDTH = 800;

	private Pictures() {
	}

	/** Scales to the given width keeping the shape; null if the bytes are not a picture. */
	static byte[] resize(byte[] original, int width) throws IOException {
		BufferedImage image = read(original);
		if (image == null) {
			return null;
		}
		int height = Math.max(1, Math.round(width * (float) image.getHeight() / image.getWidth()));
		BufferedImage resized = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
		Graphics2D g = resized.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		g.drawImage(image, 0, 0, width, height, null);
		g.dispose();
		return jpeg(resized);
	}

	/** Turns the picture 90 degrees clockwise; null if the bytes are not a picture. */
	static byte[] rotateClockwise(byte[] original) throws IOException {
		BufferedImage image = read(original);
		if (image == null) {
			return null;
		}
		int w = image.getWidth();
		int h = image.getHeight();
		BufferedImage rotated = new BufferedImage(h, w, BufferedImage.TYPE_INT_RGB);
		Graphics2D g = rotated.createGraphics();
		AffineTransform turn = new AffineTransform();
		turn.translate(h, 0);
		turn.rotate(Math.toRadians(90));
		g.drawImage(image, turn, null);
		g.dispose();
		return jpeg(rotated);
	}

	private static BufferedImage read(byte[] bytes) throws IOException {
		return bytes == null ? null : ImageIO.read(new ByteArrayInputStream(bytes));
	}

	private static byte[] jpeg(BufferedImage image) throws IOException {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		ImageIO.write(image, "jpg", out);
		return out.toByteArray();
	}
}
