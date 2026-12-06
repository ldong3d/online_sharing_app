/*
 * A project board (static/views/board.html, ?id=N): Kanban columns of cards. Each card
 * has a title and a value for each of the board's properties: text, a number, a user
 * (one of the board's members: its owner or someone it is shared with) or a date. A
 * column's header adds up its cards' numbers.
 *
 * What you can do depends on your role, which the board tells (BoardController checks it
 * again on every request): the owner does everything; "can edit" adds, changes, moves
 * (drag and drop, or the card's Column) and deletes cards; "can view" only looks.
 * Every change answers with the whole board, which replaces the one shown.
 *
 * Live updates (/boards/events?board=): changes made by anyone else viewing the board
 * appear at once, the cards they touched briefly highlighted; a change to the sharing
 * makes the page look again (your role may differ); if the board is deleted or no
 * longer shared with you, the page says so.
 */
(function (angular) {
	'use strict';

	function errorOf(response, fallback) {
		return (response && response.data && response.data.error) || fallback;
	}

	/** Adds up numbers without 0.1 + 0.2 trouble (values have at most 4 decimals). */
	function sum(numbers) {
		var total = numbers.reduce(function (a, b) {
			return a + Math.round(Number(b) * 10000);
		}, 0);
		return total / 10000;
	}

	function pad(n) {
		return (n < 10 ? '0' : '') + n;
	}

	/** "2026-12-20" <-> a Date (for input type=date) */
	function toDate(day) {
		var parts = /^(\d{4})-(\d{2})-(\d{2})$/.exec(day || '');
		return parts ? new Date(Number(parts[1]), Number(parts[2]) - 1, Number(parts[3])) : null;
	}
	function toDay(date) {
		return date instanceof Date && !isNaN(date) ? date.getFullYear() + '-' + pad(date.getMonth() + 1) + '-' + pad(date.getDate()) : '';
	}

	angular.module('boardApp', ['oldwebapp.common'])

		// drag a card (when allowed): card-drag="{{id}}" drag-enabled="expression"
		.directive('cardDrag', function () {
			return {
				link: function (scope, element, attrs) {
					var el = element[0];
					scope.$watch(attrs.dragEnabled, function (enabled) {
						el.setAttribute('draggable', enabled ? 'true' : 'false');
					});
					el.addEventListener('dragstart', function (event) {
						if (!scope.$eval(attrs.dragEnabled)) {
							event.preventDefault();
							return;
						}
						event.dataTransfer.setData('text/plain', attrs.cardDrag);
						event.dataTransfer.effectAllowed = 'move';
						el.classList.add('dragging');
					});
					el.addEventListener('dragend', function () {
						el.classList.remove('dragging');
					});
				}
			};
		})

		// drop a card on a column: card-drop="handler($cardId, $position)" drop-enabled="expression";
		// dropped on a card it goes just above it, elsewhere in the column at the bottom
		.directive('cardDrop', ['$parse', function ($parse) {
			return {
				link: function (scope, element, attrs) {
					var el = element[0];
					var handler = $parse(attrs.cardDrop);
					el.addEventListener('dragover', function (event) {
						if (scope.$eval(attrs.dropEnabled)) {
							event.preventDefault();
							el.classList.add('dropping');
						}
					});
					el.addEventListener('dragleave', function () {
						el.classList.remove('dropping');
					});
					el.addEventListener('drop', function (event) {
						el.classList.remove('dropping');
						if (!scope.$eval(attrs.dropEnabled)) {
							return;
						}
						event.preventDefault();
						var cardId = Number(event.dataTransfer.getData('text/plain'));
						if (!cardId) {
							return;
						}
						var others = Array.prototype.slice.call(el.querySelectorAll('[card-drag]')).filter(function (card) {
							return Number(card.getAttribute('card-drag')) !== cardId;
						});
						var target = event.target && event.target.closest && event.target.closest('[card-drag]');
						if (target && Number(target.getAttribute('card-drag')) === cardId) {
							return; // dropped on itself
						}
						var position = target ? others.indexOf(target) : others.length;
						scope.$apply(function () {
							handler(scope, { $cardId: cardId, $position: position < 0 ? others.length : position });
						});
					});
				}
			};
		}])

		.controller('BoardController', ['$http', '$location', '$window', '$q', '$scope', '$timeout', 'dialog', 'liveEvents', 'clientId',
			function ($http, $location, $window, $q, $scope, $timeout, dialog, liveEvents, clientId) {
				var view = this;
				var boardId = parseInt($location.search().id, 10);

				view.board = null;
				view.columns = []; // [{column, cards: [{card, lines}], totals: [{name, total}]}]
				view.loading = true;
				view.error = null;
				view.isOwner = false;
				view.canEdit = false;
				view.adding = {}; // column id -> {open, title}: the "+ Add a card" boxes
				view.cardDialog = null;
				view.propDialog = null;
				view.shareDialog = null;
				view.prompt = null;
				view.flash = {}; // card id -> true: just changed by someone else
				view.live = { connected: false };

				/** A card's value as shown: a member's name, a date as yyyy/MM/dd. */
				function shown(property, value) {
					if (property.kind === 'user') {
						return view.memberName(value);
					}
					if (property.kind === 'date') {
						return String(value).replace(/-/g, '/');
					}
					return String(value);
				}

				view.memberName = function (user) {
					var member = (view.board.members || []).filter(function (m) {
						return m.user === user;
					})[0];
					return member ? member.name : user + ' (no longer shared)';
				};

				function setBoard(board) {
					view.board = board;
					view.isOwner = board.role === 'owner';
					view.canEdit = board.role === 'owner' || board.role === 'editor';
					var numbers = board.properties.filter(function (p) {
						return p.kind === 'number';
					});
					view.columns = board.columns.map(function (column) {
						var cards = board.cards.filter(function (card) {
							return card.columnId === column.id;
						});
						return {
							column: column,
							cards: cards.map(function (card) {
								return {
									card: card,
									lines: board.properties.filter(function (p) {
										var value = card.values[p.id];
										return value !== undefined && value !== null && value !== '';
									}).map(function (p) {
										return { name: p.name, value: shown(p, card.values[p.id]), kind: p.kind };
									})
								};
							}),
							totals: numbers.map(function (p) {
								var values = cards.map(function (card) {
									return card.values[p.id];
								}).filter(function (v) {
									return v !== undefined && v !== null;
								});
								return { name: p.name, total: sum(values), count: values.length };
							}).filter(function (t) {
								return t.count > 0;
							})
						};
					});
					if (view.propDialog) {
						angular.forEach(board.properties, function (p) {
							if (!(p.id in view.propDialog.names)) {
								view.propDialog.names[p.id] = p.name;
							}
						});
					}
					$window.document.title = board.title + ' - Project Boards';
				}

				function load() {
					if (!boardId) {
						view.error = 'There is no board here';
						view.loading = false;
						return $q.resolve();
					}
					return $http.get('/kanban_project/boards/board', { params: { id: boardId } }).then(function (response) {
						setBoard(response.data.board);
						view.error = null;
					}, function (response) {
						view.error = errorOf(response, 'Could not load the board');
					}).finally(function () {
						view.loading = false;
					});
				}

				/** Sends a change; the answer is the board as it now is. Rejects with the reason. */
				function change(method, url, params, body) {
					return $http({ method: method, url: '/kanban_project/boards/' + url, params: params, data: body }).then(function (response) {
						if (response.data.board) {
							setBoard(response.data.board);
						}
						return response.data;
					}, function (response) {
						if (response.status === 404 && !response.data.error) {
							load();
						}
						return $q.reject(errorOf(response, 'Could not save the change'));
					});
				}

				function alertFailure(problem) {
					dialog.alert(problem);
				}

				/** A small "type a name" dialog; action(value) returns a promise. */
				function ask(title, value, max, action) {
					view.prompt = {
						title: title, value: value || '', max: max, error: null,
						ok: function () {
							var prompt = view.prompt;
							var text = (prompt.value || '').trim();
							if (!text) {
								prompt.error = 'Please type in a name';
								return;
							}
							action(text).then(function () {
								view.prompt = null;
							}, function (problem) {
								prompt.error = problem;
							});
						}
					};
				}

				// ---- the board (owner) ----

				view.renameBoard = function () {
					ask('Rename this board:', view.board.title, 255, function (title) {
						return change('PUT', 'board', { id: boardId }, { title: title });
					});
				};
				view.deleteBoard = function () {
					dialog.confirm('Delete the board "' + view.board.title + '" and all its cards?\nThe people you shared it with lose it too.',
						'Delete').then(function (yes) {
						if (yes) {
							change('DELETE', 'board', { id: boardId }).then(function () {
								$window.location.href = '/kanban_project/boards.do';
							}, alertFailure);
						}
					});
				};

				// ---- columns (owner) ----

				view.addColumn = function () {
					ask('Name of the new column:', '', 100, function (name) {
						return change('POST', 'column', { board: boardId }, { name: name });
					});
				};
				view.renameColumn = function (entry) {
					ask('Rename the column:', entry.column.name, 100, function (name) {
						return change('PUT', 'column', { board: boardId, column: entry.column.id }, { name: name });
					});
				};
				view.moveColumn = function (entry, step) {
					var position = view.board.columns.indexOf(entry.column) + step;
					if (position < 0 || position >= view.board.columns.length) {
						return;
					}
					change('PUT', 'column', { board: boardId, column: entry.column.id }, { position: position }).catch(alertFailure);
				};
				view.deleteColumn = function (entry) {
					if (entry.cards.length) {
						dialog.alert('Move or delete the cards in "' + entry.column.name + '" first.');
						return;
					}
					dialog.confirm('Delete the column "' + entry.column.name + '"?', 'Delete').then(function (yes) {
						if (yes) {
							change('DELETE', 'column', { board: boardId, column: entry.column.id }).catch(alertFailure);
						}
					});
				};

				// ---- cards (owner and editors) ----

				view.addBox = function (entry) {
					return view.adding[entry.column.id] || (view.adding[entry.column.id] = { open: false, title: '' });
				};
				view.addCard = function (entry) {
					var box = view.addBox(entry);
					var title = (box.title || '').trim();
					if (!title) {
						box.open = false;
						return;
					}
					change('POST', 'card', { board: boardId }, { columnId: entry.column.id, title: title }).then(function () {
						box.title = ''; // stays open for the next card
					}, alertFailure);
				};

				view.openCard = function (item) {
					var values = {};
					// who a user property can be set to: the members, and anyone the card already has
					var people = (view.board.members || []).map(function (m) {
						return { user: m.user, name: m.name };
					});
					angular.forEach(view.board.properties, function (p) {
						var value = item.card.values[p.id];
						var empty = value === undefined || value === null;
						if (p.kind === 'date') {
							values[p.id] = empty ? null : toDate(value);
						} else {
							values[p.id] = empty ? '' : String(value);
						}
						if (p.kind === 'user' && !empty && !people.some(function (m) { return m.user === value; })) {
							people.push({ user: value, name: view.memberName(value) });
						}
					});
					view.cardDialog = { card: item.card, title: item.card.title, columnId: item.card.columnId, values: values,
						people: people, error: null };
				};
				view.saveCard = function () {
					var d = view.cardDialog;
					if (!view.canEdit || !d) {
						return;
					}
					var values = {};
					angular.forEach(view.board.properties, function (p) {
						var value = d.values[p.id];
						values[p.id] = p.kind === 'date' ? toDay(value) : (value === null || value === undefined ? '' : String(value));
					});
					var body = { title: d.title, values: values };
					if (d.columnId !== d.card.columnId) {
						body.columnId = d.columnId;
					}
					change('PUT', 'card', { board: boardId, card: d.card.id }, body).then(function () {
						view.cardDialog = null;
					}, function (problem) {
						d.error = problem;
					});
				};
				view.deleteCard = function () {
					var d = view.cardDialog;
					dialog.confirm('Delete the card "' + d.card.title + '"?', 'Delete').then(function (yes) {
						if (yes) {
							change('DELETE', 'card', { board: boardId, card: d.card.id }).then(function () {
								view.cardDialog = null;
							}, function (problem) {
								d.error = problem;
							});
						}
					});
				};
				/** A card dropped on a column, at position (0 = top). */
				view.dropCard = function (entry, cardId, position) {
					change('PUT', 'card', { board: boardId, card: cardId }, { columnId: entry.column.id, position: position }).catch(alertFailure);
				};

				// ---- properties (owner) ----

				view.openProperties = function () {
					var names = {};
					angular.forEach(view.board.properties, function (p) {
						names[p.id] = p.name;
					});
					view.propDialog = { name: '', kind: 'text', names: names, error: null };
				};
				view.addProperty = function () {
					var d = view.propDialog;
					change('POST', 'property', { board: boardId }, { name: d.name, kind: d.kind }).then(function () {
						d.name = '';
						d.error = null;
					}, function (problem) {
						d.error = problem;
					});
				};
				view.renameProperty = function (property) {
					var d = view.propDialog;
					change('PUT', 'property', { board: boardId, property: property.id }, { name: d.names[property.id] }).then(function () {
						d.error = null;
					}, function (problem) {
						d.error = problem;
					});
				};
				view.deleteProperty = function (property) {
					dialog.confirm('Delete the property "' + property.name + '" and its value on every card?', 'Delete').then(function (yes) {
						if (yes) {
							change('DELETE', 'property', { board: boardId, property: property.id }).then(function () {
								delete view.propDialog.names[property.id];
							}, function (problem) {
								view.propDialog.error = problem;
							});
						}
					});
				};

				// ---- sharing (owner) ----

				function loadGrants() {
					var d = view.shareDialog;
					return change('GET', 'grants', { board: boardId }).then(function (data) {
						d.grants = (data.grants || []).map(function (grant) {
							grant.access = grant.canEdit ? 'edit' : 'view';
							return grant;
						});
					}, function (problem) {
						d.error = problem;
					});
				}
				view.openShare = function () {
					view.shareDialog = { grants: [], user: '', access: 'view', error: null };
					loadGrants();
				};
				view.shareWith = function () {
					var d = view.shareDialog;
					var user = (d.user || '').trim();
					if (!user) {
						d.error = 'Please type in a username';
						return;
					}
					change('POST', 'grant', { board: boardId }, { user: user, canEdit: d.access === 'edit' }).then(function () {
						d.user = '';
						d.error = null;
						loadGrants();
					}, function (problem) {
						d.error = problem;
					});
				};
				view.setAccess = function (grant) {
					change('POST', 'grant', { board: boardId }, { user: grant.user, canEdit: grant.access === 'edit' }).then(loadGrants,
						function (problem) {
							view.shareDialog.error = problem;
						});
				};
				view.stopSharing = function (user) {
					change('POST', 'revoke', { board: boardId }, { user: user }).then(loadGrants, function (problem) {
						view.shareDialog.error = problem;
					});
				};

				// ---- live updates ----

				function cardState(card) {
					return JSON.stringify([card.columnId, card.title, card.values]);
				}

				/** Highlights the cards that are new or changed in board compared with the one shown. */
				function flashChanges(board) {
					var before = {};
					angular.forEach(view.board.cards, function (card) {
						before[card.id] = cardState(card);
					});
					var changed = {};
					angular.forEach(board.cards, function (card) {
						if (before[card.id] !== cardState(card)) {
							changed[card.id] = true;
						}
					});
					view.flash = changed;
					$timeout(function () {
						if (view.flash === changed) {
							view.flash = {};
						}
					}, 1500);
				}

				/** The board went away (deleted, or no longer shared with you). */
				function gone(message) {
					view.board = null;
					view.columns = [];
					view.isOwner = false;
					view.canEdit = false;
					view.cardDialog = view.propDialog = view.shareDialog = view.prompt = null;
					view.error = message;
				}

				function onLiveChange(event) {
					if (event.client === clientId) {
						return; // our own change: its answer is shown already
					}
					if (event.type === 'board' && event.board && view.board) {
						event.board.role = view.board.role; // the same for us as before
						flashChanges(event.board);
						setBoard(event.board);
						if (view.cardDialog && !view.board.cards.some(function (card) { return card.id === view.cardDialog.card.id; })) {
							view.cardDialog.error = 'Someone else deleted this card';
						}
					} else if (event.type === 'access') {
						load(); // your role, or the members, may have changed
					} else if (event.type === 'revoked') {
						gone('This board is no longer shared with you');
						live.close();
					} else if (event.type === 'deleted') {
						gone('This board has been deleted by its owner');
						live.close();
					}
				}

				var live = { state: view.live, close: angular.noop };
				if (boardId) {
					live = liveEvents('/kanban_project/boards/events?board=' + boardId, {
						post: onLiveChange,
						ready: function (firstTime) {
							if (!firstTime && view.board) {
								load(); // reconnected: catch up on anything missed
							}
						}
					});
					view.live = live.state;
				}
				$scope.$on('$destroy', function () {
					live.close();
				});

				load();
			}]);
})(window.angular);
