package mypackage.controller;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import jakarta.annotation.PreDestroy;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Live updates: an open page keeps a Server-Sent Events stream on a topic, and each
 * change is pushed to the pages open on it (event "post", JSON data). Topics:
 * <ul>
 * <li>{@link #blog(String)}: a blog (GET /blog/events). The blog page auto-saves while
 * the owner types, so readers see a post change as it is written.</li>
 * <li>{@link #board(long)}: a project board (GET /boards/events?board=).</li>
 * <li>{@link #boardsOf(String)}: a user's list of boards (GET /boards/events).</li>
 * <li>{@link #eventsOf(String)}: a user's events and meetings (GET /events/live).</li>
 * </ul>
 * Each stream knows who reads it, so a user who loses access can be cut off. Kept in
 * memory, so it reaches the pages connected to this running copy of the app.
 */
@Component
public class LiveEvents {

	private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(LiveEvents.class);

	/** A stream is closed after this long; the browser's EventSource reconnects by itself. */
	static final long STREAM_TIMEOUT_MS = 30 * 60 * 1000L;
	/** A comment line this often keeps idle connections open and finds closed ones. */
	static final long HEARTBEAT_SECONDS = 20;

	public static String blog(String owner) {
		return "blog:" + owner;
	}

	public static String board(long boardId) {
		return "board:" + boardId;
	}

	public static String boardsOf(String user) {
		return "boards:" + user;
	}

	/** A user's events page (GET /events/live). */
	public static String eventsOf(String user) {
		return "events:" + user;
	}

	/** topic -> (open stream -> who is reading) */
	private final Map<String, Map<SseEmitter, String>> streamsByTopic = new ConcurrentHashMap<String, Map<SseEmitter, String>>();
	/** Sending happens here, so a slow reader never holds up the person saving. */
	private final ExecutorService sender = Executors.newSingleThreadExecutor(daemon("blog-events"));
	private final ScheduledExecutorService heartbeat = Executors.newSingleThreadScheduledExecutor(daemon("blog-events-heartbeat"));

	public LiveEvents() {
		heartbeat.scheduleAtFixedRate(this::ping, HEARTBEAT_SECONDS, HEARTBEAT_SECONDS, TimeUnit.SECONDS);
	}

	/** A new stream for reader's page open on the topic. */
	SseEmitter subscribe(String owner, String reader) {
		final SseEmitter emitter = new SseEmitter(STREAM_TIMEOUT_MS);
		final Map<SseEmitter, String> streams = streamsByTopic.computeIfAbsent(owner, k -> new ConcurrentHashMap<SseEmitter, String>());
		streams.put(emitter, reader);
		Runnable remove = () -> streams.remove(emitter);
		emitter.onCompletion(remove);
		emitter.onTimeout(remove);
		emitter.onError(e -> remove.run());
		try {
			// tells the page the stream is live (and sends the headers right away)
			emitter.send(SseEmitter.event().name("ready").data("{}", MediaType.APPLICATION_JSON));
		} catch (IOException e) {
			streams.remove(emitter);
		}
		return emitter;
	}

	/** Pushes {"type":..,...} as event "post" to every page open on the topic. */
	void publish(final String owner, final Map<String, Object> event) {
		final Map<SseEmitter, String> streams = streamsByTopic.get(owner);
		if (streams == null || streams.isEmpty()) {
			return;
		}
		sender.execute(() -> {
			for (SseEmitter emitter : streams.keySet()) {
				try {
					emitter.send(SseEmitter.event().name("post").data(event, MediaType.APPLICATION_JSON));
				} catch (IOException | IllegalStateException e) {
					streams.remove(emitter); // the page went away
				} catch (RuntimeException e) {
					log.warn("Could not send a live update on " + owner, e);
				}
			}
		});
	}

	/** Closes reader's streams on the topic (they no longer have access). */
	void drop(String owner, String reader) {
		drop(owner, reader, null);
	}

	/** Closes reader's streams on the topic, telling their pages why first (lastEvent, if not null). */
	void drop(final String owner, final String reader, final Map<String, Object> lastEvent) {
		Map<SseEmitter, String> streams = streamsByTopic.get(owner);
		if (streams == null) {
			return;
		}
		final List<SseEmitter> theirs = new ArrayList<SseEmitter>();
		for (Map.Entry<SseEmitter, String> stream : streams.entrySet()) {
			if (stream.getValue().equals(reader)) {
				streams.remove(stream.getKey()); // nothing more reaches them from now on
				theirs.add(stream.getKey());
			}
		}
		sender.execute(() -> {
			for (SseEmitter emitter : theirs) {
				try {
					if (lastEvent != null) {
						emitter.send(SseEmitter.event().name("post").data(lastEvent, MediaType.APPLICATION_JSON));
					}
				} catch (IOException | IllegalStateException e) {
					// closed already
				}
				emitter.complete();
			}
		});
	}

	/** Tells every page on the topic (lastEvent), then closes their streams: the topic is gone. */
	void close(final String owner, final Map<String, Object> lastEvent) {
		final Map<SseEmitter, String> streams = streamsByTopic.remove(owner);
		if (streams == null) {
			return;
		}
		sender.execute(() -> {
			for (SseEmitter emitter : streams.keySet()) {
				try {
					emitter.send(SseEmitter.event().name("post").data(lastEvent, MediaType.APPLICATION_JSON));
				} catch (IOException | IllegalStateException e) {
					// closed already
				}
				emitter.complete();
			}
		});
	}

	/** How many pages are open on the topic (for tests). */
	int openStreams(String owner) {
		Map<SseEmitter, String> streams = streamsByTopic.get(owner);
		return streams == null ? 0 : streams.size();
	}

	private void ping() {
		for (Map<SseEmitter, String> streams : streamsByTopic.values()) {
			for (SseEmitter emitter : streams.keySet()) {
				try {
					emitter.send(SseEmitter.event().comment("ping"));
				} catch (IOException | IllegalStateException e) {
					streams.remove(emitter);
				}
			}
		}
	}

	@PreDestroy
	void stop() {
		heartbeat.shutdownNow();
		sender.shutdownNow();
		for (Map<SseEmitter, String> streams : streamsByTopic.values()) {
			for (SseEmitter emitter : streams.keySet()) {
				emitter.complete();
			}
		}
	}

	private static java.util.concurrent.ThreadFactory daemon(final String name) {
		return runnable -> {
			Thread thread = new Thread(runnable, name);
			thread.setDaemon(true);
			return thread;
		};
	}
}
