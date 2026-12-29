# 本家に無い修正

1.20.1 に合わせるための変更とは別に、このリポジトリで足した修正の一覧です。本家の更新で同じ問題が直ったら、こちらの修正を消して本家の実装を使います。

`python tools/update.py <本家の場所>` は、「場所」に挙げたファイルを本家が変更していると、その行を表示します。表示された行は、修正を外した状態で「確認」の Mod を動かし、まだ必要かどうかを確かめてください。

「確認」の Mod は、断りが無ければ GT New Horizons 2.9.3 のものです。

## 起動時の失敗

| 直した問題 | 確認 | 場所 |
|---|---|---|
| log4j 2.0-beta9 の古い呼び出しと `AbstractLoggerWrapper` が無い | GregTech | `Log4jCompat` `JavaCompatRedirects` `AbstractLoggerWrapper` |
| fastutil 8.5.13 以降の `forEach` と `Object2LongMap.entry` が無い | GregTech, GTNHLib | `FastutilForEach` `FastutilCompat` `LegacyRemapper` |
| `rprMetadataSerializer` が無い。登録した種類の `.mcmeta` をほかの場所で読めない | GregTech (色の設定) | `ResourcePackRepository` `IMetadataSerializer` `SimpleReloadableResourceManager` `Minecraft` |
| コアモッドのコンテナの ID が `@Optional` の判定に入らない | EnderCore, FloodLights (NotEnoughItems との連携) | `LegacyModLocator` |
| Mixin が 1 つも適用できない設定ファイルが残る | JourneyMap | `LegacyMixinConfigs` |
| CodeChickenLib を同梱した Mod を見つけられない | CodeChickenLib | `LibraryBridges` |
| Mod が `activeModList` に入れた順番どおりに初期化しない | GregTech (BartWorks の液体を使う蜂のレシピ) | `LoadController` `Loader` `LegacyLifecycle` `ModListOrder` |
| `config/injectedDependencies.json` の読み込み順を無視する | ExtraUtilities | `LegacyBootstrap` |
| `IEarlyMixinLoader.getMixins` を呼び出さないので、そこで設定を読む Mod のブロックが登録されない | Et Futurum Requiem, dreamcraft, cropsnh | `CoreModPlugins` `IEarlyMixinLoader` |
| 効果の無い Player API を入っていると答える | Galacticraft | `CoreModPlugins` `LegacyModLocator` |
| ライブラリの版を調べて止まるコアモッドがある | GTNHLib, Healer | `CoreModPlugins` |
| コードで組み立てた遅い段階の Mixin の一覧を読まない | gadomancy, dreamcraft | `LateMixinEnums` `LegacyMixinConfigs` `LegacyJarTransformer` |
| Mixin のうちインターフェースを足す部分も捨てる | Amazing Trophies | `LegacyMixinConfigs` |
| 変換前の Mixin の設定をコアモッドが登録する | GTNH のコアモッド | `StagedMixinRegistrations` `LegacyCoreModTransformers` |
| 登録名に、動いている Mod ではなく引数の Mod ID を使う | dreamcraft (GTNHBioItems) | `BlockBridge` `ItemBridge` |
| `Tessellator.byteBuffer` などの静的フィールドが無い | ae2fc, GTNHLib | `Tessellator` `TextureUtil` |
| サーバーもワールドも無い段階で仮のプレイヤーを作れない | blockrenderer6343 | `EntityPlayer` `AbstractClientPlayer` |
| `Minecraft.mcThread` が null | sparkNH | `Minecraft` `MinecraftThreadAccess` |
| 生物群系の ID が 256 以上だと登録できない | rwg2, EndlessIDs | `BiomeGenBase` `Chunk` `GenLayerRiverMix` |
| 登録後に変えた不定形レシピの材料が反映されない | Eternal Singularity, dreamcraft | `ShapelessOreRecipe` `ShapedOreRecipe` `ShapelessRecipes` `ShapedRecipes` `RecipeBridge` |
| 鉱石辞書のアイテムを代わりに使える不定形レシピで、代わりのアイテムがすべて必要な材料になる (9 個を超えるとレシピを読めない) | GTNH (バニラの染料、コンクリートパウダーなど 36 件) | `DataFiles` |
| イベントの受け手の持ち主が null | mobsinfo | `ASMEventHandler` `VillagerRegistry` |
| Forge が最初から登録していた鉱石名 (`ingotBrick`、`dye`、`blockGlassColorless` など) が足りない | GregTech, dreamcraft | `OreDictBridge` |
| 新しいゲームに無いアイテムの個数が 0 になり、割り算で止まる | GregTech (リサイクルのレシピ) | `ItemStack` |
| 設定ファイルのリストの空行を読み飛ばす | ExtraUtilities (QED) | `Configuration` |
| 影のフィールドを返すだけの Mixin のインターフェースを、呼び出し側が使えない | GTNHLib (`Tessellator`), mobsinfo | `AccessorCalls` `Tessellator` |
| 言語データを持つ `I18n` のフィールドが無い | IC2 | `I18n` |
| コアモッドが、Mod を作る前に Mod の一覧やクラスの元のファイルを調べると見つからない | GTNH のコアモッド | `Platform1710` `ASMDataTable` |
| EndlessIDs のコアモッドが変換の段階で起動できず、ほかの Mod のクラスを書き換えない (チャンクを生成している間、ID が 256 以上の生物群系を Mod が平原などとして読む) | EndlessIDs (Thaumcraft の `biome_eldritch` を 256 以上にしたとき) | `LegacyCoreModTransformers` `Synth` |
| コアモッドが FML の一覧に足したコンテナ (`endlessids_biome` など) を、入っている Mod として扱わない | EndlessIDs (Angelica, Et Futurum Requiem が調べる) | `FMLInjectionData` `CoreModPlugins` |
| `loadComplete` とサーバーの開始や終了のイベントを、コアモッドに送らない | NotEnoughItems (サーバーの設定) | `LegacyLifecycle` `Platform1710` `EventBridge1710` |
| `jar:` の URI の `getPath()` が null | OpenSecurity | `ResourceCompat` `JavaCompatRedirects` |

## ワールドとセーブデータ

| 直した問題 | 確認 | 場所 |
|---|---|---|
| 同じ名前の複数のアイテムの ID が起動のたびに入れ替わる | dreamcraft, Tinkers' Construct | `LearnedNames` `NameMappings` `ItemBridge` |
| 読み込めなくなった Mod のディメンションや生物群系があると、ワールドを開けない | GregTech を外したワールド | `SavedDimensions` `SavedDimensionsMixin` |
| 1 つの jar に複数の Mod があると、ディメンションの名前が起動ごとに変わる | GregTech | `DimensionIds` `LegacyDimensions` `DimensionManager` `Dimensions1122` |
| 置き換えたエンドの種類の JSON を 1.20.1 が読めない | エンドを置き換える Mod | `ReplacedEnd` `Dimensions1122` |
| 「探検家の地図」が入ったチェストを Mod が調べると、生成中のチャンクと互いに待ち合って止まる | IC2 と Et Futurum (ワールドに入った直後) | `TileEntityBridge` |
| チャンクの読み込みのイベント中に隣のチャンクを待って止まる | GregTech | `TileEntityBridge` |
| 参加のイベント中にディメンションを移すとサーバーが止まる | Witchery | `EntityBridge` `EventBridge1710` `ServerConfigurationManager` |
| ディメンションの種類が、上の世界の種類の生成器を使わない | Witchery | `WorldInfo` |
| 生成中のチャンクに生物群系を書かない Mod では、未設定のはずの生物群系が海として読まれる | Galacticraft (月) | `Chunk` |
| 生物群系を範囲で調べるメソッドだけを上書きしたディメンションで、生物群系が平原になり、鉱脈などの生成とフォグが失敗する | GT++ (Toxic Everglades) | `WorldChunkManager` |
| ワールドを持たない Mod 独自の `World` で例外になる | StructureLib, blockrenderer6343 | `World` |
| セーブデータの場所の名前が `.` になる | CosmeticArmor | `World` |
| 処理中の Mod を呼び出し元から探さない | BetterQuesting | `Loader` |
| 別のスレッドが同時に鉱石辞書の名前を足すと ID がずれる | CoFH Core | `OreDictionary` |
| 複製機のデータにアスペクトが保存されない | GregTech, Thaumcraft | `ReplicatorAspectsFix` `LegacyJarTransformer` |
| アイテムの無いブロックにアスペクトを登録でき、MineTweaker の読み込みが途中で止まる | Et Futurum, Thaumcraft 4 Tweaks | `NullAspectItemFix` `LegacyJarTransformer` |
| プレイヤーが null のとき Baubles の持ち物の取得が例外になる | Baubles を使う Mod | `PlayerHandler` |
| ポーションの ID が、ほかの Mod の使う番号と重なる | gadomancy, Thaumcraft | `Potion` |

## 描画

| 直した問題 | 確認 | 場所 |
|---|---|---|
| 配列の大きさが定数名のシェーダーを変換できない | Avaritia | `GlslTranslator` |
| 描画が例外で止まると、シェーダーが有効なまま残る | Avaritia | `LegacyPrograms` `LegacyItemRenderer` `LegacyEntityRenderer` `LegacyBlockEntityRenderer` |
| 草と葉の色を調べると例外になる | GregTech | `BlockAccessView` |
| 頂点の要素の並び順だけが違う形式に、同じシェーダーを使う | 独自の頂点形式を使う Mod | `FixedFunctionPrograms` |
| リソースパックの `pack.mcmeta` を読めず、渡された読み取り役も使わない | リソースパックを自分で読む Mod | `AbstractResourcePack` `DefaultResourcePack` `FallbackResourceManager` `SimpleResource` `LegacyResourcePacks` `IMetadataSerializer` |
| 実績のページが 1 つ読めないと、ほかのページも出ない | KubaTech | `Achievements1710` |
| 起動時に `Recursive update` で失敗し、古いバニラのテクスチャが新しいものに置き換わらないことがある (Java 17) | GTNH (起動ごとに起きたり起きなかったりする) | `ModernizedTextures` |
| 結合前のテクスチャやバニラの画像を調べると例外になる | テクスチャを直接読む Mod | `AtlasUV` `TextureMap` `FallbackResourceManager` `LegacySprites` |
| 読み取るテクスチャと大きさを調べたテクスチャが違う | JourneyMap | `GL11` |
| キーの名前がキーボードの配列で変わる | 設定にキーの名前を書く Mod | `Keyboard` |
| シェーダーを GLSL 3.30 で用意してしまい、コンパイルに失敗する | OpenComputers | `GL11` |
| ジオメトリシェーダーで描くダムの水が見えない | HydroEnergy (Mod が持つ通常の描画に切り替える) | `HydroEnergyRenderingFix` `LegacyJarTransformer` |
| 水位が変わってもダムの水面が描き直されない | HydroEnergy | `HydroEnergyWaterFix` `HydroEnergyWater` `LegacyJarTransformer` |
| 頂点配列オブジェクトが、頂点配列とインデックスバッファを覚えていない | OpenComputers のロボット | `ClientArrays` `UserAttributes` `GL13` `GL15` |
| Mod のシェーダーに、テクスチャの座標と面の向きが正しく渡らない | OpenComputers のロボット | `LegacyProgramShader` |
| Mod のシェーダーで、ゲームが用意するライトが使われない | OpenComputers のロボット | `LegacyProgramShader` `LegacyFixedState` |
| 明るさのテクスチャも使うシェーダーで、元のテクスチャが明るさのテクスチャに置き換わる | OpenComputers のロボット | `LegacyProgramShader` |
| GTNHLib でまとめた形が、頂点の数が 0 になって描かれない | OpenComputers のロボット | `Tessellator` |

## 画面と操作

| 直した問題 | 確認 | 場所 |
|---|---|---|
| ModularUI 2 の画面にマウスとキーの入力が届かない | GregTech の機械の画面 | `ModularUiInput` `GuiScreen` `GuiContainer` `Timer` |
| Mod が処理し終えたクリックを、ゲームがもう一度処理する | ModularUI 2 | `LegacyContainerScreen` |
| `DrawScreenEvent.Pre` が無く、イベントで変えた画面の配置が反映されない | ModularUI 2 | `ScreenEvents1710` `LegacyContainerScreen` |
| NotEnoughItems の一覧が普通の機械の画面に出ず、キーとマウスの操作も届かない | NotEnoughItems (レシピ、検索、ページ送り) | `NeiHooks` `NeiForwarders` `GuiContainer` `LegacyContainerScreen` |
| NotEnoughItems のレシピから元の画面に戻ると、開いている容器と別のものとして扱う | NotEnoughItems | `ClientGui` `LegacyContainerScreen` |
| 1.7.10 の容器の画面、設定画面、HUD の配置画面で、後ろの景色が暗くならない | Iron Chests | `LegacyContainerScreen` `LegacyConnectorConfigScreen` `HudLayoutScreen` |
| 墨や骨粉などの昔の染料で、花火の星のレシピが作れない | NotEnoughItems の花火のレシピ | `RecipeFireworks` |
| 起動中に翻訳キーかどうかを調べる Mod で、TX Loader などのフォルダの翻訳が見つからない | Custom Main Menu のタイトル画面 | `FolderLanguages` `Platform1710` |
| TX Loader のフォルダのうち、`Amun-Ra[amunra]` のような名前のものの翻訳が使われない | GTNH の日本語や中国語の翻訳 | `FolderLanguages` `GameResourcesFolderPack` |
| Mod の翻訳を上書きする翻訳が、読み込みの順番によって使われない。TX Loader の `load` が `forceload` より優先される | GTNH の `____gtnhoverridenames` | `ClientLanguagePackOrderMixin` `FolderLanguages` `GameResourcesFolderPack` |

## ブロックとアイテム

| 直した問題 | 確認 | 場所 |
|---|---|---|
| 隣にチェストなどのバニラの容器を置いても、機械が気付かない | GregTech, Thermal Expansion | `LegacyBlockCore` `LegacyBlockHostBase` `LegacyPlainBlockAdapter` `LegacyRailBlockAdapter` |
| 点火中のかまどのように、アイテムが無くなったブロックのアイテムが空になる | GregTech のレシピ | `ItemBridge` |
| 1.12.2 のブロックが、透過の設定に関係なく空の光を遮る | 1.12.2 の祭壇 | `Legacy1122BlockCore` |
| ダムの水が最初のチャンクより先へ広がらない | HydroEnergy, EndlessIDs | `HydroEnergyWaterFix` `LegacyJarTransformer` |

## 速さ

| 直した問題 | 確認 | 場所 |
|---|---|---|
| 鉱石辞書を引くたびに、すべての名前を調べる | ProjectRed と GregTech | `OreDictionary` `OreList` |
| 液体の容器を引くたびに、すべての容器を調べる | GregTech | `FluidContainerRegistry` |
| 同じアイテムのレシピが多いと、レシピの名前を決めるのに時間がかかる | GregTech | `RecipeBridge` |
| テクスチャを探すたびに、すべての Mod のファイルを調べる | GregTech | `LegacySprites` `LegacyModPacks` |
| 1 つのアイテムの種類とタグが多いと、クリエイティブの検索の索引がメモリを使い切る | GregTech | `SearchTags` `IdSearchTreeTagsMixin` |
| クリエイティブの画面を最初に開くと、検索の索引ができるまで 1 分ほど止まる | GT New Horizons | `GradualSearches` `GradualSearchIndex` `PlainIdSearch` `IdSearchTreeTagsMixin` `FullTextSearchTreeGradualMixin` `SearchRegistryReplaceMixin` `CreativeSearchGrowsMixin` |
| 生成中のチャンクで高さを調べるたびに、世界の一番上から 1 ブロックずつ下りる | Et Futurum (粗い土の生成) | `World` `Chunk` `ColumnTop` |
| 燃料の表を毎回作り直す | GregTech | `TileEntityFurnace` |
| 登録されていない名前の検索が遅い | GregTech | `ItemBridge` `LegacyMods` |
