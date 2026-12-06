/*
 * Blog post page (static/views/blogpost.html).
 *   ?topic=X            shows the post
 *   ?topic=X&edit=true  edits its title and text
 *   ?new=true           writes a new post
 *   &owner=name         a post from someone else's blog that they shared with you (read-only)
 * Data comes from /blog/post (GET, POST, PUT, DELETE).
 *
 * Live updates: the editor saves by itself while you type (shortly after you pause, and
 * at least every few seconds while you keep typing). Every save is pushed by the server
 * (/blog/events) to the pages open on the blog, so a reader looking at the post sees it
 * change as it is written.
 *
 * Undo / Redo (menu, or Ctrl+Z / Ctrl+Y) step back and forth through every change made
 * since you opened the blog, one save at a time (js/bloghistory.js).
 */
(function (angular) {
	'use strict';

	/** Save this long after the last key press... */
	var QUIET_MS = 800;
	/** ...but no later than this after the first unsaved change. */
	var MAX_WAIT_MS = 3000;
	/** After a failed save (no connection, server error), try again this much later. */
	var RETRY_MS = 5000;

	angular.module('blogPostApp', ['oldwebapp.common', 'oldwebapp.blogHistory'])

		.controller('BlogPostController', ['$http', '$location', '$scope', '$window', '$timeout', '$q', 'dialog',
			'liveEvents', 'clientId', 'blogHistory',
			function ($http, $location, $scope, $window, $timeout, $q, dialog, liveEvents, clientId, blogHistory) {
				var page = this;

				page.mode = null; // 'view', 'edit' or 'new'
				page.post = null; // the post as it is stored
				page.form = { topic: '', text: '' };
				page.error = null;
				page.saving = false; // DONE pressed, waiting for the last save
				page.status = null; // editing: 'pending', 'saving', 'saved' or 'failed'
				page.updated = false; // viewing: true for a moment after a live change

				// a post from someone else's blog that they shared with you: ?owner=name, read-only
				var ownerParam = $location.search().owner;
				page.owner = (typeof ownerParam === 'string' && ownerParam) ? ownerParam : null;
				page.readOnly = !!page.owner;

				var original = null; // {topic, text} when editing started, for CANCEL
				var startedNew = false; // this editing session began as a new post
				var dirty = false; // the form has changes that are not saved yet
				var timer = null; // the next auto-save
				var firstChange = null; // when the oldest unsaved change was made
				var inFlight = null; // the save being sent
				var again = false; // more changes came while saving

				// the blog list, and its search panels, for the same blog
				page.listUrl = function (panel) {
					var query = [];
					if (panel) {
						query.push('panel=' + panel);
					}
					if (page.owner) {
						query.push('owner=' + encodeURIComponent(page.owner));
					}
					return '/kanban_project/blog.do' + (query.length ? '?' + query.join('&') : '');
				};

				function goToList() {
					blogHistory.markInside();
					$window.location.href = page.listUrl();
				}

				function version(post) {
					return { topic: post.topic, text: post.text };
				}

				function editing() {
					return page.mode === 'edit' || page.mode === 'new';
				}

				function readUrl() {
					var params = $location.search();
					var wasEditing = editing();
					page.error = null;
					if (params['new'] === 'true' && !page.readOnly) {
						page.mode = 'new';
						page.post = null;
						page.form = { topic: '', text: '' };
						original = null;
						startedNew = true;
						page.status = null;
						return;
					}
					var topic = typeof params.topic === 'string' ? params.topic : '';
					if (!topic) {
						goToList();
						return;
					}
					page.mode = params.edit === 'true' && !page.readOnly ? 'edit' : 'view';
					if (page.post && page.post.topic === topic) {
						// the address changed because a save renamed or created the post: keep typing
						if (!(wasEditing && page.mode === 'edit')) {
							startForm();
						}
						return;
					}
					loadPost(topic);
				}

				function loadPost(topic) {
					var query = { topic: topic };
					if (page.owner) {
						query.owner = page.owner;
					}
					return $http.get('/kanban_project/blog/post', { params: query }).then(function (response) {
						page.post = response.data;
						startForm();
					}, function (response) {
						page.post = null;
						page.error = (response.data && response.data.error) || 'Could not load the post';
					});
				}

				function startForm() {
					if (page.mode === 'edit' && page.post) {
						page.form = { topic: page.post.topic, text: page.post.text };
						original = { topic: page.post.topic, text: page.post.text };
						startedNew = false;
						page.status = null;
					}
				}

				// ---- auto-save ----

				/** ng-change on the title and text. */
				page.changed = function () {
					dirty = true;
					page.status = 'pending';
					if (!firstChange) {
						firstChange = Date.now();
					}
					$timeout.cancel(timer);
					timer = $timeout(save, Math.max(0, Math.min(QUIET_MS, firstChange + MAX_WAIT_MS - Date.now())));
				};

				/** Saves the form if it changed; resolves to true when everything is saved. */
				function save() {
					$timeout.cancel(timer);
					timer = null;
					if (inFlight) {
						again = true;
						return inFlight;
					}
					if (!dirty) {
						return $q.resolve(page.status !== 'failed');
					}
					var topic = (page.form.topic || '').trim();
					if (!topic) {
						page.status = 'failed';
						page.error = 'Please type in a title';
						return $q.resolve(false);
					}
					firstChange = null;
					dirty = false;
					page.status = 'saving';
					var body = { topic: topic, text: page.form.text || '' };
					var before = page.post ? version(page.post) : null;
					var request = page.post
						? $http.put('/kanban_project/blog/post', body, { params: { topic: page.post.topic } })
						: $http.post('/kanban_project/blog/post', body);
					inFlight = request.then(function (response) {
						page.post = response.data.post || angular.extend({}, page.post, { topic: topic, text: body.text });
						page.error = null;
						if (!before) {
							blogHistory.record({ type: 'create', post: { topic: page.post.topic, text: page.post.text, postDate: page.post.postDate } });
						} else if (before.topic !== body.topic || before.text !== body.text) {
							blogHistory.record({ type: 'edit', before: before, after: body });
						}
						if (editing() && $location.search().topic !== page.post.topic) {
							// a new post now exists, or the title changed: keep the address in step
							$location.search({ topic: page.post.topic, edit: 'true' }).replace();
						}
						return true;
					}, function (response) {
						dirty = true;
						page.error = (response.data && response.data.error) || 'Could not save the post';
						if (!response.status || response.status >= 500) {
							timer = $timeout(save, RETRY_MS); // probably the connection: try again
						}
						return false;
					}).then(function (ok) {
						inFlight = null;
						if (again) {
							again = false;
							return save();
						}
						page.status = !ok ? 'failed' : (dirty ? 'pending' : 'saved');
						return ok && !dirty;
					});
					return inFlight;
				}

				page.statusText = function () {
					switch (page.status) {
						case 'pending': return 'Unsaved changes';
						case 'saving': return 'Saving...';
						case 'saved': return 'All changes saved';
						case 'failed': return 'Not saved';
						default: return startedNew ? 'Saves as you type, once it has a title' : 'Saves as you type';
					}
				};

				page.newPost = function () {
					$location.search({ 'new': 'true' });
				};
				page.edit = function () {
					if (page.post) {
						$location.search({ topic: page.post.topic, edit: 'true' });
					}
				};

				/** DONE: save what is left, then show the post (or the list, for a new post). */
				page.submit = function () {
					if (!(page.form.topic || '').trim()) {
						page.error = 'Please type in a title';
						return;
					}
					if (!page.post) {
						dirty = true;
					}
					page.saving = true;
					save().then(function (ok) {
						if (!ok) {
							return;
						}
						if (startedNew) {
							goToList();
						} else {
							$location.search({ topic: page.post.topic });
						}
					}).finally(function () {
						page.saving = false;
					});
				};

				/** CANCEL: undo the auto-saved changes (a new post is removed again). */
				page.cancel = function () {
					var changed = startedNew ? !!page.post || dirty
						: dirty || !original || page.form.topic !== original.topic || page.form.text !== original.text;
					if (!changed) {
						$timeout.cancel(timer);
						return startedNew ? goToList() : $location.search({ topic: page.post.topic });
					}
					var question = startedNew ? 'Do You Want to Discard This New Post?' : 'Do You Want to Undo Your Changes?';
					dialog.confirm(question, startedNew ? 'Discard' : 'Undo').then(function (yes) {
						if (!yes) {
							return;
						}
						$timeout.cancel(timer);
						dirty = false;
						$q.when(inFlight).then(function () {
							if (!page.post) {
								return goToList();
							}
							var current = { topic: page.post.topic, text: page.post.text, postDate: page.post.postDate };
							if (startedNew) {
								return $http.delete('/kanban_project/blog/post', { params: { topic: page.post.topic } }).then(function () {
									blogHistory.record({ type: 'delete', posts: [current] });
									goToList();
								});
							}
							return $http.put('/kanban_project/blog/post', original, { params: { topic: page.post.topic } }).then(function (response) {
								blogHistory.record({ type: 'edit', before: version(current), after: angular.copy(original) });
								page.post = response.data.post || angular.extend({}, page.post, original);
								page.status = null;
								$location.search({ topic: page.post.topic });
							});
						}).catch(function (response) {
							dirty = true;
							page.error = (response && response.data && response.data.error) || 'Could not undo the changes';
						});
					});
				};

				page.remove = function () {
					if (!page.post || page.mode !== 'view' || page.readOnly) {
						return;
					}
					dialog.confirm('Do You Want to Delete This Post?', 'Delete').then(function (yes) {
						if (!yes) {
							return;
						}
						var removed = { topic: page.post.topic, text: page.post.text, postDate: page.post.postDate };
						$http.delete('/kanban_project/blog/post', { params: { topic: page.post.topic } })
							.then(function () {
								blogHistory.record({ type: 'delete', posts: [removed] });
								goToList();
							}, function (response) {
								dialog.alert((response.data && response.data.error) || 'Could not delete the post');
							});
					});
				};

				// leaving with changes that are not saved yet: save them, and let the browser ask
				$window.addEventListener('beforeunload', function (event) {
					if (dirty || inFlight) {
						save();
						event.preventDefault();
						event.returnValue = '';
					}
				});

				// ---- undo / redo ----

				page.history = blogHistory;
				page.notice = null; // what the last undo / redo did
				var noticeTimer = null;

				function notify(text) {
					page.notice = text;
					$timeout.cancel(noticeTimer);
					noticeTimer = $timeout(function () {
						page.notice = null;
					}, 4000);
				}

				/** Shows what an undo / redo did to the post on this page. */
				function follow(result) {
					var shown = page.post && page.post.topic;
					if (!shown) {
						return;
					}
					if (result.removed.indexOf(shown) >= 0) {
						goToList(); // this post is gone now
						return;
					}
					angular.forEach(result.changed, function (change) {
						if ((change.oldTopic || change.topic) !== shown || !change.post) {
							return;
						}
						page.post = change.post;
						page.error = null;
						if (editing()) {
							page.form = { topic: change.post.topic, text: change.post.text };
							page.status = 'saved';
						} else {
							flash();
						}
						if (change.post.topic !== shown) {
							var query = editing() ? { topic: change.post.topic, edit: 'true' } : { topic: change.post.topic };
							$location.search(query).replace();
						}
					});
				}

				function historyStep(which) {
					if (page.readOnly) {
						return;
					}
					// what you just typed is saved first, so it can be undone (and redone) too
					$q.when(editing() ? save() : true).then(function (saved) {
						if (!saved) {
							return $q.reject(page.error || 'Your changes are not saved yet');
						}
						return blogHistory[which]();
					}).then(function (result) {
						follow(result);
						notify((which === 'undo' ? 'Undone: ' : 'Redone: ') + result.description);
					}, function (problem) {
						if (problem !== 'busy' && problem !== 'nothing') {
							notify('Could not ' + which + ': ' + problem);
						}
					});
				}
				page.undo = function () {
					historyStep('undo');
				};
				page.redo = function () {
					historyStep('redo');
				};
				if (!page.readOnly) {
					blogHistory.bindKeys($scope, { undo: page.undo, redo: page.redo });
				}

				// ---- live updates while viewing ----

				function flash() {
					page.updated = true;
					$timeout(function () {
						page.updated = false;
					}, 1500);
				}

				function onLiveChange(event) {
					if (event.client === clientId || page.mode === 'new') {
						return; // our own change (this page already shows it), or a post not saved yet
					}
					if (!page.post) {
						// the post we were showing comes back, e.g. its delete was undone
						if (page.mode === 'view' && event.type === 'created' && event.post && event.topic === $location.search().topic) {
							page.post = event.post;
							page.error = null;
							flash();
						}
						return;
					}
					var shown = page.post.topic;
					if (editing()) {
						followWhileEditing(event, shown);
						return;
					}
					if (event.type === 'updated' && (event.oldTopic || event.topic) === shown && event.post) {
						page.post = event.post;
						flash();
						if (event.post.topic !== shown) {
							var query = { topic: event.post.topic };
							if (page.owner) {
								query.owner = page.owner;
							}
							$location.search(query).replace();
						}
					} else if (event.type === 'deleted' && event.topic === shown) {
						page.post = null;
						page.error = 'This post has been deleted';
					}
				}

				/**
				 * Another of your tabs changed the post open in this editor (typing there, or an
				 * undo / redo): take the change while nothing typed here is waiting to be saved.
				 */
				function followWhileEditing(event, shown) {
					if ((event.oldTopic || event.topic) !== shown || dirty || inFlight) {
						return;
					}
					if ((event.type === 'updated' || event.type === 'created') && event.post) { // created: a delete was undone
						page.post = event.post;
						page.form = { topic: event.post.topic, text: event.post.text };
						page.status = 'saved';
						page.error = null;
						if (event.post.topic !== shown) {
							$location.search({ topic: event.post.topic, edit: 'true' }).replace();
						}
					} else if (event.type === 'deleted') {
						page.error = 'This post has been deleted somewhere else';
					}
				}

				var live = liveEvents('/kanban_project/blog/events' + (page.owner ? '?owner=' + encodeURIComponent(page.owner) : ''), {
					post: onLiveChange,
					ready: function (firstTime) {
						if (!firstTime && page.mode === 'view' && page.post) {
							loadPost(page.post.topic); // reconnected: catch up on anything missed
						}
					}
				});
				page.live = live.state;
				$scope.$on('$destroy', live.close);

				$scope.$on('$locationChangeSuccess', readUrl);
			}]);
})(window.angular);
