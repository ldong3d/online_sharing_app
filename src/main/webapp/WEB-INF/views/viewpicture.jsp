<%@ page session="false" pageEncoding="UTF-8" contentType="text/html;charset=UTF-8"%>
<!DOCTYPE html>
<html ng-app="pictureApp">
<head>
<meta charset="UTF-8">
<title>View Picture</title>
<link rel="stylesheet" href="/oldwebapp/css/icons.css" type="text/css"/>
<link rel="stylesheet" href="/oldwebapp/css/viewpicture.css" type="text/css"/>
<script type="text/javascript" src="/oldwebapp/js/angular.1.8.2.min.js"></script>
<script type="text/javascript" src="/oldwebapp/js/common.js"></script>
<script type="text/javascript" src="/oldwebapp/js/picturesource.js"></script>
<script type="text/javascript" src="/oldwebapp/js/viewpicture.js"></script>
</head>
<body ng-controller="PictureController as view" ng-keydown="view.onKey($event)" ng-cloak>
<div class="page">
	<div id="lang">
		<table><tr><td>
			<a href="" ng-click="view.setLanguage('en')"><strong>English</strong></a><strong>&nbsp;&nbsp;/&nbsp;&nbsp;</strong>
			<a href="" ng-click="view.setLanguage('ch')"><strong>中文</strong></a>
		</td></tr></table>
	</div>

	<div class="head" ng-if="view.folderPath">
		<div id="backhome">
			<strong>&nbsp;&nbsp;&nbsp;</strong><a ng-href="{{view.homeUrl()}}"><img src="/oldwebapp/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_star" />
				<strong>{{view.isPublic ? view.text.backShare : view.text.backHome}}</strong></a>
		</div>

		<div id="parentfolder">
			<table cellpadding="0" cellspacing="0" border="0" ng-if="view.folderPath !== view.root()"><tr><td>
				<a ng-href="{{view.thumbnailsUrl(view.folderPath)}}"><img src="/oldwebapp/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_arrow_turn_up" /> {{view.text.parent}}</a>
			</td></tr></table>
		</div>

		<div id="nav">
			<table cellpadding="0" cellspacing="0" border="0"><tr><td>
				<a ng-href="{{view.thumbnailsUrl(view.root())}}"><strong>{{view.text.root}}</strong></a><span ng-repeat="crumb in view.crumbs"><strong>&nbsp;&gt;&gt;&nbsp;</strong><a ng-href="{{view.thumbnailsUrl(crumb.path)}}"><strong>{{crumb.name}}</strong></a></span>
			</td></tr></table>
		</div>
	</div>

	<div id="piccontrol" ng-if="view.pic">
		<table cellpadding="0" cellspacing="0" border="0">
			<tr><td>
				<span ng-if="view.index() >= 0">{{view.counter()}}</span>
				<span class="message" ng-if="view.loaded && !view.loadError && view.index() < 0">{{view.text.notFound}}</span>
				<span class="message" ng-if="view.loadError">{{view.text.loadFailed}}</span>
			</td></tr>
			<tr><td>
				<input type="button" ng-click="view.previous()" ng-disabled="!view.hasPrevious()" value="&lt;&lt; {{view.text.previous}}"/>
				<strong ng-if="view.canRotate">&nbsp;&nbsp;&nbsp;&nbsp;<img src="/oldwebapp/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_arrow_refresh_blue" /><a href="" class="rotate" ng-click="view.rotate()">{{view.text.rotate}}</a>&nbsp;&nbsp;&nbsp;&nbsp;</strong><strong ng-if="!view.canRotate">&nbsp;&nbsp;&nbsp;&nbsp;</strong>
				<input type="button" ng-click="view.next()" ng-disabled="!view.hasNext()" value="{{view.text.next}} &gt;&gt;"/>
			</td></tr>
		</table>
	</div>

	<div class="picture" ng-if="view.pic">
		<table><tr><td>
			<img alt="{{view.pic}}" ng-src="{{view.imageUrl()}}" />
		</td></tr></table>
	</div>
</div>
</body>
</html>
