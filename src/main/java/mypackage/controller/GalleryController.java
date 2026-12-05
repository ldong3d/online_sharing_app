package mypackage.controller;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.servlet.ServletContext;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * The static photo gallery (AngularJS, see js/gallery.js). Albums are the folders
 * under the web app's photo/ folder; each holds 1.jpg, 2.jpg, ... with thumbnails in
 * icon/icon1.jpg, ... and a cover picture icon.jpg.
 */
@Controller
public class GalleryController {

	private static final Pattern ALBUM_NAME = Pattern.compile("^[A-Za-z0-9_-]+$");
	private static final Pattern PICTURE = Pattern.compile("^(\\d+)\\.jpg$", Pattern.CASE_INSENSITIVE);

	/** Titles the old gallery showed; other albums show their folder name in capitals. */
	private static final Map<String, String> TITLES = new LinkedHashMap<String, String>();
	static {
		TITLES.put("old", "OLD MEMORY");
		TITLES.put("family", "FAMILY ALBUM");
		TITLES.put("alice", "ALICE'S PIC");
		TITLES.put("bob", "BOB'S PIC");
		TITLES.put("carol", "CAROL'S PIC");
	}

	@Autowired(required = false)
	private ServletContext servletContext;

	/** Set by tests; otherwise the web app's photo/ folder. */
	private File photoRoot;

	@RequestMapping(value = "/thumbnail.do", method = RequestMethod.GET)
	public String getAlbumPage() {
		return "displaythumbnail";
	}

	@RequestMapping(value = "/showpic.do", method = RequestMethod.GET)
	public String getPicturePage() {
		return "displaypicture";
	}

	/** All albums, in the old gallery's order first, each with its title and cover. */
	@RequestMapping(value = "/gallery/albums", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public Map<String, Object> albums() {
		List<String> names = new ArrayList<String>();
		File[] dirs = photoRoot().listFiles();
		if (dirs != null) {
			for (File dir : dirs) {
				if (dir.isDirectory() && ALBUM_NAME.matcher(dir.getName()).matches()) {
					names.add(dir.getName());
				}
			}
		}
		final List<String> known = new ArrayList<String>(TITLES.keySet());
		Collections.sort(names, new Comparator<String>() {
			@Override
			public int compare(String a, String b) {
				int ia = known.indexOf(a);
				int ib = known.indexOf(b);
				if (ia >= 0 || ib >= 0) {
					return (ia < 0 ? Integer.MAX_VALUE : ia) - (ib < 0 ? Integer.MAX_VALUE : ib);
				}
				return a.compareToIgnoreCase(b);
			}
		});
		List<Map<String, Object>> albums = new ArrayList<Map<String, Object>>();
		for (String name : names) {
			Map<String, Object> album = new LinkedHashMap<String, Object>();
			album.put("album", name);
			album.put("title", title(name));
			album.put("cover", new File(new File(photoRoot(), name), "icon.jpg").isFile() ? "icon.jpg" : null);
			albums.add(album);
		}
		Map<String, Object> body = new LinkedHashMap<String, Object>();
		body.put("albums", albums);
		return body;
	}

	/** The album's numbered pictures in order, each with its thumbnail when there is one. */
	@RequestMapping(value = "/gallery/album", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> album(@RequestParam("album") String name) {
		File dir = new File(photoRoot(), name);
		if (!ALBUM_NAME.matcher(name).matches() || !dir.isDirectory()) {
			Map<String, Object> body = new LinkedHashMap<String, Object>();
			body.put("error", "No such album");
			return new ResponseEntity<Map<String, Object>>(body, HttpStatus.NOT_FOUND);
		}
		List<File> files = new ArrayList<File>();
		String[] names = dir.list();
		for (String file : names == null ? new String[0] : names) {
			if (PICTURE.matcher(file).matches() && new File(dir, file).isFile()) {
				files.add(new File(dir, file));
			}
		}
		Collections.sort(files, new Comparator<File>() {
			@Override
			public int compare(File a, File b) {
				return Long.compare(number(a.getName()), number(b.getName()));
			}
		});
		List<Map<String, Object>> pictures = new ArrayList<Map<String, Object>>();
		for (File file : files) {
			String icon = "icon/icon" + number(file.getName()) + ".jpg";
			Map<String, Object> picture = new LinkedHashMap<String, Object>();
			picture.put("name", file.getName());
			picture.put("icon", new File(dir, icon).isFile() ? icon : null);
			pictures.add(picture);
		}
		Map<String, Object> body = new LinkedHashMap<String, Object>();
		body.put("album", name);
		body.put("title", title(name));
		body.put("pictures", pictures);
		return new ResponseEntity<Map<String, Object>>(body, HttpStatus.OK);
	}

	private static long number(String fileName) {
		Matcher m = PICTURE.matcher(fileName);
		return m.matches() ? Long.parseLong(m.group(1)) : Long.MAX_VALUE;
	}

	private static String title(String name) {
		String title = TITLES.get(name);
		return title != null ? title : name.toUpperCase();
	}

	private File photoRoot() {
		if (photoRoot != null) {
			return photoRoot;
		}
		String path = servletContext == null ? null : servletContext.getRealPath("/photo");
		return new File(path == null ? "photo" : path);
	}
}
