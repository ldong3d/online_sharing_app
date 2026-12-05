package mypackage.controller;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.Charset;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** Reads a zip produced by the download controllers into entry name to content. */
final class ZipContents {

	private ZipContents() {
	}

	static Map<String, String> read(byte[] zip) throws IOException {
		// ZipInputStream quietly reports 0 entries for any non-zip input (even an empty
		// response), so first insist on a real zip: it must end with the
		// end-of-central-directory record "PK\5\6" (22 bytes, no comment).
		int eocd = zip.length - 22;
		if (eocd < 0 || zip[eocd] != 'P' || zip[eocd + 1] != 'K' || zip[eocd + 2] != 5 || zip[eocd + 3] != 6) {
			throw new AssertionError("response is not a complete zip file (" + zip.length + " bytes)");
		}
		Map<String, String> entries = new LinkedHashMap<String, String>();
		ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(zip), Charset.forName("GB2312"));
		try {
			ZipEntry entry;
			while ((entry = in.getNextEntry()) != null) {
				ByteArrayOutputStream content = new ByteArrayOutputStream();
				byte[] buffer = new byte[1024];
				for (int n; (n = in.read(buffer)) > 0;) {
					content.write(buffer, 0, n);
				}
				entries.put(entry.getName(), content.toString("UTF-8"));
			}
		} finally {
			in.close();
		}
		return entries;
	}
}
