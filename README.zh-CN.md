<div align="center">

# 书声 · BookSpeech

**一本能读也能听的电子书——声音由你自己搭的服务器来发。**

免费开源 · Android 12 及以上 · [English](README.md)

</div>

<br />

导入一本书，按下播放，它就开始念。声音不是手机里自带的，而是由**你自己**运行的语音服务器生成，应用边听边把一段一段的音频流式传来。它可以对接任何兼容 OpenAI 的语音接口——这里的默认值是为 [mimo2.5-tts](#语音服务器) 调好的——除了正在读的那一段，书不会离开你的手机。

想自己读的时候，按下暂停，它就是一本安静的电子书，位置还在刚才听到的地方。

<br />

## 它能做什么

- **朗读，解放双手。** 页面跟着声音走，读到哪一段哪一段就亮起来。想听哪段，点哪段。锁屏以后照常朗读，在耳机、锁屏上都能暂停或跳段。
- **你的书架，你的星。** 可按最近阅读或书名排序，手指沿 A–Z 一滑就到，也能用星来筛。给书标一颗星，七种颜色随你选，也可以不标。
- **也是个好用的阅读器。** 夜里是近黑的底配暖灰的字，白天是纸色的底配深灰的字，跟着手机自动切换。英文用 Literata。目录、注释，还有网文里夹带的广告，导入时就清掉了，看到和听到的都是正文。
- **睡前定时。** 设好定时，它会读完当前这一段再停。
- **它记得你。** 每本书的进度都留着，再打开时回到上次听到的地方。

支持 EPUB、MOBI、AZW3 和 TXT。

<br />

## 这个分支要做什么

- 声音由**你自己**运行的语音服务器生成——手机不下载、不运行任何模型，没有几个 GB 的模型文件，也没有原生引擎。
- 导入一本书（EPUB、MOBI、AZW3 或 TXT），打开按播放：页面跟着声音走，锁屏后照常朗读。
- 应用只用 GitHub Actions 编译——自己电脑上不用搭任何编译环境，直接到运行记录里下载现成的 APK。
- 其他一切保持 Baybook 原样：阅读器、书架、玻璃质感。

<br />

## 隐私

书和阅读进度只存在你的手机里。没有账号，没有统计，没有广告。

应用只为一件事联网：向**你的**语音服务器要声音。发送的只有正在读的那一段，发往你填的地址，不发往任何别处。听过的音频会缓存本机，重听时不再重复请求。

<br />

## 开始使用

1. 安装 `.apk`——从[发布页](../../releases)下载；日常使用可从任意一次构建的运行记录里下载，见下文。
2. 运行一台手机能访问到的语音服务器（见[语音服务器](#语音服务器)）。
3. 打开应用的**设置 → 朗读服务**，填入服务器地址、模型和音色。
4. 点 **＋** 导入书，打开一本，按下播放。

<br />

## 语音服务器

书声对接任何提供兼容 OpenAI 语音接口的服务器：

```
POST {baseUrl}/audio/speech
Content-Type: application/json

{ "model": "...", "input": "...", "voice": "...", "response_format": "pcm" }
```

返回的是 24 kHz 的 16 位单声道 PCM，边生成边传回。填了 API 密钥时，会带上 `Authorization: Bearer <key>` 头。

在**设置 → 朗读服务**里可以设置：

| 字段 | 含义 | 默认值 |
| --- | --- | --- |
| 服务器地址 | 基础 URL，会自动拼上 `/audio/speech` | _（必填）_ |
| 模型 | 服务器期望的模型名 | `mimo2.5-tts` |
| 音色 | 服务器期望的音色名 | `alloy` |
| API 密钥 | 作为 bearer token 发送，服务器需要时填 | _（可选）_ |

比如局域网里 `http://192.168.1.2:5000` 上的一台服务器，就填 `http://192.168.1.2:5000`。应用允许明文 HTTP，内网服务器无需证书即可使用。

<br />

## 建立在它之上

书声是 kyoro1123 的 [Baybook](https://github.com/kyoro1123/baybook) 的分支。Baybook 的阅读器、书架、文本管线和玻璃质感都还在；这个分支把原本在手机上跑的语音和翻译，换成由你自己运行的语音服务器，原生引擎和几 GB 的模型下载也就随之去掉了。

它还建立在这些作品之上：

- 英文字体：[Literata](https://github.com/googlefonts/literata)，SIL Open Font License
- 玻璃的折射：参考 Kyant 的 [AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass)，Apache License 2.0
- 闪卡封面：移植自 Simon Goellner 的 [pokemon-cards-css](https://github.com/simeydotme/pokemon-cards-css)，GPL-3.0
- MOBI 与 AZW3 的读取：移植自 [foliate-js](https://github.com/johnfactotum/foliate-js)，MIT 许可证

字体与封面的版权归各自作者所有。

<br />

<details>
<summary><b>给开发者</b></summary>

<br />

**本项目只用 GitHub Actions 构建，没有本地编译环节。** 推送代码后，剩下的交给 CI：

1. 推送到任意分支，**Android** 工作流会自动跑单元测试、lint 和 `assembleDebug`。
2. 运行变绿后，点进这次运行，下载 **`bookspeech-debug-…`** 工件——压缩包里就是可直接安装的 APK（另有 `screenshots-…` 工件，是每个界面的渲染图）。
3. 如果运行失败，会自动提一个 Issue，附上错误摘录，方便接着排查。
4. 推送 `v1.0.0` 这样的标签，会构建签名版并发布。

代码是纯 Kotlin——没有 NDK、没有 CMake、没有原生引擎；声音在服务器上，不在应用里。签名用仓库 Secrets：`BOOKSPEECH_KEYSTORE_B64`、`BOOKSPEECH_KEYSTORE_PASSWORD` 与 `BOOKSPEECH_KEY_ALIAS`；没有就用运行器的调试签名。

切换界面语言需要 Android 13；更旧的系统沿用系统语言。

</details>

<br />

书声以 [GPL-3.0](LICENSE) 开源，可以自由使用、修改和分享；分发自己改过的版本时，也要以同样的许可证公开源码。
