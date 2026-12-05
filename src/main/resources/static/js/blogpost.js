/*
 * Blog post page (WEB-INF/views/blogpost.jsp).
 *   ?topic=X            shows the post
 *   ?topic=X&edit=true  edits its title and text
 *   ?new=true           writes a new post
 * Data comes from /blog/post (GET, POST, PUT, DELETE).
 */
(function (angular) {
	'use strict';

	angular.module('blogPostApp', ['oldwebapp.common'])

		.controller('BlogPostController', ['$http', '$location', '$scope', '$window', 'dialog',
			function ($http, $location, $scope, $window, dialog) {
				var page = this;

				page.mode = null; // 'view', 'edit' or 'new'
				page.post = null;
				page.form = { topic: '', text: '' };
				page.error = null;
				page.saving = false;

				function goToList() {
					$window.location.href = '/oldwebapp/blog.do';
				}

				function readUrl() {
					var params = $location.search();
					page.error = null;
					if (params['new'] === 'true') {
						page.mode = 'new';
						page.post = null;
						page.form = { topic: '', text: '' };
						return;
					}
					var topic = typeof params.topic === 'string' ? params.topic : '';
					if (!topic) {
						goToList();
						return;
					}
					page.mode = params.edit === 'true' ? 'edit' : 'view';
					if (page.post && page.post.topic === topic) {
						startForm();
						return;
					}
					$http.get('/oldwebapp/blog/post', { params: { topic: topic } }).then(function (response) {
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
					}
				}

				function failed(response) {
					page.error = (response.data && response.data.error) || 'Could not save the post';
				}

				page.newPost = function () {
					$location.search({ 'new': 'true' });
				};
				page.edit = function () {
					if (page.post) {
						$location.search({ topic: page.post.topic, edit: 'true' });
					}
				};
				page.cancel = function () {
					if (page.mode === 'new') {
						goToList();
					} else {
						$location.search({ topic: page.post.topic });
					}
				};

				page.submit = function () {
					var topic = (page.form.topic || '').trim();
					page.error = null;
					if (!topic) {
						page.error = 'Please type in a title';
						return;
					}
					page.saving = true;
					var body = { topic: topic, text: page.form.text || '' };
					var request = page.mode === 'new'
						? $http.post('/oldwebapp/blog/post', body)
						: $http.put('/oldwebapp/blog/post', body, { params: { topic: page.post.topic } });
					request.then(function () {
						if (page.mode === 'new') {
							goToList();
						} else {
							page.post = null; // reload the saved version
							$location.search({ topic: topic });
						}
					}, failed).finally(function () {
						page.saving = false;
					});
				};

				page.remove = function () {
					if (!page.post || page.mode !== 'view') {
						return;
					}
					dialog.confirm('Do You Want to Delete This Post?', 'Delete').then(function (yes) {
						if (!yes) {
							return;
						}
						$http.delete('/oldwebapp/blog/post', { params: { topic: page.post.topic } })
							.then(goToList, function (response) {
								dialog.alert((response.data && response.data.error) || 'Could not delete the post');
							});
					});
				};

				$scope.$on('$locationChangeSuccess', readUrl);
			}]);
})(window.angular);
