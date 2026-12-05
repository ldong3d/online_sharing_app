<%@ page session="false" pageEncoding="UTF-8" contentType="text/html;charset=UTF-8"%>
<!DOCTYPE html>
<html ng-app="galleryApp">
<head>
<meta charset="UTF-8">
<title>PHOTO GALLERY</title>
<link rel="stylesheet" href="/oldwebapp/css/common.css" type="text/css"/>
<link rel="stylesheet" href="/oldwebapp/css/gallery.css" type="text/css"/>
<script type="text/javascript" src="/oldwebapp/js/angular.1.8.2.min.js"></script>
<script type="text/javascript" src="/oldwebapp/js/common.js"></script>
<script type="text/javascript" src="/oldwebapp/js/gallery.js"></script>
</head>
<body ng-controller="PictureController as view" ng-keydown="view.onKey($event)" ng-cloak>
<div class="page">
	<div class="head">
		<div class="navigate" ng-if="view.album && view.index() >= 0">
			<strong>{{view.index() + 1}} OF {{view.album.pictures.length}}</strong>
			<strong>&nbsp;&nbsp;&nbsp;</strong>
			<input type="button" ng-click="view.previous()" ng-disabled="!view.hasPrevious()" value="&lt;PREVIOUS">
			<strong>&nbsp;&nbsp;</strong>
			<input type="button" ng-click="view.next()" ng-disabled="!view.hasNext()" value="NEXT &gt;">
		</div>
		<div class="dir">
			<a href="/oldwebapp/index">HOME</a><strong>&nbsp;/&nbsp;</strong>
			<a href="/oldwebapp/thumbnail.do">PHOTO GALLERY</a><span ng-if="view.album"><strong>&nbsp;/&nbsp;</strong><a ng-href="{{view.albumUrl()}}">{{view.album.title}}</a></span>
		</div>
	</div>

	<p class="message" ng-if="view.error">{{view.error}}</p>
	<p class="message" ng-if="view.album && view.index() < 0">This picture is not in the album.</p>

	<div class="picture" ng-if="view.album && view.index() >= 0">
		<img ng-src="{{view.imageUrl()}}" alt="{{view.pic}}" />
	</div>
</div>
</body>
</html>
