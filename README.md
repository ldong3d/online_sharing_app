# oldwebapp

A family website first written in 2010 as a Java web programming exercise and
moved to Maven and Spring MVC in 2025. Signed-in users get:

- **File storage**: upload files into a folder tree, then copy, move, rename,
  delete, share, and download them as a zip.
- **Picture viewing**: thumbnails and full-size views of uploaded pictures,
  resized on demand and cached in the database, with 90° rotation.
- **Blog**: write, edit, search, and delete posts.
- **Login page with current weather**, from the [Open-Meteo](https://open-meteo.com/) API.
- **Registration** for new accounts.
- **English / Chinese** text on the file pages.

## Tech stack

| Area | What's used |
|---|---|
| Language | Java 8 (source/target), runs on newer JDKs |
| Web | Spring MVC 4.3 (XML config), JSP + JSTL, Servlet 4.0 API |
| Server | Apache Tomcat; login is container-managed FORM auth |
| Database | MySQL, through raw JDBC and JSTL `<sql:*>` tags in JSPs |
| Front end | AngularJS 1.8 on every page (JSPs hold markup only), legacy Flex `.swf` |
| Other libraries | Gson (JSON), commons-fileupload, JavaMail, commons-httpclient 3 |
| Build and tests | Maven (WAR), JUnit 4, Mockito 4, spring-test |

## Project layout

```
src/main/java/mypackage/
  controller/            Spring @Controllers and older plain servlets
  model/                 Weather classes (WeatherInfo calls Open-Meteo)
src/main/resources/
  database.ddl           MySQL schema and setup notes
src/main/webapp/
  WEB-INF/web.xml        DispatcherServlet, FORM login, security constraints, JNDI refs
  WEB-INF/spring-servlet.xml   component scan, view resolver, DataSources, WeatherInfo bean
  WEB-INF/views/*.jsp    pages (several still hold SQL and page logic)
  META-INF/context.xml   Tomcat JNDI DataSources (jdbc/MySQLDB, jdbc/MyWEBDB)
  css/ js/ images/ flex/ static assets
  photo/                 static photo gallery pictures (placeholder images)
src/test/java/mypackage/ unit tests for every controller and model class
```

### Main URLs

| URL | Handler | Purpose |
|---|---|---|
| `/login` | `loginController` | Login page (AngularJS, `js/login.js`); the form posts to Tomcat's `j_security_check` |
| `/weather/current` | `WeatherController` | Current weather as JSON for the login page (open without login) |
| `/register` (GET) | `RegisterController` | Sign-up page (AngularJS, `js/register.js`), checks the form in the browser |
| `/register` (POST, JSON) | `RegisterController` | Creates the account; returns `{"success":…,"errors":[…]}` with 200, 400, 409 or 500 |
| `/index` | `IndexController` | Home page / file manager (AngularJS, `js/index.js`) |
| `/files/*` | `FileController` | File manager JSON API: list, new folder, rename, remove, share, move, copy |
| `/logout` | `LogoutController` | End the session |
| `/upload` (GET) | `UploadController` | Upload page (AngularJS, `js/upload.js`) |
| `/upload/folders` | `UploadController` | The user's folder tree as JSON |
| `/upload` (POST) | `UploadController` | Stores one file: raw body, URL-encoded name in `X-File-Name`; returns JSON |
| `/download.do` | `DownloadController` | Zip selected files and folders |
| `/getpicture.do` | `PictureController` | Resized or rotated picture bytes |
| `/viewthumbnail.do`, `/viewpicture.do` | `ViewThumbnailController`, `ViewPictureController` | Thumbnail and picture pages (AngularJS) |
| `/pictures` | `ViewThumbnailController` | A folder's subfolders and `.jpg` pictures as JSON |
| `/thumbnail.do`, `/showpic.do` | `GalleryController` | Static photo gallery: albums, thumbnails, pictures (AngularJS, `js/gallery.js`) |
| `/gallery/albums`, `/gallery/album` | `GalleryController` | Gallery albums and their pictures as JSON, read from the `photo/` folder |
| `/blog.do`, `/blogpost.do` | `BlogController` | Blog list and post pages (AngularJS) |
| `/public/publicshare.do`, `/public/publicviewthumbnail.do`, `/public/publicviewpicture.do` | `PublicController` | Public share pages, open without login (`?p1=` folder, `?p2=` owner) |
| `/public/files`, `/public/pictures`, `/public/picture`, `/public/download` | `PublicController` | Shared files as JSON, picture bytes and zip downloads; only items marked Public |
| `/blog/posts`, `/blog/post` | `BlogController` | Blog posts as JSON: list by date or title search; get, create (POST), change (PUT), delete |

## Data storage

There are two MySQL databases (see `src/main/resources/database.ddl`):

- **`authority`**: `users`, `roles`, `user_roles`. Tomcat's login uses these.
  Every registered user gets the role `tomcat`, which `web.xml` requires.
- **`mywebdb`**: `user_folder` (the folder tree), `user_file` (file contents),
  `user_blog` (posts).

Files under 20 MB are stored in `user_file.file` as a `LONGBLOB`. Larger files
are written to `c:\mywebdb\upload\<user>\<folder>`, and only their path is
stored. Resized pictures are cached in `file_small` (150 px) and `file_big`
(800 px).

## Running locally

1. **MySQL**: create the databases and tables with `database.ddl`. Read the
   notes at the top of that file about `secure_file_priv` and the BLOB column sizes.
2. **Database credentials**: set the URL, user, and password in
   `WEB-INF/spring-servlet.xml` (`webDataSource`, `authDataSource`) and
   `META-INF/context.xml`. Use a dedicated MySQL user, not `root`.
3. **Tomcat login**: configure a `DataSourceRealm` in Tomcat that reads
   `users` and `user_roles` from `jdbc/MySQLDB`. The realm isn't in this repo.
   Put the MySQL JDBC driver in Tomcat's `lib/` folder.
4. **Build and deploy**:
   ```sh
   mvn package          # builds target/oldwebapp.war
   ```
   Copy the WAR to Tomcat's `webapps/`. The app is served at `/oldwebapp`.

## Tests

```sh
mvn test
```

There are unit tests for every controller and model class. They replace JDBC,
JavaMail, and HTTP with Mockito mocks, so they don't need MySQL, a mail server,
or network access. `WeatherInfoTest` runs against a local stub HTTP server.
Surefire runs the tests with `-Djava.awt.headless=true` so the image tests
work without a display.

## Future development

Planned features:

- **File sharing**
  - Share files and folders publicly with a link anyone can open, no account needed.
  - Share with selected friends only, with view or download permission.
  - Set an expiry date on a share, or revoke it at any time.
- **Friends**
  - Send, accept, and decline friend requests; manage a friends list.
  - See what friends have shared with you in one place.
- **Chat with friends**
  - One-to-one and group chat with friends, updating in real time (WebSocket).
  - Send files and pictures from your storage in a chat.
  - Unread message counts and notifications.
- **Photo albums**: Build albums from uploaded pictures and share them with friends or the public.
- **Blog sharing**: Make posts public, private, or friends-only, and let friends comment.
- **Account management**: Edit your profile, change or reset your password.
