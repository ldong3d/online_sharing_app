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
<body ng-controller="AlbumController as view" ng-cloak>
<div class="page">
	<div class="head">
		<a href="/oldwebapp/index">HOME</a><strong>&nbsp;/&nbsp;</strong>
		<a href="" ng-click="view.openAlbum(null)">PHOTO GALLERY</a><span ng-if="view.album"><strong>&nbsp;/&nbsp;</strong><a href="" ng-click="view.openAlbum(view.album.album)">{{view.album.title}}</a></span>
	</div>

	<p class="message" ng-if="view.error">{{view.error}}</p>

	<ul class="grid" ng-if="view.albums">
		<li ng-repeat="album in view.albums">
			<a href="" ng-click="view.openAlbum(album.album)">
				<img ng-if="album.cover" ng-src="{{view.coverUrl(album)}}" alt="" />
				<label>{{album.title}}</label>
			</a>
		</li>
	</ul>

	<ul class="grid" ng-if="view.album">
		<li ng-repeat="picture in view.album.pictures">
			<a ng-href="{{view.pictureUrl(picture)}}">
				<img ng-src="{{view.thumbUrl(picture)}}" alt="" />
				<label>{{picture.name}}</label>
			</a>
		</li>
	</ul>
	<p class="message" ng-if="view.album && !view.album.pictures.length">There are no pictures in this album.</p>
</div>
</body>
</html>
