/*
 * Where the thumbnail and picture pages (and the share page) get their data, and how
 * they link to each other. Load after common.js. The same pages serve three cases:
 *   private  /viewthumbnail.do?folderpath=...            (logged in; your own files)
 *   public   /public/publicviewthumbnail.do?p1=..&p2=..  (anyone; only files marked Public)
 *   shared   /shared/viewthumbnail.do?p1=..&p2=..        (logged in; a folder someone shared with you)
 * In public and shared URLs p1 is the folder, p2 the owner, and root the shared folder the
 * visitor started from (omitted while they are in it), which the breadcrumbs start at.
 */
(function (angular) {
	'use strict';

	angular.module('oldwebapp.pictures', ['oldwebapp.common'])
		.factory('pictureSource', ['$location', '$window', function ($location, $window) {
			function param(name) {
				var value = $location.search()[name];
				return (typeof value === 'string' && value) ? value : null;
			}
			function enc(value) {
				return encodeURIComponent(value);
			}

			var path = $window.location.pathname;
			if (!/\/public\//.test(path) && !/\/shared\//.test(path)) {
				return {
					isPublic: false,
					canRotate: true,
					folder: function () {
						return param('folderpath') || 'home';
					},
					root: function () {
						return 'home';
					},
					setFolder: function (path) {
						$location.search('folderpath', path === 'home' ? null : path);
					},
					listUrl: '/kanban_project/pictures',
					listParams: function (folder) {
						return { folderpath: folder };
					},
					thumbnailUrl: function (folder, name) {
						return '/kanban_project/getpicture.do?folderpath=' + enc(folder) + '&pic=' + enc(name) + '&size=small';
					},
					imageUrl: function (folder, name) {
						return '/kanban_project/getpicture.do?folderpath=' + enc(folder) + '&pic=' + enc(name) + '&size=big';
					},
					pictureUrl: function (folder, name) {
						return '/kanban_project/viewpicture.do?folderpath=' + enc(folder) + '&pic=' + enc(name);
					},
					thumbnailsUrl: function (folder) {
						return '/kanban_project/viewthumbnail.do' + (folder === 'home' ? '' : '?folderpath=' + enc(folder));
					},
					homeUrl: function (folder) {
						return '/kanban_project/index?folderpath=' + enc(folder);
					}
				};
			}

			// the two kinds of share differ only in their addresses
			var shared = /\/shared\//.test(path);
			var url = shared ? {
				base: '/kanban_project/shared/',
				browse: '/kanban_project/shared/browse.do',
				thumbnails: '/kanban_project/shared/viewthumbnail.do',
				picture: '/kanban_project/shared/viewpicture.do'
			} : {
				base: '/kanban_project/public/',
				browse: '/kanban_project/public/publicshare.do',
				thumbnails: '/kanban_project/public/publicviewthumbnail.do',
				picture: '/kanban_project/public/publicviewpicture.do'
			};

			function owner() {
				return param('p2') || '';
			}
			function root() {
				return param('root') || param('p1') || 'home';
			}
			// ?p1=folder&p2=owner[&root=shared folder]
			function query(folder) {
				return '?p1=' + enc(folder) + '&p2=' + enc(owner()) + (root() !== folder ? '&root=' + enc(root()) : '');
			}
			return {
				isPublic: true,
				isShared: shared,
				canRotate: false,
				filesUrl: url.base + 'files',
				downloadUrl: url.base + 'download',
				folder: function () {
					return param('p1') || 'home';
				},
				root: root,
				setFolder: function (path) {
					var params = { p1: path, p2: owner() };
					if (root() !== path) {
						params.root = root();
					}
					$location.search(params);
				},
				listUrl: url.base + 'pictures',
				listParams: function (folder) {
					return { user: owner(), folderpath: folder };
				},
				thumbnailUrl: function (folder, name) {
					return url.base + 'picture?user=' + enc(owner()) + '&folderpath=' + enc(folder) +
						'&pic=' + enc(name) + '&size=small';
				},
				imageUrl: function (folder, name) {
					return url.base + 'picture?user=' + enc(owner()) + '&folderpath=' + enc(folder) +
						'&pic=' + enc(name) + '&size=big';
				},
				pictureUrl: function (folder, name) {
					return url.picture + query(folder) + '&pic=' + enc(name);
				},
				thumbnailsUrl: function (folder) {
					return url.thumbnails + query(folder);
				},
				homeUrl: function (folder) {
					return url.browse + query(folder);
				}
			};
		}])

		// "home/docs/2024" with root "home" -> [{name: 'docs', path: 'home/docs'}, {name: '2024', ...}]
		.value('crumbsOf', function (folderPath, root) {
			var crumbs = [];
			if (folderPath.indexOf(root + '/') !== 0) {
				return crumbs;
			}
			var parts = folderPath.substring(root.length + 1).split('/');
			var path = root;
			for (var i = 0; i < parts.length; i++) {
				path += '/' + parts[i];
				crumbs.push({ name: parts[i], path: path });
			}
			return crumbs;
		});
})(window.angular);
