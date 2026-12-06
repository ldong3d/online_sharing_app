# kanban_project

A family website first written in 2010 as a Java web programming exercise,
moved to Maven and Spring MVC in 2025, and now a Spring Boot app with an
AngularJS front end. Signed-in users get:

- **File storage**: upload files into a folder tree, then copy, move, rename,
  delete, share, and download them as a zip.
- **Sharing**: share files and folders publicly with a link, or share a folder
  with another user, who finds it under "Shared With Me" and can browse, view
  and download it (but not change it).
- **My Friends**: put other users in groups of friends (Family, Work, ...), add
  and remove friends, and share a folder or your blog with a whole group. A
  share follows the group: friends added later get access, friends removed lose
  it (and a removed friend's open blog page stops updating at once).
- **My Events**: book events and meetings with other users. Invite users, or a
  group of friends (everyone in it at the time); each invitee confirms or
  declines, and can change their answer. The organizer can cancel the event,
  which stays listed as cancelled. Events that overlap are flagged. Every status
  updates without reloading the page: answers, bookings and cancellations by
  others come in live, an event shows "Happening now" from its start and moves to
  the past events when it ends.
- **Picture viewing**: thumbnails and full-size views of uploaded pictures,
  resized on demand and cached in the database, with 90° rotation.
- **Blog**: write, edit, search, and delete posts, and share the whole blog
  with other users, who can read it (but not change it) from "Shared With Me".
  The editor saves by itself as you type, and open blog pages update live: readers
  see a post change as it is written, and new, renamed and deleted posts appear in
  the list without reloading. Undo and Redo (or Ctrl+Z / Ctrl+Y) step back and
  forth through every change made since you opened the blog: each save while
  writing, new posts, renames and deletes. Undo and Redo update other open blog
  pages live too, like any other change.
- **Project boards**: Kanban boards of cards in columns (To do, Doing, Done, or
  your own). The owner gives a board its own properties, each text, a number, a
  user or a date (e.g. Assignee and Due); every card has a value for each, and a
  column adds up its numbers. A user property is set to one of the board's
  members: its owner or anyone it is shared with. Drag cards
  between columns, or open one to change it. Share a board with other users so
  they can view it, or edit its cards; only the owner changes the columns,
  properties and sharing, renames or deletes the board. Boards update live for
  everyone who can view them: cards, columns and properties change on every open
  page as soon as anyone changes them, and a page is told at once if its board is
  deleted or no longer shared with that user. In an open card, text and number
  values save as you type, and someone else with the same card open sees them
  change as they are typed (except in a field they are changing themselves).
- **Login page with current weather**, from the [Open-Meteo](https://open-meteo.com/) API.
- **Registration** for new accounts.
- **English / Chinese** text on the file pages.

## Tech stack

| Area | What's used |
|---|---|
| Language | Java 17 or newer |
| App | Spring Boot 4.2 (Spring MVC 7) on embedded Tomcat, packaged as an executable JAR |
| Login | Spring Security 7: form login, BCrypt passwords, CSRF protection |
| Database | MySQL through HikariCP connection pools and plain JDBC (`PreparedStatement`); H2 for the `dev` profile and tests |
| Front end | AngularJS 1.8 on every page; the pages are static HTML that load their data as JSON |
| JSON | Gson |
| Build and tests | Maven, JUnit 5 and JUnit 4 (vintage engine), Mockito 5, MockMvc, Spring Security Test |

## Project layout

```
src/main/java/mypackage/
  OldWebApp.java           main class (starts the app)
  config/                  data sources, Spring Security, user lookup
  controller/              page controllers and the JSON APIs
  model/                   request/response classes and the weather model
src/main/resources/
  application.properties   settings: context path, databases, weather URL
  application-dev.properties  the "dev" profile (in-memory H2, demo user)
  db/dev-*.sql             tables for the dev profile
  database.ddl             MySQL schema and setup notes
  static/views/*.html      the pages (AngularJS)
  static/js/ css/ images/  scripts, styles, icons
  static/photo/            static photo gallery pictures (placeholder images)
src/test/java/mypackage/   unit tests per class, plus integration tests of the whole app
```

### Main URLs

| URL | Handler | Purpose |
|---|---|---|
| `/login` | `loginController` | Login page (AngularJS, `js/login.js`); the form posts to `/j_security_check` (Spring Security) |
| `/logout` (POST) | Spring Security | Ends the session and goes to the login page |
| `/weather/current` | `WeatherController` | Current weather as JSON for the login page (open without login) |
| `/register` (GET) | `RegisterController` | Sign-up page (AngularJS, `js/register.js`), checks the form in the browser |
| `/register` (POST, JSON) | `RegisterController` | Creates the account; returns `{"success":…,"errors":[…]}` with 200, 400, 409 or 500 |
| `/index` | `IndexController` | Home page / file manager (AngularJS, `js/index.js`) |
| `/files/*` | `FileController` | File manager JSON API: list, new folder, rename, remove, share, move, copy |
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
| `/files/grants`, `/files/grant`, `/files/revoke` | `FileController` | Share With User: who a folder is shared with; share it; stop sharing |
| `/shared.do` | `SharedController` | Shared With Me page (AngularJS, `js/shared.js`) |
| `/events.do`, `/events/list`, `/events/event`, `/events/reply`, `/events/cancel`, `/events/live` | `EventsController`, `EventStore` | My Events: your events (`?past=true` for the ones over); book (POST); confirm or decline (`{"answer"}`); the organizer cancels; live updates |
| `/friends.do`, `/friends/groups`, `/friends/group`, `/friends/member` | `FriendsController`, `FriendGroups` | My Friends: your groups; create, rename (PUT), delete a group; add and remove friends. `/files/grant` and `/blog/grant` (and revoke) take `group` instead of `user` to share with a group |
| `/shared/browse.do`, `/shared/viewthumbnail.do`, `/shared/viewpicture.do` | `SharedController` | Browse a folder shared with you (the share and picture pages in "shared" mode) |
| `/shared/list`, `/shared/files`, `/shared/pictures`, `/shared/picture`, `/shared/download` | `SharedController` | Folders shared with you as JSON, picture bytes and zips; checks access on every request |
| `/blog/posts`, `/blog/post` | `BlogController` | Blog posts as JSON: list by date or title search; get, create (POST), change (PUT), delete. `?owner=` reads a blog shared with you |
| `/blog/grants`, `/blog/grant`, `/blog/revoke` | `BlogController` | Share My Blog: who can read your blog; share it; stop sharing |
| `/blog/events` | `BlogController`, `LiveEvents` | Live updates: a Server-Sent Events stream of each save, rename and delete on a blog (`?owner=` for a shared one) |
| `/boards.do`, `/board.do?id=` | `BoardController` | Project boards: the list, and one board |
| `/boards/list`, `/boards/board`, `/boards/column`, `/boards/property`, `/boards/card` | `BoardController`, `BoardStore` | Boards as JSON: list; get, create (POST), rename (PUT), delete a board, and its columns, properties and cards. Each change answers with the whole board |
| `/boards/grants`, `/boards/grant`, `/boards/revoke` | `BoardController` | Share a board to view or to edit; stop sharing |
| `/boards/events` | `BoardController`, `LiveEvents` | Live updates: a Server-Sent Events stream of every change to a board (`?board=`, for anyone who can view it), or of your list of boards |

## Data storage

There are two MySQL databases (see `src/main/resources/database.ddl`):

- **`authority`**: `users`, `roles`, `user_roles`. Login and registration use these.
  Every registered user gets the role `tomcat`, which every page except the
  login, registration, weather and `/public/` ones requires.
- **`mywebdb`**: `user_folder` (the folder tree), `user_file` (file contents),
  `user_blog` (posts), `user_folder_grant` (folders shared with other users),
  `user_blog_grant` (blogs shared with other users); for project boards
  `user_board`, `board_column`, `board_property`, `board_card`, `board_value`
  (a card's value for a property: `number_value`, kept with 4 decimals, or
  `text_value` for text, a user's login name or a `yyyy-mm-dd` date) and `board_grant` (who it is shared with, and whether they can edit);
  for groups of friends `friend_group`, `friend_group_member`,
  `user_folder_group_grant` and `user_blog_group_grant` (a folder or blog
  shared with a group); for events `user_event` and `event_invite` (each
  invitee's answer: waiting, confirmed or declined).

`user_folder_grant`, `user_blog_grant`, and the board, friend group and event tables were added in
December 2026. On an existing MySQL database, create them with their
`create table` and `create index` statements in `database.ddl`.
A share follows the folder when it is renamed or moved, and is removed when the
folder is deleted.

Passwords are stored as BCrypt hashes (`{bcrypt}...`). Accounts from before the
Spring Boot move have plain-text passwords; those still work, and each is
replaced with a hash the next time that user logs in.

Files under 20 MB are stored in `user_file.file` as a `LONGBLOB`. Larger files
are written to `c:\mywebdb\upload\<user>\<folder>`, and only their path is
stored. Resized pictures are cached in `file_small` (150 px) and `file_big`
(800 px).

## Running locally

Try it without MySQL (in-memory databases, emptied when the app stops):

```sh
mvn spring-boot:run -Dspring-boot.run.profiles=dev
# or: mvn package && java -jar target/kanban_project.jar --spring.profiles.active=dev
```

Then open http://localhost:8080/kanban_project/ and log in as **demo** / **demo**.

With MySQL:

1. **MySQL**: create the databases and tables with `database.ddl`, and a MySQL
   user with access to just those two databases. Read the notes at the top of
   that file about `secure_file_priv` and the BLOB column sizes.
2. **Build**: `mvn package` builds `target/kanban_project.jar`.
3. **Run**, passing the MySQL login through the environment:
   ```sh
   DB_USERNAME=kanban_project DB_PASSWORD=... java -jar target/kanban_project.jar
   ```
   The database URLs and other settings are in `application.properties`; any of
   them can be overridden on the command line, e.g. `--server.port=9090`.

### Running with Docker

A development environment with MySQL, no local Java, Maven or MySQL needed:

```sh
docker compose up --build    # also after a code change, to rebuild the app
docker compose down          # stop; the data is kept
docker compose down -v       # stop and delete the data
```

Then open http://localhost:8080/kanban_project/ and log in as **demo** / **demo**.

- `Dockerfile` builds the JAR with Maven (tests skipped; run `mvn test` for those)
  and runs it on a Java 17 JRE.
- `docker-compose.yml` starts MySQL 8.4 (`db`) and the app (`app`). On its first
  start MySQL runs `docker/mysql/init/01-schema.sql`, which creates the
  `authority` and `mywebdb` databases with all the tables, the `kanban_project`
  login the app uses, and the demo user. After a schema change, run
  `docker compose down -v` so it runs again.
- MySQL is open to the host on `127.0.0.1:3307` (user `kanban_project`, password
  `kanban_project`). Files of 20 MB or more go to the `uploads` volume.
- Ports and passwords can be changed in a `.env` file: `APP_PORT`, `DB_PORT`,
  `DB_PASSWORD`, `MYSQL_ROOT_PASSWORD`.

Live updates (blog, boards and events) are kept in memory, so run one copy of
the app. Behind a reverse proxy, turn off response buffering for
`/kanban_project/blog/events`, `/kanban_project/boards/events` and `/kanban_project/events/live`
(for nginx: `proxy_buffering off;`) so the updates are not held back.

## Tests

```sh
mvn test
```

- **Unit tests** for every controller and model class replace JDBC and HTTP with
  Mockito mocks, so they don't need a database or network access.
  `WeatherInfoTest` runs against a local stub HTTP server.
- **Integration tests** (`AppIntegrationTest`, `CsrfCookieIntegrationTest`) start
  the whole app on the `dev` profile's H2 databases: access rules, CSRF, login
  with old and new passwords, registration, and the file manager, sharing,
  pictures, downloads and blog on real SQL.

Surefire runs the tests with `-Djava.awt.headless=true` so the image tests work
without a display.

GitHub Actions (`.github/workflows/ci.yml`) runs `mvn verify` on Java 17 and 21
for every push and pull request to `main`, and keeps the built JAR as a
downloadable artifact for 7 days.

## Future development

Planned features:

- **File sharing**
  - Share files and folders publicly with a link anyone can open, no account needed.
  - Let people a folder is shared with upload or edit too (today they can view and download).
  - Set an expiry date on a share, or revoke it at any time.
- **Friends**
  - Friend requests, so people agree before they are added to a group.
  - Share project boards with a group of friends too.
- **Chat with friends**
  - One-to-one and group chat with friends, updating in real time (WebSocket).
  - Send files and pictures from your storage in a chat.
  - Unread message counts and notifications.
- **Photo albums**: Build albums from uploaded pictures and share them with friends or the public.
- **Blog sharing**: Share single posts, make posts public, and let readers comment.
- **Account management**: Edit your profile, change or reset your password.
