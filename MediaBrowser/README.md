# Media Browser (Android)
In-app browser (YouTube, Archive.org, Vimeo...) + download manager for direct media files.

Build: open in Android Studio (Koala+), let Gradle sync, press Run.
Or: gradle wrapper && ./gradlew assembleDebug

How it works
- WebView browses the web, including m.youtube.com playback.
- DownloadListener catches direct file links (mp4/mp3/pdf/zip) and hands them to Android's DownloadManager (notification, resume, Downloads folder).
- No YouTube stream extraction: that violates YouTube ToS and Play policy.

Ideas to extend: Room DB for history/bookmarks, tabs, yt Data API search filtered by Creative Commons license, Media3 player for offline files.
