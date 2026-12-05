package mypackage.controller;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.apache.commons.io.FileUtils;

/**
 * The controllers keep files of 20 MB and over under a hard-coded folder,
 * BASE_DIR/&lt;user&gt;/... (c:/mywebdb/upload on Windows; a relative "c:/mywebdb/upload"
 * folder on Linux). Tests use a random user name, so they can never touch a real
 * user's files, and {@link #cleanUp()} removes that user's folder plus any parent
 * folders the test run created.
 */
final class UploadDirFixture {

	static final String BASE_DIR = "c:" + File.separator + "mywebdb" + File.separator + "upload";

	final String user = "unittest-" + UUID.randomUUID();
	private final List<File> createdParents = new ArrayList<File>();

	UploadDirFixture() {
		for (File dir = new File(BASE_DIR); dir != null; dir = dir.getParentFile()) {
			if (!dir.exists()) {
				createdParents.add(dir); // deepest first
			}
		}
	}

	File userDir() {
		return new File(BASE_DIR, user);
	}

	File file(String folder, String name) {
		return new File(new File(userDir(), folder), name);
	}

	void cleanUp() throws IOException {
		FileUtils.deleteDirectory(userDir());
		for (File dir : createdParents) {
			String[] left = dir.list();
			if (left != null && left.length == 0) {
				dir.delete();
			}
		}
	}
}
