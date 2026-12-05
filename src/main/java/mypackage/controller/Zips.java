package mypackage.controller;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.sql.Blob;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.springframework.util.StreamUtils;

/** Writing user_file rows into the zip downloads of /download.do and /public/download. */
final class Zips {

	/** Entry names are written in GB2312, as the old downloads did, so Chinese names open correctly on Chinese Windows. */
	static final Charset ENTRY_NAMES = Charset.forName("GB2312");

	private Zips() {
	}

	/** attachment; filename="name.zip"; filename*=UTF-8''name.zip (the second form keeps non-ASCII names). */
	static String contentDisposition(String name) throws UnsupportedEncodingException {
		String encoded = URLEncoder.encode(name, "UTF-8").replace("+", "%20");
		return "attachment; filename=\"" + encoded + ".zip\"; filename*=UTF-8''" + encoded + ".zip";
	}

	/**
	 * Adds the current row (columns file_size and file) as one entry. Files under 20 MB are
	 * in the database; larger ones are on disk under UploadController.BASE_DIR.
	 */
	static void addEntry(ZipOutputStream zip, String entry, ResultSet rs, String user, String folderPath, String fileName)
			throws SQLException, IOException {
		if (rs.getLong("file_size") < UploadController.DISK_THRESHOLD) {
			Blob blob = rs.getBlob("file");
			if (blob == null) {
				return;
			}
			zip.putNextEntry(new ZipEntry(entry));
			try (InputStream in = blob.getBinaryStream()) {
				StreamUtils.copy(in, zip);
			}
		} else {
			File onDisk = FileController.onDisk(user, folderPath, fileName);
			if (!onDisk.isFile()) {
				return;
			}
			zip.putNextEntry(new ZipEntry(entry));
			Files.copy(onDisk.toPath(), zip);
		}
		zip.closeEntry();
	}
}
