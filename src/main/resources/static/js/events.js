/*
 * My Events (static/views/events.html): book events and meetings with other users
 * (EventsController.java). You invite users, or groups of friends; each invitee confirms
 * or declines, and can change their answer. The organizer can cancel the event.
 *
 * Every status stays current without reloading the page:
 * - what others do (book, answer, cancel) comes in live (/events/live), and the events
 *   that changed are briefly highlighted;
 * - what time does: an event shows "Happening now" from its start, and when it is over
 *   its buttons go and it moves to the past events; the page looks again at each start
 *   and end;
 * - a tab that was hidden (where browsers slow timers down) looks again when shown.
 */
(function (angular) {
	'use strict';

	var DAYS = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'];

	function pad(n) {
		return (n < 10 ? '0' : '') + n;
	}

	/** "2026-12-18T10:00" -> a Date, in this computer's time */
	function parse(text) {
		var p = /^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2})/.exec(text || '');
		return p ? new Date(Number(p[1]), Number(p[2]) - 1, Number(p[3]), Number(p[4]), Number(p[5])) : null;
	}

	/** a Date -> "2026-12-18T10:00", as the server takes it */
	function format(date) {
		return date.getFullYear() + '-' + pad(date.getMonth() + 1) + '-' + pad(date.getDate()) + 'T' + pad(date.getHours()) + ':' +
			pad(date.getMinutes());
	}

	function day(date) {
		return DAYS[date.getDay()] + ' ' + date.getFullYear() + '/' + pad(date.getMonth() + 1) + '/' + pad(date.getDate());
	}

	function time(date) {
		return pad(date.getHours()) + ':' + pad(date.getMinutes());
	}

	/** "Fri 2026/12/18 10:00–11:00", or with both days when it ends on another day */
	function when(event) {
		var start = parse(event.start);
		var end = parse(event.end);
		if (!start || !end) {
			return '';
		}
		var sameDay = start.toDateString() === end.toDateString();
		return day(start) + ' ' + time(start) + '–' + (sameDay ? '' : day(end) + ' ') + time(end);
	}

	/** 'upcoming', 'now' (it has started) or 'over', at time now. */
	function phase(event, now) {
		var start = parse(event.start);
		var end = parse(event.end);
		return now < start ? 'upcoming' : now < end ? 'now' : 'over';
	}

	/** What may change on screen without anyone doing anything: answers, status. */
	function state(event) {
		// angular.toJson leaves out the $$hashKey that ng-repeat adds to what it shows
		return angular.toJson([event.status, event.myAnswer, event.invites, event.overlaps, event.title, event.start, event.end]);
	}

	/** Browsers cap timers at about 24.8 days. */
	var LONGEST_WAIT = 24 * 24 * 60 * 60 * 1000;

	angular.module('eventsApp', ['oldwebapp.common'])

		.controller('EventsController', ['$http', '$scope', '$timeout', '$document', 'dialog', 'liveEvents',
			function ($http, $scope, $timeout, $document, dialog, liveEvents) {
			var view = this;

			view.events = [];
			view.past = false;
			view.loading = true;
			view.error = null;
			view.form = null;
			view.myGroups = [];
			view.marks = { confirmed: '✔', waiting: '?', declined: '✘' };
			view.answerText = { confirmed: 'coming', waiting: 'not answered yet', declined: 'not coming' };
			view.flash = {}; // event id -> true: just changed by someone else
			var clock = null; // looks again at the next start or end

			function errorOf(response, fallback) {
				return (response.data && response.data.error) || fallback;
			}

			/** Each event's phase now, and a look again at the next start or end. */
			function keepTime() {
				var now = new Date();
				var next = null;
				angular.forEach(view.events, function (event) {
					event.phase = phase(event, now);
					[parse(event.start), parse(event.end)].forEach(function (moment) {
						if (moment && moment > now && (!next || moment < next)) {
							next = moment;
						}
					});
				});
				$timeout.cancel(clock);
				clock = next ? $timeout(load, Math.min(next - now + 500, LONGEST_WAIT)) : null; // a moment after, to be past it
			}

			/** Highlights the events that differ from those shown (someone else changed them). */
			function flashChanges(events) {
				var before = {};
				angular.forEach(view.events, function (event) {
					before[event.id] = state(event);
				});
				var changed = {};
				angular.forEach(events, function (event) {
					if (before[event.id] !== undefined && before[event.id] !== state(event) || before[event.id] === undefined && view.events.length) {
						changed[event.id] = true;
					}
				});
				view.flash = changed;
				$timeout(function () {
					if (view.flash === changed) {
						view.flash = {};
					}
				}, 1500);
			}

			function load(fromLive) {
				view.loading = true;
				var past = view.past;
				return $http.get('/kanban_project/events/list', { params: past ? { past: true } : {} }).then(function (response) {
					if (past !== view.past) {
						return; // switched lists meanwhile
					}
					var events = (response.data.events || []).map(function (event) {
						event.when = when(event);
						return event;
					});
					if (fromLive === true) {
						flashChanges(events);
					}
					view.events = events;
					keepTime();
					view.error = null;
				}, function (response) {
					view.error = errorOf(response, 'Could not load your events');
				}).finally(function () {
					view.loading = false;
				});
			}

			view.showPast = function (past) {
				view.past = past;
				view.events = [];
				load();
			};

			// ---- booking ----

			view.openForm = function () {
				var start = new Date();
				start.setHours(start.getHours() + 1, 0, 0, 0); // the next full hour
				var end = new Date(start.getTime() + 60 * 60 * 1000);
				view.form = { title: '', place: '', notes: '', invitees: '', groups: {}, start: start, end: end, error: null, saving: false };
				$http.get('/kanban_project/friends/groups').then(function (response) {
					view.myGroups = response.data.groups || [];
				}, function () {
					view.myGroups = [];
				});
			};

			view.book = function () {
				var f = view.form;
				f.error = null;
				if (!(f.title || '').trim()) {
					f.error = 'Please type in a title for the event';
					return;
				}
				if (!(f.start instanceof Date) || !(f.end instanceof Date) || isNaN(f.start) || isNaN(f.end)) {
					f.error = 'Please give when it starts and ends';
					return;
				}
				var invitees = (f.invitees || '').split(/[\s,;]+/).filter(Boolean);
				var groups = Object.keys(f.groups).filter(function (id) {
					return f.groups[id];
				}).map(Number);
				if (!invitees.length && !groups.length) {
					f.error = 'Please invite at least one person';
					return;
				}
				f.saving = true;
				$http.post('/kanban_project/events/event', {
					title: f.title, place: f.place, notes: f.notes, start: format(f.start), end: format(f.end),
					invitees: invitees, groups: groups
				}).then(function () {
					view.form = null;
					view.past = false;
					load();
				}, function (response) {
					f.error = errorOf(response, 'Could not book the event');
				}).finally(function () {
					f.saving = false;
				});
			};

			// ---- answering and cancelling ----

			view.reply = function (event, answer) {
				$http.post('/kanban_project/events/reply', { answer: answer }, { params: { id: event.id } }).then(load, function (response) {
					dialog.alert(errorOf(response, 'Could not save your answer'));
					load();
				});
			};

			view.cancel = function (event) {
				dialog.confirm('Cancel "' + event.title + '"?\nEveryone invited will see it cancelled.', 'Cancel Event', 'Keep It').then(function (yes) {
					if (yes) {
						$http.post('/kanban_project/events/cancel', null, { params: { id: event.id } }).then(load, function (response) {
							dialog.alert(errorOf(response, 'Could not cancel the event'));
						});
					}
				});
			};

			// ---- live updates ----
			var live = liveEvents('/kanban_project/events/live', {
				post: function () {
					load(true);
				},
				ready: function (firstTime) {
					if (!firstTime) {
						load(); // reconnected: catch up
					}
				}
			});
			view.live = live.state;

			// a hidden tab's timers may have been held back: look again when it is shown
			function onVisible() {
				if (!$document[0].hidden) {
					$scope.$applyAsync(function () {
						load();
					});
				}
			}
			$document[0].addEventListener('visibilitychange', onVisible);
			$scope.$on('$destroy', function () {
				live.close();
				$timeout.cancel(clock);
				$document[0].removeEventListener('visibilitychange', onVisible);
			});

			load();
		}]);
})(window.angular);
