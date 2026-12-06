/*
 * Photo gallery pages:
 *   displaythumbnail.jsp  /thumbnail.do          the albums
 *                         /thumbnail.do?album=X  album X's thumbnails
 *   displaypicture.jsp    /showpic.do?album=X&pic=3.jpg  one picture with Previous/Next
 * Data from /gallery/albums and /gallery/album; pictures are the static files under /photo/.
 * Old links with ?dir=/photo/X/ still work.
 */
(function (angular) {
	'use strict';

	var PHOTO = '/kanban_project/photo/';

	angular.module('galleryApp', ['oldwebapp.common'])

		.factory('galleryParams', ['$location', function ($location) {
			return function () {
				var params = $location.search();
				var album = typeof params.album === 'string' ? params.album : '';
				if (!album && typeof params.dir === 'string') {
					var m = /^\/?photo\/([^\/]+)\/?$/.exec(params.dir);
					album = m ? m[1] : '';
				}
				return { album: album, pic: typeof params.pic === 'string' ? params.pic : '' };
			};
		}])

		.controller('AlbumController', ['$http', '$location', '$scope', 'galleryParams',
			function ($http, $location, $scope, galleryParams) {
				var view = this;
				view.albums = null; // the album list, when no album is chosen
				view.album = null; // the chosen album
				view.error = null;

				view.coverUrl = function (album) {
					return PHOTO + album.album + '/' + album.cover;
				};
				view.thumbUrl = function (picture) {
					return PHOTO + view.album.album + '/' + (picture.icon || picture.name);
				};
				view.pictureUrl = function (picture) {
					return '/kanban_project/showpic.do?album=' + encodeURIComponent(view.album.album) +
						'&pic=' + encodeURIComponent(picture.name);
				};
				view.openAlbum = function (name) {
					$location.search(name ? { album: name } : {});
				};

				function load() {
					var album = galleryParams().album;
					view.error = null;
					if (!album) {
						view.album = null;
						$http.get('/kanban_project/gallery/albums').then(function (response) {
							view.albums = response.data.albums;
						}, function () {
							view.error = 'Could not load the albums.';
						});
						return;
					}
					view.albums = null;
					$http.get('/kanban_project/gallery/album', { params: { album: album } }).then(function (response) {
						view.album = response.data;
					}, function (response) {
						view.album = null;
						view.error = (response.data && response.data.error) || 'Could not load the album.';
					});
				}

				$scope.$on('$locationChangeSuccess', load);
			}])

		.controller('PictureController', ['$http', '$location', '$scope', 'galleryParams',
			function ($http, $location, $scope, galleryParams) {
				var view = this;
				view.album = null;
				view.pic = '';
				view.error = null;
				var loadedAlbum = null;

				view.index = function () {
					if (!view.album) {
						return -1;
					}
					for (var i = 0; i < view.album.pictures.length; i++) {
						if (view.album.pictures[i].name === view.pic) {
							return i;
						}
					}
					return -1;
				};
				view.hasPrevious = function () {
					return view.index() > 0;
				};
				view.hasNext = function () {
					var i = view.index();
					return i >= 0 && i < view.album.pictures.length - 1;
				};
				function show(i) {
					$location.search('pic', view.album.pictures[i].name);
				}
				view.previous = function () {
					if (view.hasPrevious()) {
						show(view.index() - 1);
					}
				};
				view.next = function () {
					if (view.hasNext()) {
						show(view.index() + 1);
					}
				};
				view.onKey = function (event) {
					if (event.keyCode === 37) {
						view.previous();
					} else if (event.keyCode === 39) {
						view.next();
					}
				};
				view.imageUrl = function () {
					return PHOTO + view.album.album + '/' + view.pic;
				};
				view.albumUrl = function () {
					return '/kanban_project/thumbnail.do?album=' + encodeURIComponent(view.album.album);
				};

				$scope.$on('$locationChangeSuccess', function () {
					var params = galleryParams();
					view.pic = params.pic;
					if (params.album === loadedAlbum) {
						return;
					}
					loadedAlbum = params.album;
					view.error = null;
					if (!params.album) {
						view.error = 'No album was chosen.';
						return;
					}
					$http.get('/kanban_project/gallery/album', { params: { album: params.album } }).then(function (response) {
						view.album = response.data;
					}, function (response) {
						view.album = null;
						view.error = (response.data && response.data.error) || 'Could not load the album.';
					});
				});
			}]);
})(window.angular);
