# CLAUDE.md

このリポジトリで作業するClaude Code(claude.ai/code)向けのガイド。

## プロジェクトの概要

ThinMPはKotlinで書いた軽量なAndroid用の音楽プレーヤー。
端末内の音声を再生し、お気に入り、プレイリスト、ショートカット、バックグラウンド再生に対応する。

## ビルドと実行

```bash
./gradlew assembleDebug        # デバッグ用APKをビルドする
./gradlew test                 # ユニットテストを実行する
./gradlew connectedAndroidTest # インストルメンテーションテストを実行する(Roomのリポジトリのテストはここ)
```

- Compile SDKは37、Target SDKは36、Min SDKは36(Android 16以上)
- Javaのターゲットは JDK 17
- HiltとRoomはKAPTで処理する

### インストルメンテーションテストの実行

`JAVA_HOME`は`.claude/settings.json`の`env`で設定しているので、`./gradlew`に前置きは要らない。
`adb`と`emulator`は`PATH`に入っている(`tools/`のスクリプトも素の`adb`を呼ぶ)。

```bash
emulator -avd Medium_Phone_API_36.1 -no-boot-anim
```

- テストはエミュレーターで流し、実機では流さない。
  テストは自分が作った行に限らず、アプリのプレイリスト、お気に入り、ショートカット、リピートとシャッフルの設定をすべて消す。
  debugとreleaseのapplicationIdは同じなので、普段使っている端末で流すと、そのデータが消える
- `tools/push-test-audio.sh`で端末に音声を入れる。
  入れないと、実在の曲を使うテストは失敗する。
  `tools/push-compilation-audio.sh`は、アルバムを持たないアーティストがいる状態を手で作るためのもの
- 起動したばかりのエミュレーターで`Starting 0 tests`→`Process crashed`になることがある。
  これはエミュレーターの不調ではなく、APKが入っていないだけ(`adb logcat`に`Unable to find instrumentation info`が出る)。
  `app-debug.apk`と`app-debug-androidTest.apk`の両方を`adb install -r -t`で入れてから再実行する
- 終わったらエミュレーターを止める(`adb emu kill`)。
  残っていると、同じAVDを次に起動できない
- 音声の出力先が変わることに依存するものは、エミュレーターでは試せない。
  `ACTION_HEADSET_PLUG`と`ACTION_AUDIO_BECOMING_NOISY`は保護されたブロードキャストで、
  ヘッドセットのハードウェアがないので`HEADSET_PLUG`はstickyの一覧にも入らない。
  偽装しようとせず、実機での確認を頼む

## アーキテクチャ

MVVMを使った層構造。

```
View (Jetpack Compose) → ViewModel (StateFlow) → Service → Repository → Model
View → ViewModel → Register → Repository                  (お気に入りやプレイリストなどのドメイン操作)
View → ViewModel → PlaybackController → MusicService      (再生。MediaSession経由)
```

- **View**:画面は`view/screen/`、部品は`view/cell/`、`view/row/`、`view/layout/`、`view/button/`など
- **ViewModel**:画面ごとに1つ。状態は`StateFlow`で持つ
- **Service**:ビジネスロジックの層(`MainService`、`ArtistDetailService`など)
- **Register**:お気に入りやプレイリストを操作するドメインのインターフェース。ViewModelに実装させて使う
- **Repository**:リポジトリはすべて`repository/`にある(MediaStoreのクエリとRoomのアクセス)。DAOは`repository/dao/`
- **Model**:データモデルは`model/media/`、型付きのIDは`model/media/valueObject/`(`SongId`、`AlbumId`、`ArtistId`など)、Roomのエンティティは`model/room/`
- **再生**:`PlaybackController`はアプリで唯一のMediaController。
  `MusicService`は`MediaSessionService`で、ExoPlayerとMediaSessionを1つずつ持つ。
  画面も通知もロック画面もヘッドセットも、すべてMediaSession経由で操作する

## 主な技術

- **UI**:Jetpack Compose + Material 3。画像はCoil、権限はAccompanist
- **再生**:Media3 1.11.1(ExoPlayer、MediaSession)。通知、ロック画面、フォアグラウンド化は`MediaSessionService`に任せる
- **DI**:Hilt。ViewModelは`hiltViewModel()`(`hilt-lifecycle-viewmodel-compose`)で作る
- **データベース**:Room(お気に入り、プレイリスト、ショートカット)。
  `AppDatabase`はシングルトンで、`MainApplication.appContext`から作る。
  スキーマは`app/schemas/`に書き出す。
  アプリは未リリースなので、スキーマの変更はバージョン1のまま直接変更し、書き出したスキーマを作り直す。`Migration`は書かない。
  リリース後はこれが安全でなくなる。`fallbackToDestructiveMigration()`がないので、スキーマを変えるたびにバージョンを上げ、`AppDatabase`に`Migration`を追加する必要がある
- **設定**:DataStore Preferences(リピート、シャッフル、メニューの表示)。
  再生を再開するための最後のキューは、別のファイルに`PlaybackQueueStore`が保存する
- **非同期**:Kotlin Coroutines。RoomとMediaStoreのI/Oはすべてメインスレッドの外で行う

### ライブラリのAPIを調べる

サードパーティのAPIは、まずこのリポジトリの既存の呼び出し箇所を読む。それが実際に使っているバージョンになる。
既存の呼び出しにないAPIを使うときは、このプロジェクトが指定しているバージョンで存在を確かめる。
`~/.gradle/caches/modules-2/files-2.1/`に`-sources.jar`があればそれを読み、なければContext7(`.mcp.json`)で調べる。
最新版の知識で書かないこと。指定しているバージョンが最新とは限らない。

## 主なディレクトリ

```
app/src/main/java/dev/tcode/thinmp/
├── activity/          # MainActivity(Activityはこれ1つ)
├── application/       # MainApplication(Hiltのエントリーポイント。appContextを持つ)
├── config/            # ConfigStore(DataStoreの設定)
├── constant/          # ナビゲーションのルート、スタイル、通知などの定数
├── model/             # データモデル、値オブジェクト、Roomのエンティティ
├── player/            # PlaybackController(画面が使うMediaController)、MusicService(MediaSessionService)
├── register/          # ドメインのインターフェース(お気に入り、プレイリスト、ショートカット)
├── repository/        # MediaStoreとRoomへのアクセス。RoomのDAOはdao/
├── service/           # ビジネスロジック
├── view/              # ComposeのUIすべて(画面、セル、レイアウト、ナビゲーションなど)
├── viewModel/         # 画面ごとのViewModel
└── ui/theme/          # Composeのテーマ
```

## 規約

- Activityは1つで、画面遷移はComposeのナビゲーションで行う
- XMLのレイアウトは使わず、すべてJetpack Composeで書く
- エンティティのIDは型付きの値オブジェクトで扱い、生の文字列やLongは使わない
- 画面ごとに専用のViewModelを持つ
- ViewModelにはすべて`@HiltViewModel`を付け、`@Inject constructor`で依存を受け取る。
  画面と部品は`viewModel()`ではなく`hiltViewModel()`で取得する。
  Navigation Composeの中の`viewModel()`は`NavBackStackEntry`の既定のファクトリーを使うので、`@HiltViewModel`を付けていても注入されず、
  注入する引数を足すと実行時にクラッシュする。
  `PlaybackController`はコンストラクターで受け取り、`PlaybackController.from(context)`はHiltで注入できないテストにだけ使う
- `hiltViewModel()`を使う部品をComposeのテストで描くときは、`createComposeRule()`ではなく`createAndroidComposeRule<HiltTestActivity>()`を使う。
  `hiltViewModel()`はActivityがHiltのコンポーネントを持つことを求めるからだ。
  `HiltTestActivity`は、アプリのHiltに参加させるためにdebugのソースセットに置いている
- ユーザーが作るデータはRoom、端末の音声はMediaStoreに置く
- サロゲートの`id`は、それを読むものがある場合にだけ持たせる。
  お気に入りのテーブルはMediaStoreのidそのものを主キーにする(`favorite_songs(song_id)`、`favorite_artists(artist_id)`)。
  `playlist_songs`は(`playlist_id`, `song_id`)の組を主キーにする。
  これで重複行(`toggle`が防ごうとしていたものや、同じ曲を同じプレイリストに2回登録したもの)が禁止され、
  クエリが絞り込む列のインデックスも同時に付く。
  `shortcuts`は、`ShortcutService`が`id`を`ShortcutModel`に渡すので`id`を残している。
  そのため(`item_id`, `type`)は主キーにできず、uniqueのインデックスで重複行を禁止する
- DAOのクエリが絞り込む主キー以外の列には`@Index`を付け、それ以上は付けない。
  複合インデックスは、すべてのクエリがその組で絞り込む場合だけにする(`shortcuts(item_id, type)`)。
  主キーのインデックスの先頭がその列なら、インデックスは付けない(`playlist_songs(playlist_id, song_id)`は`playlist_id`だけを指定するクエリにも使える)
- 並び順は、どの表も`position`列で持ち、`ORDER BY position`で読む。
  `order`は予約語なので列名に使わない。
  `rowid`は順序に使わない。
  主キーが`INTEGER PRIMARY KEY`でない表では、`VACUUM`や表を作り直すマイグレーションで振り直されうるからだ。
  末尾への追加は、最大の`position`を読んでから書くので、1つの`@Transaction`のDAOメソッドにする(`insertAtEnd`)。
  まとめて並べ替える書き込み(`replaceAll`、`replaceByPlaylistId`)は、DAOが渡された順に`position`を振り直す
- `playlist_songs.playlist_id`は`playlists.id`への外部キーで、`ON DELETE CASCADE`にしている。
  プレイリストを消すときは`playlists`の行だけを消し、曲の行はCASCADEに任せる。
  `INSERT OR IGNORE`は外部キーの違反には効かないので、存在しないプレイリストへの追加は`SQLiteConstraintException`になる
- 列名は`snake_case`にする。Kotlinのプロパティがcamelの場合は`@ColumnInfo(name = ...)`で指定する。
  指定しないとRoomはプロパティ名をそのまま列名にする。
  SQLiteの識別子は大文字と小文字を区別しないので、camelCaseにしても何も区別できない
- Roomのリポジトリは既定で`MainApplication.appContext`からデータベースを使うが、DAOか`AppDatabase`をコンストラクターで受け取る。
  テストではインメモリのデータベースを渡せる
- Registerのインターフェースは、メソッドごとにその場でリポジトリを作る
- ProGuard/R8の難読化・最適化は有効にしていない
- 一覧はすべて行のidをkeyにする(`items(key = …)`)ので、行のcompositionがほかの行に使い回されることはない。
  `Modifier.tapAndLongPress`の`pointerInput(Unit)`や`DropdownMenuView`の`remember { }`にkeyがないのはそのためだ。
  行のidはその行のcompositionの中で変わらないので、keyにしても`Unit`と同じになる。
  **`pointerInput(Unit)`を`pointerInput(id)`に変えないこと。**
  `853a6e9`まではitemのkeyがないことへの回避策としてそうしていたが、keyを付けたことで不要になり、外した。
  これが正しく動くのは、タップのクロージャーが行の識別子(`songId`、`album.albumId`、`shortcut.url`)だけを読み、
  再読み込みで変わりうる表示用のフィールドを読まないからだ。
  変化を追う必要がある値は、`pointerInput`のkeyではなく`rememberUpdatedState`で読む
- `catch`は、特定の例外に特定の回復方法があるところにだけ書く。
  今そういう場所は、`MediaStoreQueryException`を捕まえる2か所だけだ。
  ViewModelの読み込みと、`MusicService`が保存したキューを読む`loadQueue()`(再開するものがないときと同じに扱う)。
  `ContentResolver.query()`はプロバイダーが見つからないか失敗すると`null`を返し(0件なら0件のCursorが返る)、
  `MediaStoreRepository`はそれを空の一覧にせず`MediaStoreQueryException`を投げる。
  サービスは捕まえず、MediaStoreを読むViewModelの`load()`が`MediaStoreFailure.catching { }`で包んで失敗の状態を立てる。
  `ErrorView`(`MainActivity`で`ThinMPNavHost()`を包む)がそれを見てエラーと再読み込みのボタンを出し、
  再読み込みで`ThinMPNavHost()`をViewModelごと作り直してメイン画面から読み直す。
  MediaStoreを読むコルーチンを足すときは、同じく`catching`で包む。
  包み忘れるとクラッシュするが、失敗を0件として黙って表示するよりはよい。
  削除されたファイルや壊れたファイルは、例外ではなく`MusicService`の`onPlayerError()`にエラーコードとして届く。
  権限はどの画面よりも先に`PermissionView`で確かめる。
  残るのは不正なselectionやソート順、Roomの`SQLiteException`で、これはプログラムの誤りか回復できないものなので捕まえない。
  まとめて`catch`すると、クラッシュではなく空の画面として現れてしまう

### コメント

- コメントは日本語で、である調で書く。識別子の前後にスペースは入れない
- コードを読み直すだけのコメントは書かない。なぜそうしているかを短く書く
- 過去の実装や経緯は書かない。それはコミットメッセージとPRに書く
- KDocは1文だけでも、`/**`と`*/`をそれぞれ単独の行に置く
- 宣言の説明はKDoc、関数の中の補足は`//`で書く
- 複数行のコメントは「。」ごとに改行し、1行1文にする。
  1文が長いときだけ、括弧の外の「、」で折り返す

### スレッド

- **`repository/dao/`の関数はすべて`suspend`にする。**
  これでRoomの`assertNotMainThread()`に届かなくなり、`AppDatabase`は`.allowMainThreadQueries()`なしで済む。
  `suspend`でないDAO関数を足すとメインスレッドでのI/Oが戻り、`MainThreadAccessTest`が失敗する
- **`suspend`のRoomの呼び出しを`withContext(Dispatchers.IO)`で囲まないこと。**
  Roomは自分のクエリ用のExecutorに切り替える。
  `withTransaction { }`の中でディスパッチャーを切り替えると、トランザクションのスレッドから外れて壊れる
- **`ConfigStore`のアクセサーもすべて`suspend`で、同じ理由で`withContext(Dispatchers.IO)`で囲まない。**
  DataStoreは自分のディスパッチャーでファイルにアクセスする
- `withContext(Dispatchers.IO)`を使うのは`MediaStoreRepository.get()`/`getList()`(ブロックする`ContentResolver.query()`)の1か所だけ。
  通知のアルバムアートは、Media3のビットマップローダーが`MediaMetadata.artworkUri`から読み込む
- トランザクション:1つのDAOで書けるものはDAOのメソッドに`@Transaction`を付ける。
  複数のDAOにまたがるものや、Kotlinの処理を挟むものは、リポジトリで`db.withTransaction { }`を使う
- **行を読んでから書くことを、別々の呼び出しで行わないこと。**
  `suspend`のDAO呼び出しはどれも中断点なので、`if (exists(id)) delete(id) else insert(id)`だと、
  同時に呼んだ2つがどちらも「ない」と判断して2回挿入する。
  このような読んでから書く処理は、1つの`@Transaction`のDAOメソッドにする(`toggle`、`insertAtEnd`、`replaceAll`)。
  これは実際に起きたことで、`FavoriteSongDao.toggle`があるのはそのためだ
- ViewModelの`load()`は`viewModelScope`で動かし、先に前のジョブをキャンセルする(`loadJob?.cancel()`)。
  `onResume`と`PlaybackController.songRemoved`の両方から呼ばれうるからだ。
  この3行は、あえてすべてのViewModelに繰り返し書いている。
  15個のうち`SongListViewModel`を継承するのは5つだけで、残りの10個は`AndroidViewModel`を直接継承する。
  共通化すると、`cancel()`1つを隠すためにすべての継承関係に新しい基底クラスが要り、
  しかも`viewModelScope.launch`を直接呼ぶことは防げない。`loadJob`を基底クラスに移さないこと
- 編集画面は`OneShotEvent`/`OnEvent`で保存し、書き込みが終わってから画面を離れる。
  すぐに閉じるもの(ドロップダウンメニュー、プレイリストのポップアップ)から始める書き込みは、
  `rememberCoroutineScope()`ではなく`viewModelScope`で行う
- ドロップダウンメニューの項目は、`produceState(initialValue, id)`で状態を読み、effectと状態のkeyを揃える。
  書き込みにはidだけを渡し、表示していた状態は渡さない。メニューを開いている間に古くなっているかもしれないからだ
- `MusicService`は`ViewModel`ではなく`Service`なので、`viewModelScope`の代わりに自分のスコープを2つ持つ。
  読み込みは`serviceScope`で行い、`onDestroy`でキャンセルする。
  保存は`saveScope`で行い、キャンセルしない。
  キャンセルすると、破棄の直前に変えた値の書き込みが捨てられる
- RoomのidをMediaStoreと突き合わせるサービス(`FavoriteSongsService`、`ShortcutService`、`PlaylistDetailService`など)は、
  何にも解決しなかったidを削除し、**すでに変換したリストを返す**。
  削除の後に関数を呼び直さないこと。
  idが重複していると、idの件数とMediaStoreの行数がずっと一致しなくなり、読み直すと収束せずに回り続ける。
  MediaStoreの問い合わせが失敗したときは、`MediaStoreQueryException`で処理が止まるので削除は走らない。
  失敗を空の一覧にすると、すべてのidが解決しなかったことになり、全件削除してしまう
