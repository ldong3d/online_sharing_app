package mypackage.controller;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.io.support.ResourcePatternResolver;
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
 * under static/photo/ (packed into the app's jar); each holds 1.jpg, 2.jpg, ... with
 * thumbnails in icon/icon1.jpg, ... and a cover picture icon.jpg.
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

	private final ResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();

	/** Where the albums are; tests point it at a temporary folder ("file:/tmp/.../"). */
	private String photoLocation = "classpath:static/photo/";

	@RequestMapping(value = "/thumbnail.do", method = RequestMethod.GET)
	public String getAlbumPage() {
		return "displaythumbnail";
	}

	@RequestMapping(value = "/showpic.do", method = RequestMethod.GET)
	public String getPicturePage() {
		return "displaypicture";
	}

	/** All albums with at least one file, the old gallery's albums first, each with its title and cover. */
	@RequestMapping(value = "/gallery/albums", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public Map<String, Object> albums() throws IOException {
		Set<String> found = new LinkedHashSet<String>();
		for (Resource file : resolver.getResources(photoLocation + "*/*")) {
			String album = parentFolderName(file);
			if (file.isReadable() && album != null && ALBUM_NAME.matcher(album).matches()) {
				found.add(album);
			}
		}
		List<String> names = new ArrayList<String>(found);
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
			album.put("cover", exists(name + "/icon.jpg") ? "icon.jpg" : null);
			albums.add(album);
		}
		Map<String, Object> body = new LinkedHashMap<String, Object>();
		body.put("albums", albums);
		return body;
	}

	/** The album's numbered pictures in order, each with its thumbnail when there is one. */
	@RequestMapping(value = "/gallery/album", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> album(@RequestParam("album") String name) throws IOException {
		Resource[] files = ALBUM_NAME.matcher(name).matches() ? resolver.getResources(photoLocation + name + "/*")
				: new Resource[0];
		if (files.length == 0) {
			Map<String, Object> body = new LinkedHashMap<String, Object>();
			body.put("error", "No such album");
			return new ResponseEntity<Map<String, Object>>(body, HttpStatus.NOT_FOUND);
		}
		List<String> pictureNames = new ArrayList<String>();
		for (Resource file : files) {
			String fileName = file.getFilename();
			if (fileName != null && PICTURE.matcher(fileName).matches() && file.isReadable()) {
				pictureNames.add(fileName);
			}
		}
		Collections.sort(pictureNames, new Comparator<String>() {
			@Override
			public int compare(String a, String b) {
				return Long.compare(number(a), number(b));
			}
		});
		List<Map<String, Object>> pictures = new ArrayList<Map<String, Object>>();
		for (String fileName : pictureNames) {
			String icon = "icon/icon" + number(fileName) + ".jpg";
			Map<String, Object> picture = new LinkedHashMap<String, Object>();
			picture.put("name", fileName);
			picture.put("icon", exists(name + "/" + icon) ? icon : null);
			pictures.add(picture);
		}
		Map<String, Object> body = new LinkedHashMap<String, Object>();
		body.put("album", name);
		body.put("title", title(name));
		body.put("pictures", pictures);
		return new ResponseEntity<Map<String, Object>>(body, HttpStatus.OK);
	}

	private boolean exists(String path) {
		Resource resource = resolver.getResource(photoLocation + path);
		return resource.exists() && resource.isReadable();
	}

	/** ".../photo/alice/icon.jpg" -> "alice" */
	private static String parentFolderName(Resource file) throws IOException {
		String url = file.getURL().toString();
		if (url.endsWith("/")) {
			return null; // a folder, not a file
		}
		String parent = url.substring(0, url.lastIndexOf('/'));
		return parent.substring(parent.lastIndexOf('/') + 1);
	}

	private static long number(String fileName) {
		Matcher m = PICTURE.matcher(fileName);
		return m.matches() ? Long.parseLong(m.group(1)) : Long.MAX_VALUE;
	}

	private static String title(String name) {
		String title = TITLES.get(name);
		return title != null ? title : name.toUpperCase();
	}
}
