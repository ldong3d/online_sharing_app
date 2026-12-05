package mypackage.controller;

import jakarta.servlet.http.HttpServletRequest;

/** The page language (en or ch), chosen with ?lang= and remembered in the session. */
final class Language {

	private Language() {
	}

	/** Applies ?lang=en|ch to the session and returns the language to use (en by default). */
	static String remember(HttpServletRequest request) {
		String lang = request.getParameter("lang");
		if ("ch".equals(lang) || "en".equals(lang)) {
			request.getSession().setAttribute("lang", lang);
			return lang;
		}
		Object saved = request.getSession().getAttribute("lang");
		return "ch".equals(saved) ? "ch" : "en";
	}
}
