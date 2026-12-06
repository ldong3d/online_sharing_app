/*
 * Undo and redo for the blog (module oldwebapp.blogHistory, used by blog.js and blogpost.js).
 *
 * Every change to your blog is recorded: each auto-save while writing, new posts,
 * renames and deletes. The history starts when you open the blog and lasts while you
 * move between the list and the post pages in the same browser tab (it is kept in
 * sessionStorage); leaving the blog and coming back starts a new one. Undo and redo
 * change the posts on the server, so readers with the blog open see them too.
 *
 * Entries:
 *   {type: 'edit',   before: {topic, text}, after: {topic, text}}  (text null: a rename only)
 *   {type: 'create', post: {topic, text, postDate}}
 *   {type: 'delete', posts: [{topic, text, postDate}]}
 */
(function (angular) {
	'use strict';

	var KEY = 'oldwebapp.blog.history';
	var INSIDE = 'oldwebapp.blog.history.inside'; // set just before going to another blog page
	var MAX = 100;
	var BLOG_PAGES = /^\/kanban_project\/(blog|blogpost)\.do$/;

	angular.module('oldwebapp.blogHistory', [])

		.factory('blogHistory', ['$http', '$q', '$window', '$document', function ($http, $q, $window, $document) {
			var state = { undo: [], redo: [] };
			var busy = false;

			function storage() {
				try {
					return $window.sessionStorage || null;
				} catch (e) {
					return null; // storage blocked: the history lasts for this page only
				}
			}

			function save() {
				var store = storage();
				if (!store) {
					return;
				}
				for (var tries = 0; tries < 4; tries++) {
					try {
						store.setItem(KEY, JSON.stringify(state));
						return;
					} catch (e) {
						// too big for the browser: forget the oldest half and try again
						state.undo = state.undo.slice(Math.floor(state.undo.length / 2));
						state.redo = state.redo.slice(0, Math.ceil(state.redo.length / 2));
					}
				}
			}

			function navigationType() {
				try {
					var entries = $window.performance.getEntriesByType('navigation');
					if (entries && entries.length) {
						return entries[0].type;
					}
					var legacy = $window.performance.navigation && $window.performance.navigation.type;
					return legacy === 1 ? 'reload' : legacy === 2 ? 'back_forward' : 'navigate';
				} catch (e) {
					return 'navigate';
				}
			}

			/** Called before this tab goes to another blog page, so the history carries over. */
			function markInside() {
				var store = storage();
				try {
					if (store) {
						store.setItem(INSIDE, '1');
					}
				} catch (e) {
					// nothing to keep then
				}
			}

			// carry the history over from another blog page (or a reload / Back), else start afresh
			(function start() {
				var store = storage();
				var inside = false;
				try {
					inside = !!(store && store.getItem(INSIDE));
					if (store) {
						store.removeItem(INSIDE);
					}
					var type = navigationType();
					if (store && (inside || type === 'reload' || type === 'back_forward')) {
						var kept = JSON.parse(store.getItem(KEY) || 'null');
						if (kept && angular.isArray(kept.undo) && angular.isArray(kept.redo)) {
							state = kept;
						}
					}
				} catch (e) {
					state = { undo: [], redo: [] };
				}
				save();
			})();

			// links from one blog page to another keep the history
			$document[0].addEventListener('click', function (event) {
				var link = event.target && event.target.closest && event.target.closest('a[href]');
				if (link && link.pathname && BLOG_PAGES.test(link.pathname)) {
					markInside();
				}
			}, true);

			function quote(topic) {
				return '“' + topic + '”';
			}

			function describe(entry) {
				if (!entry) {
					return '';
				}
				if (entry.type === 'create') {
					return 'new post ' + quote(entry.post.topic);
				}
				if (entry.type === 'delete') {
					return entry.posts.length === 1 ? 'delete of ' + quote(entry.posts[0].topic) : 'delete of ' + entry.posts.length + ' posts';
				}
				if (entry.after.text === null || entry.after.text === undefined) {
					return 'rename of ' + quote(entry.before.topic) + ' to ' + quote(entry.after.topic);
				}
				return 'changes to ' + quote(entry.after.topic);
			}

			function errorOf(response, fallback) {
				return (response && response.data && response.data.error) || fallback;
			}

			/** The post as it is now, or a refusal when it is not as this entry left it. */
			function expect(topic, text) {
				return $http.get('/kanban_project/blog/post', { params: { topic: topic } }).then(function (response) {
					if (text !== null && text !== undefined && response.data.text !== text) {
						return $q.reject(quote(topic) + ' was changed somewhere else');
					}
					return response.data;
				}, function (response) {
					return $q.reject(response.status === 404 ? quote(topic) + ' no longer exists' : errorOf(response, 'Could not reach the server'));
				});
			}

			function create(post) {
				var body = { topic: post.topic, text: post.text || '' };
				if (post.postDate) {
					body.postDate = post.postDate;
				}
				return $http.post('/kanban_project/blog/post', body).then(function (response) {
					return response.data.post || body;
				}, function (response) {
					return $q.reject(errorOf(response, 'Could not create ' + quote(post.topic)));
				});
			}

			function remove(post) {
				return expect(post.topic, post.text).then(function () {
					return $http['delete']('/kanban_project/blog/post', { params: { topic: post.topic } }).catch(function (response) {
						return $q.reject(errorOf(response, 'Could not delete ' + quote(post.topic)));
					});
				});
			}

			/**
			 * Makes the change of entry (forward) or takes it back. Resolves to
			 * {removed: [topics], changed: [{topic, oldTopic, post}]} for the pages to follow.
			 */
			function apply(entry, forward) {
				var result = { removed: [], changed: [] };
				if (entry.type === 'edit') {
					var from = forward ? entry.before : entry.after;
					var to = forward ? entry.after : entry.before;
					var renameOnly = to.text === null || to.text === undefined;
					return expect(from.topic, renameOnly ? null : from.text).then(function () {
						var body = renameOnly ? { topic: to.topic } : { topic: to.topic, text: to.text };
						return $http.put('/kanban_project/blog/post', body, { params: { topic: from.topic } });
					}).then(function (response) {
						result.changed.push({ topic: to.topic, oldTopic: from.topic, post: response.data.post });
						return result;
					}, function (problem) {
						return $q.reject(angular.isString(problem) ? problem : errorOf(problem, 'Could not change ' + quote(from.topic)));
					});
				}
				var adding = (entry.type === 'create') === forward;
				var posts = entry.type === 'create' ? [entry.post] : entry.posts;
				return $q.all(posts.map(function (post) {
					if (adding) {
						return create(post).then(function (saved) {
							result.changed.push({ topic: post.topic, post: saved });
						});
					}
					return remove(post).then(function () {
						result.removed.push(post.topic);
					});
				})).then(function () {
					return result;
				});
			}

			function step(from, to, forward) {
				if (busy || !from.length) {
					return $q.reject(busy ? 'busy' : 'nothing');
				}
				busy = true;
				var entry = from[from.length - 1];
				return apply(entry, forward).then(function (result) {
					from.pop();
					to.push(entry);
					save();
					result.entry = entry;
					result.description = describe(entry);
					return result;
				}, function (problem) {
					// the blog is no longer as this step left it: drop it, it can never apply
					from.pop();
					save();
					return $q.reject(problem);
				})['finally'](function () {
					busy = false;
				});
			}

			return {
				/** Records a change that was just made. */
				record: function (entry) {
					state.undo.push(entry);
					if (state.undo.length > MAX) {
						state.undo.shift();
					}
					state.redo = [];
					save();
				},
				canUndo: function () {
					return state.undo.length > 0 && !busy;
				},
				canRedo: function () {
					return state.redo.length > 0 && !busy;
				},
				undoLabel: function () {
					return state.undo.length ? 'Undo ' + describe(state.undo[state.undo.length - 1]) : 'Nothing to undo';
				},
				redoLabel: function () {
					return state.redo.length ? 'Redo ' + describe(state.redo[state.redo.length - 1]) : 'Nothing to redo';
				},
				undo: function () {
					return step(state.undo, state.redo, false);
				},
				redo: function () {
					return step(state.redo, state.undo, true);
				},
				markInside: markInside,

				/**
				 * Ctrl+Z undoes, Ctrl+Y or Ctrl+Shift+Z redoes (Cmd on a Mac). Text boxes other
				 * than the post editor keep their own undo.
				 */
				bindKeys: function (scope, handlers) {
					function onKey(event) {
						if (!(event.ctrlKey || event.metaKey) || event.altKey) {
							return;
						}
						var key = (event.key || '').toLowerCase();
						var redo = key === 'y' || (key === 'z' && event.shiftKey);
						if (key !== 'z' && key !== 'y') {
							return;
						}
						var target = event.target;
						var typing = target && /^(input|textarea|select)$/i.test(target.tagName);
						if (typing && !(target.closest && target.closest('.historykeys'))) {
							return;
						}
						event.preventDefault();
						scope.$applyAsync(redo ? handlers.redo : handlers.undo);
					}
					$document[0].addEventListener('keydown', onKey);
					scope.$on('$destroy', function () {
						$document[0].removeEventListener('keydown', onKey);
					});
				}
			};
		}]);
})(window.angular);
