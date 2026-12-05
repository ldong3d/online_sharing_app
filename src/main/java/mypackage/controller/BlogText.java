package mypackage.controller;

/**
 * Blog titles and text have always been stored HTML-escaped (the old JSPs ran
 * convertInputString before saving). New posts are stored the same way so old and
 * new rows match; the JSON API sends and receives plain text and AngularJS escapes
 * it when displaying.
 */
final class BlogText {

	private BlogText() {
	}

	/** Same escaping as the old JSPs' convertInputString. */
	static String encode(String s) {
		if (s == null) {
			return "";
		}
		return s.replace("\"", "&#034;").replace("'", "&#039;").replace("<", "&lt;").replace(">", "&gt;")
				.replace("\\", "&#92;");
	}

	/** Reverses {@link #encode}. */
	static String decode(String s) {
		if (s == null) {
			return "";
		}
		return s.replace("&#92;", "\\").replace("&gt;", ">").replace("&lt;", "<").replace("&#039;", "'")
				.replace("&#034;", "\"");
	}
}
