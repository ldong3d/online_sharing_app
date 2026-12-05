/*
 * Upload page (WEB-INF/views/upload.jsp).
 * Loads the folder tree from /upload/folders, lets the user pick a destination
 * folder, and uploads the chosen or dropped files one at a time to /upload,
 * showing progress for each.
 */
(function (angular) {
	'use strict';

	var TEXT = {
		en: {
			title: 'Upload Files',
			uploadTo: 'Upload Files to',
			root: 'Root Folder',
			selectFolder: 'Please Select Destination Folder!',
			choose: 'Click Here To Upload Files',
			drop: 'or drop files here',
			waiting: 'Waiting',
			done: 'Done',
			failed: 'Failed',
			loadFailed: 'Could not load your folders.'
		},
		ch: {
			title: '上传文件',
			uploadTo: '上传目标文件夹',
			root: '根目录',
			selectFolder: '请用下面的浏览器选择和更改目标文件夹',
			choose: '上传文件请点击这里',
			drop: '或把文件拖到这里',
			waiting: '等待中',
			done: '完成',
			failed: '失败',
			loadFailed: '无法读取文件夹。'
		}
	};

	angular.module('uploadApp', [])

		// read and update ?folderpath= in the real URL (not a #! hash URL); leave links alone
		.config(['$locationProvider', function ($locationProvider) {
			$locationProvider.html5Mode({ enabled: true, requireBase: false, rewriteLinks: false });
		}])

		// <div file-drop="ctrl.addFiles(files)">: calls the expression with the dropped files
		.directive('fileDrop', ['$parse', function ($parse) {
			return {
				restrict: 'A',
				link: function (scope, element, attrs) {
					var onDrop = $parse(attrs.fileDrop);
					element.on('dragover', function (event) {
						event.preventDefault();
						element.addClass('dragover');
					});
					element.on('dragleave', function () {
						element.removeClass('dragover');
					});
					element.on('drop', function (event) {
						event.preventDefault();
						element.removeClass('dragover');
						var dt = event.dataTransfer || (event.originalEvent && event.originalEvent.dataTransfer);
						if (dt && dt.files && dt.files.length) {
							scope.$apply(function () {
								onDrop(scope, { files: dt.files });
							});
						}
					});
				}
			};
		}])

		// <input type="file" file-select="ctrl.addFiles(files)">: same, for the file picker
		.directive('fileSelect', ['$parse', function ($parse) {
			return {
				restrict: 'A',
				link: function (scope, element, attrs) {
					var onSelect = $parse(attrs.fileSelect);
					element.on('change', function () {
						var files = element[0].files;
						if (files && files.length) {
							scope.$apply(function () {
								onSelect(scope, { files: files });
							});
						}
						element[0].value = ''; // so choosing the same file again still fires
					});
				}
			};
		}])

		.controller('UploadController', ['$http', '$location', '$window', function ($http, $location, $window) {
			var up = this;

			up.lang = 'en';
			up.text = TEXT.en;
			up.root = null;
			up.loadError = false;
			up.folderPath = initialFolder();
			up.open = {};
			up.uploads = [];
			var busy = false;

			// read from the raw URL: links built with JSP <c:param> encode spaces as "+"
			function initialFolder() {
				var match = /[?&]folderpath=([^&]*)/.exec($window.location.search);
				var path = match ? decodeURIComponent(match[1].replace(/\+/g, ' ')) : '';
				return path || 'home';
			}

			// open every folder on the way to the selected one
			function openPathTo(path) {
				var parts = path.split('/');
				for (var i = 1; i <= parts.length; i++) {
					up.open[parts.slice(0, i).join('/')] = true;
				}
			}

			function load(lang) {
				var url = '/oldwebapp/upload/folders' + (lang ? '?lang=' + lang : '');
				$http.get(url).then(function (response) {
					up.lang = response.data.lang === 'ch' ? 'ch' : 'en';
					up.text = TEXT[up.lang];
					up.root = response.data.root;
					up.loadError = false;
					openPathTo(up.folderPath);
				}, function () {
					up.loadError = true;
				});
			}

			up.setLanguage = function (lang) {
				load(lang);
			};

			// "home/docs/2024" shown as "Root Folder / docs / 2024"
			up.displayPath = function () {
				return up.folderPath.replace(/^home/, up.text.root).split('/').join(' / ');
			};

			up.select = function (folder) {
				up.folderPath = folder.path;
				openPathTo(folder.path);
				$location.search('folderpath', folder.path).replace(); // so a refresh keeps the folder
			};

			up.toggle = function (folder) {
				up.open[folder.path] = !up.open[folder.path];
			};

			up.addFiles = function (files) {
				for (var i = 0; i < files.length; i++) {
					up.uploads.push({ file: files[i], name: files[i].name, size: files[i].size,
						folderPath: up.folderPath, progress: 0, status: 'waiting', error: null });
				}
				next();
			};

			// uploads one file at a time, in the order they were added
			function next() {
				if (busy) {
					return;
				}
				var item = null;
				for (var i = 0; i < up.uploads.length; i++) {
					if (up.uploads[i].status === 'waiting') {
						item = up.uploads[i];
						break;
					}
				}
				if (!item) {
					return;
				}
				busy = true;
				item.status = 'uploading';
				$http.post('/oldwebapp/upload?folderpath=' + encodeURIComponent(item.folderPath), item.file, {
					headers: { 'Content-Type': 'application/octet-stream', 'X-File-Name': encodeURIComponent(item.name) },
					transformRequest: angular.identity,
					uploadEventHandlers: {
						progress: function (event) {
							if (event.lengthComputable && event.total) {
								item.progress = Math.round(100 * event.loaded / event.total);
							}
						}
					}
				}).then(function () {
					item.progress = 100;
					item.status = 'done';
				}, function (response) {
					item.status = 'failed';
					item.error = (response.data && response.data.error) || null;
				}).finally(function () {
					busy = false;
					next();
				});
			}

			up.sizeText = function (bytes) {
				if (bytes >= 1048576) {
					return (bytes / 1048576).toFixed(1) + ' MB';
				}
				if (bytes >= 1024) {
					return Math.round(bytes / 1024) + ' KB';
				}
				return bytes + ' B';
			};

			load(null);
		}]);
})(window.angular);
