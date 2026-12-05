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
