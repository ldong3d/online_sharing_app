<%@ page session="false" pageEncoding="UTF-8" contentType="text/html;charset=UTF-8"%>
<!DOCTYPE html>
<html ng-app="indexApp">
<head>
<meta charset="UTF-8">
<title>Alice's Home Page</title>
<link rel="shortcut icon" href="/favicon.ico"/>
<link rel="stylesheet" href="/oldwebapp/css/icons.css" type="text/css"/>
<link rel="stylesheet" href="/oldwebapp/css/common.css" type="text/css"/>
<link rel="stylesheet" href="/oldwebapp/css/index.css" type="text/css"/>
<script type="text/javascript" src="/oldwebapp/js/angular.1.8.2.min.js"></script>
<script type="text/javascript" src="/oldwebapp/js/common.js"></script>
<script type="text/javascript" src="/oldwebapp/js/index.js"></script>
</head>
<body ng-controller="IndexController as home" ng-cloak>
<app-dialog></app-dialog>
<div id="page">
	<div class="header">
		<div id="lang">
			<a href="" ng-click="home.setLanguage('en')"><strong>English</strong></a><strong> / </strong>
			<a href="" ng-click="home.setLanguage('ch')"><strong>中文</strong></a>
		</div>
		<p>&nbsp;</p>
	</div>

	<div class="menu">
		<ul class="menu1list">
			<li class="menu1"><a href="" ng-click="home.open('home')"><strong>{{home.text.home}}</strong></a></li>
			<li class="menu1"><a href=""><strong>{{home.text.upload}}</strong></a>
				<ul class="menu2list">
					<li class="menu2"><a href="" ng-click="home.startNewFolder()"><strong>{{home.text.newFolder}}</strong></a></li>
					<li class="menu2"><a href="" ng-click="home.upload()"><strong>{{home.text.upload}}</strong></a></li>
					<li class="menu2"><a href="" ng-click="home.download()"><strong>{{home.text.download}}</strong></a></li>
					<li class="menu2"><a href="" ng-click="home.startRename()"><strong>{{home.text.rename}}</strong></a></li>
					<li class="menu2"><a href="" ng-click="home.remove()"><strong>{{home.text.remove}}</strong></a></li>
				</ul>
			</li>
			<li class="menu1"><a href="" ng-click="home.notAvailable()"><strong>{{home.text.albums}}</strong></a>
				<ul class="menu2list">
					<li class="menu2"><a href="" ng-click="home.notAvailable()"><strong>{{home.text.listAlbums}}</strong></a></li>
					<li class="menu2"><a href="" ng-click="home.notAvailable()"><strong>{{home.text.newAlbum}}</strong></a></li>
					<li class="menu2"><a href="" ng-click="home.notAvailable()"><strong>{{home.text.downloadAlbums}}</strong></a></li>
					<li class="menu2"><a href="" ng-click="home.notAvailable()"><strong>{{home.text.renameAlbum}}</strong></a></li>
					<li class="menu2"><a href="" ng-click="home.notAvailable()"><strong>{{home.text.deleteAlbum}}</strong></a></li>
				</ul>
			</li>
			<li class="menu1"><a href="" ng-click="home.notAvailable()"><strong>{{home.text.friends}}</strong></a>
				<ul class="menu2list">
					<li class="menu2"><a href="" ng-click="home.notAvailable()"><strong>{{home.text.listFriends}}</strong></a></li>
					<li class="menu2"><a href="" ng-click="home.notAvailable()"><strong>{{home.text.searchFriends}}</strong></a></li>
					<li class="menu2"><a href="" ng-click="home.notAvailable()"><strong>{{home.text.removeFriend}}</strong></a></li>
				</ul>
			</li>
			<li class="menu1"><a href=""><strong>{{home.text.shareFiles}}</strong></a>
				<ul class="menu2list">
					<li class="menu2"><a href="" ng-click="home.share('Public')"><strong>{{home.text.sharePublic}}</strong></a></li>
					<li class="menu2"><a href="" ng-click="home.share('Friend')"><strong>{{home.text.shareFriend}}</strong></a></li>
					<li class="menu2"><a href="" ng-click="home.share('No')"><strong>{{home.text.shareCancel}}</strong></a></li>
					<li class="menu2"><a href="" ng-click="home.showShareLink()"><strong>{{home.text.shareLink}}</strong></a></li>
				</ul>
			</li>
			<li class="menu1"><a href="" ng-click="home.notAvailable()"><strong>{{home.text.shareAlbums}}</strong></a></li>
			<li class="menu1"><a href="" ng-click="home.notAvailable()"><strong>{{home.text.manageAccount}}</strong></a></li>
			<li class="menu1"><a href="/oldwebapp/blog.do"><strong>{{home.text.blog}}</strong></a></li>
		</ul>
	</div>

	<div class="rightbar">
		<ul class="logout">
			<li>{{home.text.signedInAs}}</li>
			<li class="name">{{home.welcome.lastName}}&nbsp;&nbsp;{{home.welcome.firstName}}</li>
			<li>{{home.text.lastLogin}}</li>
			<li class="time">{{home.welcome.lastLogin | date:'yyyy/MM/dd HH:mm a'}}</li>
			<li><input type="button" onclick="window.location='/oldwebapp/logout'" value="{{home.text.logout}}"></li>
		</ul>
	</div>

	<div id="middlebar">
		<table cellpadding="0" cellspacing="0">
			<tr><td class="nav"><a href="" ng-click="home.open('home')"><img src="/oldwebapp/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_star" />{{home.text.myHome}}</a><span ng-repeat="crumb in home.crumbs"> &gt;&gt;<a href="" ng-click="home.open(crumb.path)">{{crumb.name}}</a></span></td></tr>
		</table>
		<ul class="filelist">
			<li class="desc"><input class="checkbox" type="checkbox" ng-model="home.allChecked" ng-change="home.checkAll()"><strong class="label1">{{home.text.name}}</strong><strong class="label2">{{home.text.size}}</strong><strong class="label3">{{home.text.modified}}</strong><strong class="label4">{{home.text.shareTo}}</strong></li>
			<li class="parentfolder" ng-if="home.folderPath && home.folderPath !== 'home'"><a href="" ng-click="home.open(home.parentPath())"><img src="/oldwebapp/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_arrow_turn_up" /> {{home.text.parent}}</a></li>
		</ul>
		<div id="navdetail">
			<ul class="filelist">
				<li id="newfolderli" ng-if="home.creating"><strong class="label1"><img src="/oldwebapp/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_folder" /><input id="newfolderinput" type="text" ng-model="home.newFolderName"
					ng-keyup="$event.keyCode === 13 && home.createFolder()"><input type="button" value="{{home.text.create}}" ng-click="home.createFolder()"><input type="button" value="{{home.text.cancel}}" ng-click="home.cancelNewFolder()"></strong></li>

				<li class="message" ng-if="home.loadError">{{home.text.loadFailed}}</li>
				<li class="message" ng-if="!home.loading && !home.loadError && !home.folders.length && !home.files.length">{{home.text.empty}}</li>

				<li ng-repeat="folder in home.folders" ng-class="home.renaming.item === folder ? 'detaillistrename' : 'detaillist'">
					<input class="checkbox" type="checkbox" ng-model="folder.checked" ng-disabled="home.renaming.item === folder">
					<a href="" ng-if="home.renaming.item !== folder" ng-click="home.open(home.childPath(folder.name))"><strong class="label1"><img src="/oldwebapp/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_folder" />{{folder.name}}</strong><strong class="label2">&nbsp;</strong><strong class="label3">{{folder.modified | date:'yyyy/MM/dd HH:mm a'}}</strong><strong class="label4">{{home.shareText(folder.share)}}</strong></a>
					<span ng-if="home.renaming.item === folder"><strong class="label1"><img src="/oldwebapp/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_folder" /><input class="folderinputrename" type="text" ng-model="home.renameTo" ng-keyup="$event.keyCode === 13 && home.confirmRename()"><input type="button" value="{{home.text.renameButton}}" ng-click="home.confirmRename()"><input type="button" value="{{home.text.cancel}}" ng-click="home.cancelRename()"></strong><strong class="label4">{{home.shareText(folder.share)}}</strong></span>
				</li>

				<li ng-repeat="file in home.files" ng-class="home.renaming.item === file ? 'detaillistrename' : 'detaillist'">
					<input class="checkbox" type="checkbox" ng-model="file.checked" ng-disabled="home.renaming.item === file">
					<span ng-if="home.renaming.item !== file">
						<a ng-if="home.isPicture(file)" ng-href="{{home.pictureUrl(file)}}"><strong class="label1"><img src="/oldwebapp/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_page_white_blue" />{{file.name}}</strong></a>
						<strong class="label1" ng-if="!home.isPicture(file)"><img src="/oldwebapp/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_page_white_blue" />{{file.name}}</strong><strong class="label2">{{home.sizeText(file.size)}}</strong><strong class="label3">{{file.modified | date:'yyyy/MM/dd HH:mm a'}}</strong><strong class="label4">{{home.shareText(file.share)}}</strong>
					</span>
					<span ng-if="home.renaming.item === file"><strong class="label1"><img src="/oldwebapp/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_page_white_blue" /><input class="fileinputrename" type="text" ng-model="home.renameTo" ng-keyup="$event.keyCode === 13 && home.confirmRename()"><input type="button" value="{{home.text.renameButton}}" ng-click="home.confirmRename()"><input type="button" value="{{home.text.cancel}}" ng-click="home.cancelRename()"></strong><strong class="label2">{{home.sizeText(file.size)}}</strong><strong class="label3">{{file.modified | date:'yyyy/MM/dd HH:mm a'}}</strong><strong class="label4">{{home.shareText(file.share)}}</strong></span>
				</li>
			</ul>
		</div>
	</div>

	<div class="leftbar">
		<ul class="fileactionlist">
			<li><a href="" ng-click="home.startNewFolder()"><strong class="actionlabel"><img src="/oldwebapp/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_folder_add" /> {{home.text.newFolder}}</strong></a></li>
			<li><a href="" ng-click="home.upload()"><strong class="actionlabel"><img src="/oldwebapp/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_page_white_get_blue" /> {{home.text.upload}}</strong></a></li>
			<li><a href="" ng-click="home.download()"><strong class="actionlabel"><img src="/oldwebapp/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_page_white_put_blue" /> {{home.text.download}}</strong></a></li>
			<li><a href="" ng-click="home.viewPictures()"><strong class="actionlabel"><img src="/oldwebapp/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_camera_blue" /> {{home.text.viewPictures}}</strong></a></li>
			<li><a href="" ng-click="home.startRename()"><strong class="actionlabel"><img src="/oldwebapp/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_folder_edit_blue" /> {{home.text.rename}}</strong></a></li>
			<li><a href="" ng-click="home.startMoveOrCopy(true)"><strong class="actionlabel"><img src="/oldwebapp/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_folder_page_blue" /> {{home.text.copyTo}}</strong></a></li>
			<li><a href="" ng-click="home.startMoveOrCopy(false)"><strong class="actionlabel"><img src="/oldwebapp/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_folder_go_blue" /> {{home.text.moveTo}}</strong></a></li>
			<li><a href="" ng-click="home.remove()"><strong class="actionlabel"><img src="/oldwebapp/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_cross" /> {{home.text.remove}}</strong></a></li>
		</ul>
	</div>
</div>

<script type="text/ng-template" id="pickerfolder.html">
	<span class="folder">
		<a href="" class="toggle" ng-if="folder.children.length" ng-click="home.pickerToggle(folder)">{{home.picker.open[folder.path] ? '-' : '+'}}</a>
		<a href="" class="name" ng-class="{selected: folder.path === home.picker.selected}"
			ng-click="home.pickerSelect(folder)">{{folder.path === 'home' ? home.text.root : folder.name}}</a>
	</span>
	<ul ng-if="folder.children.length && home.picker.open[folder.path]">
		<li ng-repeat="folder in folder.children" ng-include="'pickerfolder.html'"></li>
	</ul>
</script>

<div class="dialog-overlay" ng-if="home.picker">
	<div class="dialog picker" role="dialog">
		<p><img src="/oldwebapp/images/icon/icon_spacer.gif" alt="" border="0" class="icons" ng-class="home.picker.copy ? 's_folder_page_blue' : 's_folder_go_blue'" />
			{{home.picker.copy ? home.text.copyTo : home.text.moveTo}}:</p>
		<p>{{home.text.selectDestination}}</p>
		<div class="pickertree">
			<ul class="foldertree" ng-if="home.picker.root">
				<li ng-repeat="folder in [home.picker.root]" ng-include="'pickerfolder.html'"></li>
			</ul>
		</div>
		<div class="dialog-buttons">
			<button type="button" ng-click="home.confirmPicker()">{{home.picker.copy ? home.text.copy : home.text.move}}</button><button type="button" ng-click="home.cancelPicker()">{{home.text.cancel}}</button>
		</div>
	</div>
</div>

<div class="dialog-overlay" ng-if="home.shareLink">
	<div class="dialog" role="dialog">
		<p>{{home.text.shareLinkIs}}:</p>
		<textarea class="sharelink" readonly ng-model="home.shareLink" onfocus="this.select()"></textarea>
		<div class="dialog-buttons"><button type="button" ng-click="home.closeShareLink()">OK</button></div>
	</div>
</div>
</body>
</html>
