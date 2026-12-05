<%@ page session="false" pageEncoding="UTF-8" contentType="text/html;charset=UTF-8"%>
<!DOCTYPE html>
<html ng-app="thumbnailApp">
<head>
<meta charset="UTF-8">
<title>View Thumbnail</title>
<link rel="stylesheet" href="/oldwebapp/css/icons.css" type="text/css"/>
<link rel="stylesheet" href="/oldwebapp/css/viewthumbnail.css" type="text/css"/>
<script type="text/javascript" src="/oldwebapp/js/angular.1.8.2.min.js"></script>
<script type="text/javascript" src="/oldwebapp/js/common.js"></script>
<script type="text/javascript" src="/oldwebapp/js/picturesource.js"></script>
<script type="text/javascript" src="/oldwebapp/js/viewthumbnail.js"></script>
</head>
<body ng-controller="ThumbnailController as view" ng-cloak>
<div class="page">
	<div id="lang">
		<table><tr><td>
			<a href="" ng-click="view.setLanguage('en')"><strong>English</strong></a><strong>&nbsp;&nbsp;/&nbsp;&nbsp;</strong>
			<a href="" ng-click="view.setLanguage('ch')"><strong>中文</strong></a>
		</td></tr></table>
	</div>

	<div class="head" ng-if="view.folderPath">
		<div id="backhome">
			<a ng-href="{{view.homeUrl()}}"><img src="/oldwebapp/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_star" />
				<strong>{{view.isPublic ? view.text.backShare : view.text.backHome}}</strong></a>
		</div>

		<div id="parentfolder">
			<table cellpadding="0" cellspacing="0" border="0" ng-if="!view.isRoot()"><tr><td>
				<a href="" ng-click="view.open(view.parentPath())"><img src="/oldwebapp/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_arrow_turn_up" /> {{view.text.parent}}</a>
			</td></tr></table>
		</div>

		<div id="nav">
			<table cellpadding="0" cellspacing="0" border="0"><tr><td>
				<a href="" ng-click="view.open(view.root())"><strong>{{view.text.root}}</strong></a><span ng-repeat="crumb in view.crumbs"><strong>&nbsp;&gt;&gt;&nbsp;</strong><a href="" ng-click="view.open(crumb.path)"><strong>{{crumb.name}}</strong></a></span>
			</td></tr></table>
		</div>
	</div>

	<div class="thumbnail">
		<p class="message" ng-if="view.loadError">{{view.text.loadFailed}}</p>
		<p class="message" ng-if="!view.loading && !view.loadError && !view.folders.length && !view.pictures.length">{{view.text.empty}}</p>
		<ul class="grid">
			<li ng-repeat="name in view.folders track by $index">
				<a href="" ng-click="view.open(view.childPath(name))">
					<label><img alt="folder" src="/oldwebapp/images/icon/folder.JPG" /></label>
					<label>{{name}}</label>
				</a>
			</li>
		</ul>
		<ul class="grid">
			<li ng-repeat="name in view.pictures track by $index">
				<a ng-href="{{view.pictureUrl(name)}}">
					<label><img alt="{{name}}" ng-src="{{view.thumbnailUrl(name)}}" /></label>
					<label>{{name}}</label>
				</a>
			</li>
		</ul>
	</div>
</div>
</body>
</html>
