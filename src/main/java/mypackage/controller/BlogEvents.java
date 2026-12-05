package mypackage.controller;

import java.io.IOException;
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
 * Live blog updates: every open blog page keeps a Server-Sent Events stream
 * (GET /blog/events), and each save, rename or delete of a post is pushed to the
 * pages open on that owner's blog. The blog page auto-saves while the owner types,
 * so readers see the post change as it is written. Kept in memory, so it reaches
 * the pages connected to this running copy of the app.
 */
@Component
public class BlogEvents {

	/** A stream is closed after this long; the browser's EventSource reconnects by itself. */
	static final long STREAM_TIMEOUT_MS = 30 * 60 * 1000L;
	/** A comment line this often keeps idle connections open and finds closed ones. */
	static final long HEARTBEAT_SECONDS = 20;

	/** owner -> (open stream -> who is reading) */
	private final Map<String, Map<SseEmitter, String>> streamsByOwner = new ConcurrentHashMap<String, Map<SseEmitter, String>>();
	/** Sending happens here, so a slow reader never holds up the person saving. */
	private final ExecutorService sender = Executors.newSingleThreadExecutor(daemon("blog-events"));
	private final ScheduledExecutorService heartbeat = Executors.newSingleThreadScheduledExecutor(daemon("blog-events-heartbeat"));

	public BlogEvents() {
		heartbeat.scheduleAtFixedRate(this::ping, HEARTBEAT_SECONDS, HEARTBEAT_SECONDS, TimeUnit.SECONDS);
	}

	/** A new stream for reader's page open on owner's blog. */
	SseEmitter subscribe(String owner, String reader) {
		final SseEmitter emitter = new SseEmitter(STREAM_TIMEOUT_MS);
		final Map<SseEmitter, String> streams = streamsByOwner.computeIfAbsent(owner, k -> new ConcurrentHashMap<SseEmitter, String>());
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

	/** Pushes {"type":..,...} as event "post" to every page open on owner's blog. */
	void publish(final String owner, final Map<String, Object> event) {
		final Map<SseEmitter, String> streams = streamsByOwner.get(owner);
		if (streams == null || streams.isEmpty()) {
			return;
		}
		sender.execute(() -> {
			for (SseEmitter emitter : streams.keySet()) {
				try {
					emitter.send(SseEmitter.event().name("post").data(event, MediaType.APPLICATION_JSON));
				} catch (IOException | IllegalStateException e) {
					streams.remove(emitter);
				}
			}
		});
	}

	/** Closes reader's streams on owner's blog (the owner stopped sharing it). */
	void drop(String owner, String reader) {
		Map<SseEmitter, String> streams = streamsByOwner.get(owner);
		if (streams == null) {
			return;
		}
		for (Map.Entry<SseEmitter, String> stream : streams.entrySet()) {
			if (stream.getValue().equals(reader)) {
				streams.remove(stream.getKey());
				stream.getKey().complete();
			}
		}
	}

	/** How many pages are open on owner's blog (for tests). */
	int openStreams(String owner) {
		Map<SseEmitter, String> streams = streamsByOwner.get(owner);
		return streams == null ? 0 : streams.size();
	}

	private void ping() {
		for (Map<SseEmitter, String> streams : streamsByOwner.values()) {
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
		for (Map<SseEmitter, String> streams : streamsByOwner.values()) {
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
