/*
 * A project board (static/views/board.html, ?id=N): Kanban columns of cards. Each card
 * has a title and a value for each of the board's properties (text or number); a
 * column's header adds up its cards' numbers.
 *
 * What you can do depends on your role, which the board tells (BoardController checks it
 * again on every request): the owner does everything; "can edit" adds, changes, moves
 * (drag and drop, or the card's Column) and deletes cards; "can view" only looks.
 * Every change answers with the whole board, which replaces the one shown.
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

		.controller('BoardController', ['$http', '$location', '$window', '$q', '$scope', 'dialog',
			function ($http, $location, $window, $q, $scope, dialog) {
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
										return { name: p.name, value: String(card.values[p.id]), kind: p.kind };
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
					return $http.get('/oldwebapp/boards/board', { params: { id: boardId } }).then(function (response) {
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
					return $http({ method: method, url: '/oldwebapp/boards/' + url, params: params, data: body }).then(function (response) {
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
								$window.location.href = '/oldwebapp/boards.do';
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
					angular.forEach(view.board.properties, function (p) {
						var value = item.card.values[p.id];
						values[p.id] = value === undefined || value === null ? '' : String(value);
					});
					view.cardDialog = { card: item.card, title: item.card.title, columnId: item.card.columnId, values: values, error: null };
				};
				view.saveCard = function () {
					var d = view.cardDialog;
					if (!view.canEdit || !d) {
						return;
					}
					var body = { title: d.title, values: d.values };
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

				// someone you share with may have changed the board: look again when you come back to the tab
				function refresh() {
					if (view.board && !view.cardDialog && !view.propDialog && !view.prompt) {
						load();
					}
				}
				$window.addEventListener('focus', refresh);
				$scope.$on('$destroy', function () {
					$window.removeEventListener('focus', refresh);
				});

				load();
			}]);
})(window.angular);
